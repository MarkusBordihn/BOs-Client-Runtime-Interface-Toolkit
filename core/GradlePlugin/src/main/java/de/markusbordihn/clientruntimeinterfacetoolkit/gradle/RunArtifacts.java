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

import groovy.json.JsonOutput;
import groovy.json.JsonSlurper;
import java.io.File;
import java.io.FileFilter;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.xml.parsers.DocumentBuilderFactory;
import org.gradle.api.logging.Logger;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

record RunArtifacts(File root, Logger logger) {

  static final String DIRECTORY_NAME = ".client_test";
  static final String GAME_LOG_FILE_NAME = "game.log";
  static final String ERROR_EXTRACT_FILE_NAME = "game-errors.log";

  private static final long MAXIMUM_COPY_BYTES = 5L * 1024 * 1024;
  private static final int MAXIMUM_ERROR_LINES = 2000;
  private static final String REDACTED = "<redacted>";
  private static final Pattern PROBLEM_LINE = Pattern.compile("\\bWARN\\b|\\bERROR\\b|\\bFATAL\\b");
  private static final Object INDEX_LOCK = new Object();

  private static Map<String, Object> readRun(File runDirectory) {
    File file = new File(runDirectory, "run.json");
    if (!file.isFile()) {
      return null;
    }

    try {
      Object parsed = new JsonSlurper().parse(file, StandardCharsets.UTF_8.name());
      if (!(parsed instanceof Map<?, ?> facts)) {
        return null;
      }

      Map<String, Object> copy = new LinkedHashMap<>();
      facts.forEach((key, value) -> copy.put(key.toString(), value));
      return copy;
    } catch (Exception e) {
      return null;
    }
  }

  private static void writeRun(File runDirectory, Map<String, Object> facts) throws IOException {
    Files.createDirectories(runDirectory.toPath());
    writeText(
        new File(runDirectory, "run.json"),
        JsonOutput.prettyPrint(JsonOutput.toJson(facts)) + System.lineSeparator());
  }

  private static void writeText(File target, String text) throws IOException {
    Files.createDirectories(target.toPath().getParent());
    Files.writeString(target.toPath(), text, StandardCharsets.UTF_8);
  }

  private static String lines(List<String> lines) {
    return String.join(System.lineSeparator(), lines) + System.lineSeparator();
  }

  private static String readTail(File source, List<String> secrets) throws IOException {
    long length = source.length();
    String text;
    try (InputStream stream = Files.newInputStream(source.toPath())) {
      if (length > MAXIMUM_COPY_BYTES) {
        stream.skipNBytes(length - MAXIMUM_COPY_BYTES);
      }
      text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    }

    for (String secret : secrets) {
      if (secret != null && !secret.isEmpty()) {
        text = text.replace(secret, REDACTED);
      }
    }
    return text;
  }

  private static boolean copyText(File source, File target, List<String> secrets)
      throws IOException {
    if (source == null || !source.isFile()) {
      return false;
    }

    boolean truncated = source.length() > MAXIMUM_COPY_BYTES;
    String prefix = "";
    if (truncated) {
      prefix =
          "... the first "
              + (source.length() - MAXIMUM_COPY_BYTES)
              + " bytes were dropped ..."
              + System.lineSeparator();
    }
    writeText(target, prefix + readTail(source, secrets));
    return truncated;
  }

  private static void copyBinary(File source, File target) throws IOException {
    if (source == null || !source.isFile() || source.length() > MAXIMUM_COPY_BYTES) {
      return;
    }

    Files.createDirectories(target.toPath().getParent());
    Files.copy(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
  }

  static void deleteDirectory(File directory) throws IOException {
    if (!directory.exists()) {
      return;
    }

    try (Stream<Path> paths = Files.walk(directory.toPath())) {
      for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
        Files.delete(path);
      }
    }
  }

  static List<File> listSorted(File directory, FileFilter filter) {
    File[] files = directory == null ? null : directory.listFiles(filter);
    if (files == null) {
      return List.of();
    }

    return Arrays.stream(files).sorted(Comparator.comparing(File::getName)).toList();
  }

  private static int copyEvidence(File source, File target, List<String> secrets)
      throws IOException {
    if (source == null || !source.isDirectory()) {
      return 0;
    }

    deleteDirectory(target);
    List<File> bundles = listSorted(source, File::isDirectory);
    for (File bundle : bundles) {
      for (File file : listSorted(bundle, File::isFile)) {
        File copy = new File(new File(target, bundle.getName()), file.getName());
        if (file.getName().endsWith(".png")) {
          copyBinary(file, copy);
        } else {
          copyText(file, copy, secrets);
        }
      }
    }
    return bundles.size();
  }

  private static void writeErrorExtract(File source, File target) throws IOException {
    if (!source.isFile()) {
      return;
    }

    List<String> problemLines =
        Files.readString(source.toPath(), StandardCharsets.UTF_8)
            .lines()
            .filter(line -> PROBLEM_LINE.matcher(line).find())
            .toList();
    if (problemLines.isEmpty()) {
      writeText(target, lines(List.of("No warning, error or fatal line.")));
      return;
    }

    int firstKept = Math.max(0, problemLines.size() - MAXIMUM_ERROR_LINES);
    writeText(target, lines(problemLines.subList(firstKept, problemLines.size())));
  }

