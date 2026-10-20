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

import de.markusbordihn.clientruntimeinterfacetoolkit.gradle.RunArtifacts.RunArtifactSources;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

@DisableCachingByDefault(because = "Checks the log of the client run that just ended.")
public abstract class ClientTestLog extends DefaultTask {

  private static final Pattern ERROR_LINE = Pattern.compile("\\bERROR\\b|\\bFATAL\\b");
  private static final String MOD_LOADING_WARNING_MARKER = "Mod loading reported a warning:";

  // EntityType.Builder.build logs this per modded entity type on Fabric; Forge patches it out.
  private static final String VANILLA_DATA_FIXER_NOTICE = "No data fixer registered for";

  public ClientTestLog() {
    this.getOutputs().upToDateWhen(task -> false);
  }

  // A log can hold bytes that are no valid UTF-8, which Files.readAllLines would refuse.
  private static List<String> linesOf(File file) {
    if (!file.isFile()) {
      return List.of();
    }

    try {
      return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).lines().toList();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @Internal
  public abstract Property<String> getArtifactRunName();

  @Internal
  public abstract DirectoryProperty getArtifactsRoot();

  @Internal
  public abstract DirectoryProperty getGameDirectory();

  @Internal
  public abstract DirectoryProperty getToolkitDirectory();

  @Internal
  public abstract DirectoryProperty getResultsDirectory();

  @Internal
  public abstract RegularFileProperty getReport();

  @Internal
  public abstract ListProperty<String> getErrorLogMarkers();

  @Internal
  public abstract ListProperty<String> getSecrets();

  @Internal
  public abstract Property<Boolean> getTestTaskFailed();

  private List<String> errorLinesOf(List<String> logLines) {
    List<String> markers =
        this.getErrorLogMarkers().get().stream().filter(marker -> !marker.isBlank()).toList();
    return logLines.stream()
        .filter(line -> markers.stream().anyMatch(line::contains))
        .filter(line -> ERROR_LINE.matcher(line).find())
        .filter(line -> !line.contains(VANILLA_DATA_FIXER_NOTICE))
        .toList();
  }

  private void discardResultsSoTheTestTaskRunsAgain() {
    try {
      RunArtifacts.deleteDirectory(this.getResultsDirectory().get().getAsFile());
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @TaskAction
  public void checkLog() {
    File gameDirectory = this.getGameDirectory().get().getAsFile();
    File toolkitDirectory = this.getToolkitDirectory().get().getAsFile();
    File gameLog = new File(gameDirectory, "logs/latest.log");
    File sessionFile = new File(toolkitDirectory, SessionSecretCapture.SESSION_FILE_NAME);
    List<String> secrets = this.getSecrets().get();
    List<File> crashReports =
        RunArtifacts.listSorted(new File(gameDirectory, "crash-reports"), File::isFile);
    List<String> logLines = linesOf(gameLog);

    List<String> failures = new ArrayList<>();
    if (!crashReports.isEmpty()) {
      failures.add(
          "The client wrote "
              + crashReports.size()
              + " crash report(s): "
              + String.join(", ", crashReports.stream().map(File::getName).toList())
              + ".");
    }
    List<String> errorLines = this.errorLinesOf(logLines);
    if (!errorLines.isEmpty()) {
      failures.add(
          "The client log carries "
              + errorLines.size()
              + " error line(s) for "
              + String.join(", ", this.getErrorLogMarkers().get())
              + ":"
              + System.lineSeparator()
              + String.join(System.lineSeparator(), errorLines));
    }
    List<String> modLoadingWarningLines =
        logLines.stream().filter(line -> line.contains(MOD_LOADING_WARNING_MARKER)).toList();
    if (!modLoadingWarningLines.isEmpty()) {
      failures.add(
          "The loader reported "
              + modLoadingWarningLines.size()
              + " mod loading warning(s):"
              + System.lineSeparator()
              + String.join(System.lineSeparator(), modLoadingWarningLines));
    }
    if (sessionFile.isFile()) {
      failures.add("The client left " + sessionFile + " behind, so it did not stop cleanly.");
    }
    boolean secretLeaked =
        secrets.stream()
            .filter(secret -> !secret.isEmpty())
            .anyMatch(secret -> logLines.stream().anyMatch(line -> line.contains(secret)));
    if (secretLeaked) {
      failures.add("A secret of this run appears in " + gameLog + ".");
    }

    Map<String, File> texts = new LinkedHashMap<>();
    texts.put(RunArtifacts.GAME_LOG_FILE_NAME, gameLog);
    texts.put("launch.log", new File(toolkitDirectory, "launch.log"));
    texts.put("toolkit.properties", new File(toolkitDirectory, "toolkit.properties"));
    texts.put("options.txt", new File(gameDirectory, "options.txt"));
    for (File crashReport : crashReports) {
      texts.put("crash-reports/" + crashReport.getName(), crashReport);
    }

    String status = null;
    if (!failures.isEmpty() || this.getTestTaskFailed().getOrElse(false)) {
      status = "failed";
    }
    new RunArtifacts(this.getArtifactsRoot().get().getAsFile(), this.getLogger())
        .finish(
            this.getArtifactRunName().get(),
            new RunArtifactSources(
                texts,
                new File(toolkitDirectory, "evidence"),
                this.getResultsDirectory().get().getAsFile(),
                this.getReport().get().getAsFile(),
                secrets,
                failures,
                status));

    if (!failures.isEmpty()) {
      this.discardResultsSoTheTestTaskRunsAgain();
      throw new GradleException(
          "The client run "
              + this.getArtifactRunName().get()
              + " failed its log check:"
              + System.lineSeparator()
              + String.join(System.lineSeparator(), failures));
    }
  }
}
