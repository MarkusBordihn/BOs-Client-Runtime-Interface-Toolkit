/*
 * Copyright 2026 Markus Bordihn
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT
 * NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package de.markusbordihn.clientruntimeinterfacetoolkit.gradle;

import de.markusbordihn.clientruntimeinterfacetoolkit.gradle.ReportOutput.ReportEmphasis;
import de.markusbordihn.clientruntimeinterfacetoolkit.gradle.RunArtifacts.JUnitResults;
import de.markusbordihn.clientruntimeinterfacetoolkit.gradle.RunArtifacts.TestFailure;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.gradle.api.DefaultTask;
import org.gradle.api.Task;
import org.gradle.api.execution.TaskExecutionGraph;
import org.gradle.api.logging.LogLevel;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.testing.Test;
import org.gradle.internal.logging.text.StyledTextOutputFactory;
import org.gradle.work.DisableCachingByDefault;

@DisableCachingByDefault(because = "Prints the results of the current build to the console")
public abstract class ClientTestReport extends DefaultTask {

  private static final Pattern STACK_FRAME = Pattern.compile("^at ([^(]+)\\.[^.(]+\\(");
  private static final int MAXIMUM_LINE_LENGTH = 200;
  private static final int MAXIMUM_TEST_REASON_LINES = 3;
  private static final int MAXIMUM_TASK_REASON_LINES = 10;
  private static final int MAXIMUM_GAME_ERROR_LINES = 5;
  private static final String DETAIL_INDENT = "           ";
  private static final String REASON_INDENT = DETAIL_INDENT + "  ";

  private final List<ReportedRun> reportedRuns = new ArrayList<>();
  private File artifactsRoot;

  public ClientTestReport() {
    this.getOutputs().upToDateWhen(task -> false);
    this.notCompatibleWithConfigurationCache("It reads the state of the tasks it reports on.");
  }

  private static String shortened(String line) {
    return line.length() > MAXIMUM_LINE_LENGTH
        ? line.substring(0, MAXIMUM_LINE_LENGTH) + "..."
        : line;
  }

  private static List<String> reportedLinesOf(String text, int maximumLines) {
    if (text == null) {
      return List.of();
    }

    return text.lines()
        .filter(line -> !line.isBlank())
        .limit(maximumLines)
        .map(ClientTestReport::shortened)
        .toList();
  }

  private static String failureLocationOf(TestFailure failure) {
    return failure
        .detail()
        .lines()
        .map(String::trim)
        .filter(
            line -> {
              Matcher frame = STACK_FRAME.matcher(line);
              return frame.find() && failure.test().startsWith(frame.group(1) + ".");
            })
        .findFirst()
        .orElse(null);
  }

  private static String failureMessageOf(Task task) {
    Throwable failure = task.getState().getFailure();
    if (failure == null) {
      return null;
    }

    return failure.getCause() != null ? failure.getCause().getMessage() : failure.getMessage();
  }

  private static List<String> gameErrorLinesOf(File errorLog) {
    List<String> errorLines =
        ClientTestLog.linesOf(errorLog).stream()
            .filter(line -> ClientTestLog.ERROR_LINE.matcher(line).find())
            .toList();
    return errorLines
        .subList(Math.max(0, errorLines.size() - MAXIMUM_GAME_ERROR_LINES), errorLines.size())
        .stream()
        .map(ClientTestReport::shortened)
        .toList();
  }

  private static ReportRow rowOfGameTest(ReportedRun run, Task task) {
    if (task.getState().getFailure() == null) {
      return ReportRow.of(RunOutcome.PASSED, run.label(), "all game tests passed");
    }

    File errorLog = new File(run.artifactsDirectory(), RunArtifacts.ERROR_EXTRACT_FILE_NAME);
    List<String> reasons =
        new ArrayList<>(reportedLinesOf(failureMessageOf(task), MAXIMUM_TEST_REASON_LINES));
    reasons.addAll(gameErrorLinesOf(errorLog));
    return new ReportRow(
        RunOutcome.FAILED,
        run.label(),
        "the game test run failed",
        List.of(),
        reasons,
        List.of("errors: " + errorLog, "artifacts: " + run.artifactsDirectory()));
  }

  private static ReportRow rowOfClientTest(ReportedRun run, Task task) throws Exception {
    // ClientTestLog.checkLog deletes the JUnit directory on failure, the artifacts keep a copy.
    JUnitResults results = RunArtifacts.junitResults(new File(run.artifactsDirectory(), "results"));
    List<ReportedFailure> failures =
        results.failures().stream()
            .map(
                failure ->
                    new ReportedFailure(
                        failure.test(),
                        reportedLinesOf(
                            failure.message().isEmpty() ? failure.detail() : failure.message(),
                            MAXIMUM_TEST_REASON_LINES),
                        failureLocationOf(failure)))
            .toList();

    List<String> notes = new ArrayList<>();
    List<String> reasons = new ArrayList<>();
    if (results.failed() == 0 && task.getState().getFailure() != null) {
      notes.add("the run itself failed without reporting a test result");
      reasons.addAll(reportedLinesOf(failureMessageOf(task), MAXIMUM_TASK_REASON_LINES));
    }
    for (Provider<? extends Task> checkTask : run.checkTasks()) {
      if (checkTask.get().getState().getFailure() != null) {
        notes.add("the log check failed");
        reasons.addAll(
            reportedLinesOf(failureMessageOf(checkTask.get()), MAXIMUM_TASK_REASON_LINES));
      }
    }

    String counts =
        results.tests()
            + " tests, "
            + results.passed()
            + " passed, "
            + results.skipped()
            + " skipped"
            + (results.failed() == 0 ? "" : ", " + results.failed() + " failed")
            + (notes.isEmpty() ? "" : ", " + String.join(", ", notes));
    if (results.failed() == 0 && notes.isEmpty()) {
      return ReportRow.of(RunOutcome.PASSED, run.label(), counts);
    }

    List<String> links = new ArrayList<>();
    if (results.failed() > 0) {
      links.add("failures: " + new File(run.artifactsDirectory(), "failures.md"));
    }
    links.add(
        "report: "
            + RunArtifacts.fileUri(
                new File(
                    ((Test) task).getReports().getHtml().getOutputLocation().get().getAsFile(),
                    "index.html")));
    links.add("artifacts: " + run.artifactsDirectory());
    return new ReportRow(RunOutcome.FAILED, run.label(), counts, failures, reasons, links);
  }

  private static ReportRow rowOf(ReportedRun run, Task task) throws Exception {
    if (!task.getState().getExecuted()) {
      return ReportRow.of(
          RunOutcome.NOT_RUN, run.label(), "the run was skipped after an earlier failure");
    }
    if (task.getState().getNoSource()) {
      return ReportRow.of(RunOutcome.NOT_RUN, run.label(), "it has no test classes");
    }
    if (task.getState().getSkipped()) {
      return ReportRow.of(RunOutcome.REUSED, run.label(), "a passed run with unchanged inputs");
    }

    return task instanceof Test ? rowOfClientTest(run, task) : rowOfGameTest(run, task);
  }

  void setArtifactsRoot(File artifactsRoot) {
    this.artifactsRoot = artifactsRoot;
  }

  void addRun(
      String label,
      Provider<? extends Task> task,
      List<Provider<? extends Task>> checkTasks,
      File artifactsDirectory) {
    this.reportedRuns.add(new ReportedRun(label, task, checkTasks, artifactsDirectory));
  }

  private ReportOutput outputAt(LogLevel level) {
    try {
      return new StyledReportOutput(this.getServices().get(StyledTextOutputFactory.class), level);
    } catch (LinkageError | RuntimeException e) {
      return (emphasis, emphasizedText, plainText) ->
          this.getLogger().log(level, emphasizedText + plainText);
    }
  }

  @TaskAction
  public void printResults() throws Exception {
    TaskExecutionGraph taskGraph = this.getProject().getGradle().getTaskGraph();
    List<ReportRow> rows = new ArrayList<>();
    for (ReportedRun run : this.reportedRuns) {
      if (taskGraph.hasTask(run.task().get())) {
        rows.add(rowOf(run, run.task().get()));
      }
    }
    if (rows.isEmpty()) {
      return;
    }

    ReportOutput quietOutput = this.outputAt(LogLevel.QUIET);
    ReportOutput lifecycleOutput = this.outputAt(LogLevel.LIFECYCLE);
    ReportOutput headlineOutput =
        rows.stream().anyMatch(row -> row.outcome().needsAttention())
            ? quietOutput
            : lifecycleOutput;
    int labelWidth = rows.stream().mapToInt(row -> row.label().length()).max().orElse(0);

    headlineOutput.println(ReportEmphasis.NONE, "", "");
    headlineOutput.println(ReportEmphasis.NONE, "", "Test results");
    for (ReportRow row : rows) {
      ReportOutput rowOutput = row.outcome().needsAttention() ? quietOutput : lifecycleOutput;
      rowOutput.println(
          row.outcome().emphasis(),
          "  " + String.format("%-7s", row.outcome().label()),
          "  " + String.format("%-" + labelWidth + "s", row.label()) + "  " + row.counts());
      for (ReportedFailure failure : row.failures()) {
        rowOutput.println(
            ReportEmphasis.FAILURE_DETAIL, DETAIL_INDENT + "FAILED " + failure.test(), "");
        for (String reason : failure.reasons()) {
          rowOutput.println(ReportEmphasis.FAILURE_DETAIL, REASON_INDENT + reason, "");
        }
        if (failure.location() != null) {
          rowOutput.println(ReportEmphasis.NONE, "", REASON_INDENT + failure.location());
        }
      }
      for (String reason : row.reasons()) {
        rowOutput.println(ReportEmphasis.FAILURE_DETAIL, DETAIL_INDENT + reason, "");
      }
      for (String link : row.links()) {
        rowOutput.println(ReportEmphasis.NONE, "", DETAIL_INDENT + link);
      }
    }
    headlineOutput.println(
        ReportEmphasis.NONE, "", "Artifacts: " + new File(this.artifactsRoot, "index.md"));
  }

  private enum RunOutcome {
    PASSED("PASSED", ReportEmphasis.PASSED, false),
    FAILED("FAILED", ReportEmphasis.FAILED, true),
    REUSED("REUSED", ReportEmphasis.NOTICE, false),
    NOT_RUN("NOT RUN", ReportEmphasis.NOTICE, true);

    private final String label;
    private final ReportEmphasis emphasis;
    private final boolean needsAttention;

    RunOutcome(String label, ReportEmphasis emphasis, boolean needsAttention) {
      this.label = label;
      this.emphasis = emphasis;
      this.needsAttention = needsAttention;
    }

    String label() {
      return this.label;
    }

    ReportEmphasis emphasis() {
      return this.emphasis;
    }

    boolean needsAttention() {
      return this.needsAttention;
    }
  }

  private record ReportedRun(
      String label,
      Provider<? extends Task> task,
      List<Provider<? extends Task>> checkTasks,
      File artifactsDirectory) {}

  private record ReportedFailure(String test, List<String> reasons, String location) {}

  private record ReportRow(
      RunOutcome outcome,
      String label,
      String counts,
      List<ReportedFailure> failures,
      List<String> reasons,
      List<String> links) {

    static ReportRow of(RunOutcome outcome, String label, String counts) {
      return new ReportRow(outcome, label, counts, List.of(), List.of(), List.of());
    }
  }
}