  private static int intAttribute(Element element, String name) {
    String value = element.getAttribute(name);
    return value.isEmpty() ? 0 : Integer.parseInt(value);
  }

  private static List<Element> problemsOf(Element testCase) {
    List<Element> problems = new ArrayList<>();
    NodeList children = testCase.getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
      Node child = children.item(i);
      if (child instanceof Element element
          && (element.getTagName().equals("failure") || element.getTagName().equals("error"))) {
        problems.add(element);
      }
    }
    return problems;
  }

  static JUnitResults junitResults(File resultDirectory) throws Exception {
    List<File> resultFiles =
        listSorted(resultDirectory, candidate -> candidate.getName().endsWith(".xml"));
    int tests = 0;
    int failed = 0;
    int skipped = 0;
    List<String> failedTests = new ArrayList<>();
    List<TestFailure> failures = new ArrayList<>();
    DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
    for (File resultFile : resultFiles) {
      Element suite = factory.newDocumentBuilder().parse(resultFile).getDocumentElement();
      tests += intAttribute(suite, "tests");
      failed += intAttribute(suite, "failures") + intAttribute(suite, "errors");
      skipped += intAttribute(suite, "skipped");
      NodeList testCases = suite.getElementsByTagName("testcase");
      for (int i = 0; i < testCases.getLength(); i++) {
        Element testCase = (Element) testCases.item(i);
        List<Element> problems = problemsOf(testCase);
        if (problems.isEmpty()) {
          continue;
        }

        String name = testCase.getAttribute("classname") + "." + testCase.getAttribute("name");
        failedTests.add(name);
        for (Element problem : problems) {
          failures.add(
              new TestFailure(name, problem.getAttribute("message"), problem.getTextContent()));
        }
      }
    }
    return new JUnitResults(
        tests, tests - failed - skipped, skipped, failed, failedTests, failures, resultFiles);
  }

  private static void writeSummary(
      File runDirectory, Map<String, Object> facts, JUnitResults results) throws IOException {
    List<String> summaryLines = new ArrayList<>();
    summaryLines.add("# " + facts.get("run"));
    summaryLines.add("");
    summaryLines.add("- Status: " + facts.get("status"));
    if (facts.get("startedAt") != null) {
      summaryLines.add("- Started: " + facts.get("startedAt"));
    }
    if (facts.get("finishedAt") != null) {
      summaryLines.add("- Finished: " + facts.get("finishedAt"));
    }
    if (facts.get("scenario") != null) {
      String scenario = facts.get("scenario").toString();
      summaryLines.add("- Scenario: " + (scenario.isEmpty() ? "none" : scenario));
    }
    if (results.tests() > 0) {
      summaryLines.add(
          "- Tests: "
              + results.tests()
              + " run, "
              + results.passed()
              + " passed, "
              + results.skipped()
              + " skipped, "
              + results.failed()
              + " failed");
    }
    if (facts.get("evidenceBundles") != null) {
      summaryLines.add("- Evidence: " + facts.get("evidenceBundles") + " bundles in evidence/");
    }
    if (facts.get("notes") instanceof List<?> notes) {
      notes.forEach(note -> summaryLines.add("- " + note));
    }
    if (facts.get("report") != null) {
      summaryLines.add("- Report: " + facts.get("report"));
    }
    if (!results.failedTests().isEmpty()) {
      summaryLines.add("");
      summaryLines.add("## Failed");
      summaryLines.add("");
      results.failedTests().forEach(failedTest -> summaryLines.add("- " + failedTest));
    }
    writeText(new File(runDirectory, "summary.md"), lines(summaryLines));

    File failuresFile = new File(runDirectory, "failures.md");
    if (results.failures().isEmpty()) {
      Files.deleteIfExists(failuresFile.toPath());
      return;
    }

    List<String> failureLines = new ArrayList<>();
    failureLines.add("# Failures of " + facts.get("run"));
    for (TestFailure failure : results.failures()) {
      failureLines.addAll(
          List.of(
              "",
              "## " + failure.test(),
              "",
              failure.message(),
              "",
              "```text",
              failure.detail(),
              "```"));
    }
    writeText(failuresFile, lines(failureLines));
  }

  private static String countsOf(Map<String, Object> facts) {
    Object tests = facts.get("tests");
    if (tests == null || "0".equals(tests.toString())) {
      return "-";
    }

    Object failed = facts.get("failed");
    return tests + " run, " + (failed == null ? 0 : failed) + " failed";
  }

  static String fileUri(File file) throws URISyntaxException {
    return new URI("file", "", file.toURI().getPath(), null, null).toString();
  }

  private void writeIndex() throws IOException {
    synchronized (INDEX_LOCK) {
      if (!this.root.isDirectory()) {
        return;
      }

      List<String> indexLines =
          new ArrayList<>(
              List.of(
                  "# Run artifacts",
                  "",
                  "One directory per task, holding the artifacts of its last run. Everything here"
                      + " is generated and ignored by git; delete the directory at any time.",
                  "",
                  "| Run | Status | Finished | Tests |",
                  "| --- | --- | --- | --- |"));
      for (File runDirectory : listSorted(this.root, File::isDirectory)) {
        Map<String, Object> facts = readRun(runDirectory);
        if (facts == null) {
          continue;
        }

        Object finishedAt = facts.get("finishedAt");
        String name = runDirectory.getName();
        indexLines.add(
            "| ["
                + name
                + "]("
                + name
                + "/summary.md) | "
                + facts.get("status")
                + " | "
                + (finishedAt == null ? "-" : finishedAt)
                + " | "
                + countsOf(facts)
                + " |");
      }
      writeText(new File(this.root, "index.md"), lines(indexLines));
    }
  }

  File directoryOf(String runName) {
    return new File(this.root, runName);
  }

  void begin(String runName, Map<String, String> facts) {
    try {
      File runDirectory = this.directoryOf(runName);
      deleteDirectory(runDirectory);
      Map<String, Object> started = new LinkedHashMap<>();
      started.put("run", runName);
      started.put("status", "running");
      started.put("startedAt", Instant.now().toString());
      started.putAll(new TreeMap<>(facts));
      writeRun(runDirectory, started);
      this.writeIndex();
    } catch (Exception e) {
      this.logger.warn("Could not prepare the run artifacts of {}: {}", runName, e.getMessage());
    }
  }

  void finish(String runName, RunArtifactSources sources) {
    File runDirectory = this.directoryOf(runName);
    Map<String, Object> facts = readRun(runDirectory);
    if (facts == null) {
      facts = new LinkedHashMap<>(Map.of("run", runName, "status", "incomplete"));
    }
    JUnitResults results = JUnitResults.EMPTY;

    try {
      Files.createDirectories(runDirectory.toPath());
      List<String> truncated = new ArrayList<>();
      for (Map.Entry<String, File> text : sources.texts().entrySet()) {
        if (copyText(text.getValue(), new File(runDirectory, text.getKey()), sources.secrets())) {
          truncated.add(text.getKey());
        }
      }

      writeErrorExtract(
          new File(runDirectory, GAME_LOG_FILE_NAME),
          new File(runDirectory, ERROR_EXTRACT_FILE_NAME));

      int evidenceBundles =
          copyEvidence(
              sources.evidenceFrom(), new File(runDirectory, "evidence"), sources.secrets());

      results = junitResults(sources.resultsDirectory());
      if (!results.files().isEmpty()) {
        File resultsDirectory = new File(runDirectory, "results");
        deleteDirectory(resultsDirectory);
        for (File resultFile : results.files()) {
          copyText(resultFile, new File(resultsDirectory, resultFile.getName()), sources.secrets());
        }
      }

      facts.put("finishedAt", Instant.now().toString());
      facts.put("tests", results.tests());
      facts.put("passed", results.passed());
      facts.put("skipped", results.skipped());
      facts.put("failed", results.failed());
      if (sources.notes().isEmpty()) {
        facts.remove("notes");
      } else {
        facts.put("notes", sources.notes());
      }
      if (!truncated.isEmpty()) {
        facts.put("truncated", truncated);
      }
      if (evidenceBundles > 0) {
        facts.put("evidenceBundles", Integer.toString(evidenceBundles));
      } else {
        facts.remove("evidenceBundles");
      }
      if (sources.report() != null) {
        facts.put("report", fileUri(sources.report()));
      }
      String status = sources.status();
      if (status == null) {
        status = results.failed() == 0 ? "passed" : "failed";
      }
      facts.put("status", status);
    } catch (Exception e) {
      facts.put("collectorError", e.getClass().getSimpleName() + ": " + e.getMessage());
      this.logger.warn("Could not collect the run artifacts of {}: {}", runName, e.getMessage());
    }

    try {
      writeRun(runDirectory, facts);
      writeSummary(runDirectory, facts, results);
      this.writeIndex();
      this.logger.lifecycle("Run artifacts of {} are in {}.", runName, runDirectory);
    } catch (Exception e) {
      this.logger.warn("Could not write the run artifacts of {}: {}", runName, e.getMessage());
    }
  }

  record TestFailure(String test, String message, String detail) {}

  record JUnitResults(
      int tests,
      int passed,
      int skipped,
      int failed,
      List<String> failedTests,
      List<TestFailure> failures,
      List<File> files) {

    static final JUnitResults EMPTY = new JUnitResults(0, 0, 0, 0, List.of(), List.of(), List.of());
  }

  record RunArtifactSources(
      Map<String, File> texts,
      File evidenceFrom,
      File resultsDirectory,
      File report,
      List<String> secrets,
      List<String> notes,
      String status) {

    RunArtifactSources(Map<String, File> texts, String status) {
      this(texts, null, null, null, List.of(), List.of(), status);
    }
  }
}
