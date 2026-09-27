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

package de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateSection;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RecordedAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RecordedEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunBundle;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunCheckpoint;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunFailure;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunNote;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.StateResponses;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class EvidenceWriter {

  public static final String DIRECTORY_NAME = "evidence";
  public static final String CAPTURES_DIRECTORY_NAME = "captures";
  public static final String FILE_RUN = "run.json";
  public static final String FILE_ACTIONS = "actions.ndjson";
  public static final String FILE_EVENTS = "events.ndjson";
  public static final String FILE_SNAPSHOTS = "snapshots.ndjson";
  public static final String FILE_NOTES = "notes.ndjson";
  public static final String FILE_FAILURE = "failure.json";
  public static final String FILE_SCREENSHOT = "screenshot.png";
  public static final String FILE_LOG_EXCERPT = "client-log-excerpt.txt";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final DateTimeFormatter DIRECTORY_DATE =
      DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneId.systemDefault());
  private static final Set<StateSection> SNAPSHOT_SECTIONS =
      EnumSet.of(
          StateSection.PLAYER,
          StateSection.HOTBAR,
          StateSection.INVENTORY,
          StateSection.TARGET,
          StateSection.SCREEN,
          StateSection.WORLD);
  private static final long SHUTDOWN_TIMEOUT_MILLIS = 2000L;

  private final Path evidenceDirectory;
  private final Path gameDirectory;
  private final LogExcerptCollector logExcerptCollector;
  private final int keepRuns;
  private final ExecutorService worker;

  public EvidenceWriter(
      Path evidenceDirectory,
      Path gameDirectory,
      LogExcerptCollector logExcerptCollector,
      int keepRuns) {
    this.evidenceDirectory = evidenceDirectory;
    this.gameDirectory = gameDirectory;
    this.logExcerptCollector = logExcerptCollector;
    this.keepRuns = keepRuns;
    this.worker =
        Executors.newSingleThreadExecutor(
            body -> {
              Thread thread = new Thread(body, Constants.MOD_ID + "-evidence-worker");
              thread.setDaemon(true);
              return thread;
            });
  }

  public static String directoryName(RunDescriptor descriptor) {
    return DIRECTORY_DATE.format(descriptor.startedAt()) + "-" + descriptor.runId();
  }

  private static boolean isRunDirectory(Path directory) {
    return !CAPTURES_DIRECTORY_NAME.equals(directory.getFileName().toString());
  }

  private static void writeText(Path target, String text) throws IOException {
    Files.writeString(target, SecretRedactor.redact(text), StandardCharsets.UTF_8);
  }

  private static JsonObject describeRun(RunBundle bundle) {
    RunDescriptor descriptor = bundle.descriptor();
    JsonObject described = new JsonObject();
    described.addProperty("runId", descriptor.runId());
    described.addProperty("name", descriptor.name());
    described.add("tags", strings(descriptor.tags()));
    described.addProperty("sessionId", descriptor.sessionId());
    described.addProperty("startedAt", descriptor.startedAt().toString());
    described.addProperty("endedAt", bundle.endedAt().toString());
    described.addProperty("status", bundle.status().name());
    if (bundle.reason() != null) {
      described.addProperty("reason", bundle.reason());
    }
    described.addProperty("loader", Constants.LOADER_NAME);
    described.addProperty("modVersion", Constants.MOD_VERSION);
    described.addProperty("minecraftVersion", Constants.MINECRAFT_VERSION);
    described.add("checkpoints", checkpoints(bundle.checkpoints()));
    described.add("counts", counts(bundle));

    return described;
  }

  private static JsonObject counts(RunBundle bundle) {
    JsonObject counted = new JsonObject();
    counted.addProperty("actions", bundle.actions().size());
    counted.addProperty("events", bundle.events().size());
    counted.addProperty("snapshots", bundle.snapshots().size());
    counted.addProperty("notes", bundle.notes().size());
    counted.addProperty("droppedActions", bundle.droppedActions());
    counted.addProperty("droppedEvents", bundle.droppedEvents());
    counted.addProperty("droppedSnapshots", bundle.droppedSnapshots());
    counted.addProperty("droppedNotes", bundle.droppedNotes());

    return counted;
  }

  private static JsonArray checkpoints(List<RunCheckpoint> checkpoints) {
    JsonArray described = new JsonArray();
    for (RunCheckpoint checkpoint : checkpoints) {
      JsonObject entry = new JsonObject();
      entry.addProperty("name", checkpoint.name());
      entry.addProperty("at", checkpoint.at().toString());
      entry.addProperty("sequence", checkpoint.sequence());
      entry.addProperty("gameTick", checkpoint.gameTick());
      if (checkpoint.screenshotFile() != null) {
        entry.addProperty("screenshot", checkpoint.screenshotFile());
      }
      described.add(entry);
    }

    return described;
  }

  private static JsonObject describeFailure(RunFailure failure) {
    JsonObject described = new JsonObject();
    described.addProperty("at", failure.at().toString());
    described.addProperty("source", failure.source());
    described.addProperty("reason", failure.reason());
    ApiError error = failure.error();
    if (error != null) {
      JsonObject describedError = new JsonObject();
      describedError.addProperty("code", error.code().name());
      describedError.addProperty("message", error.message());
      if (error.data() != null) {
        describedError.add("data", error.data());
      }
      described.add("error", describedError);
    }

    return described;
  }

  private static String actions(List<RecordedAction> actions) {
    List<JsonObject> lines = new ArrayList<>(actions.size());
    for (RecordedAction action : actions) {
      JsonObject entry = new JsonObject();
      entry.addProperty("at", action.at().toString());
      entry.addProperty("requestId", action.requestId());
      entry.addProperty("command", action.command());
      entry.addProperty("outcome", action.outcome());
      lines.add(entry);
    }

    return join(lines);
  }

  private static String events(List<RecordedEvent> events) {
    List<JsonObject> lines = new ArrayList<>(events.size());
    for (RecordedEvent event : events) {
      JsonObject entry = new JsonObject();
      entry.addProperty("at", event.at().toString());
      entry.addProperty("event", event.event());
      entry.addProperty("sequence", event.sequence());
      entry.addProperty("gameTick", event.gameTick());
      lines.add(entry);
    }

    return join(lines);
  }

  private static String notes(List<RunNote> notes) {
    List<JsonObject> lines = new ArrayList<>(notes.size());
    for (RunNote note : notes) {
      JsonObject entry = new JsonObject();
      entry.addProperty("at", note.at().toString());
      entry.addProperty("contributedBy", note.contributor().wireName());
      entry.addProperty("name", note.name());
      entry.add("data", note.data());
      lines.add(entry);
    }

    return join(lines);
  }

  private static String snapshots(List<RuntimeSnapshot> snapshots) {
    List<JsonObject> lines = new ArrayList<>(snapshots.size());
    for (RuntimeSnapshot snapshot : snapshots) {
      JsonObject entry = new JsonObject();
      entry.addProperty("sequence", snapshot.sequence());
      entry.addProperty("capturedAt", snapshot.capturedAt().toString());
      entry.addProperty("gameTick", snapshot.gameTick());
      entry.add(
          "state",
          StateResponses.sections(
              StateResponses.availableSections(SNAPSHOT_SECTIONS, snapshot, null), snapshot, null));
      lines.add(entry);
    }

    return join(lines);
  }

  private static String join(List<JsonObject> lines) {
    StringBuilder text = new StringBuilder(lines.size() * 128);
    for (JsonObject line : lines) {
      text.append(line).append(System.lineSeparator());
    }

    return text.toString();
  }

  private static JsonArray strings(List<String> values) {
    JsonArray array = new JsonArray();
    for (String value : values) {
      array.add(value);
    }

    return array;
  }

  public Path directoryFor(RunDescriptor descriptor) {
    return this.evidenceDirectory.resolve(directoryName(descriptor));
  }

  public Path capturesDirectory() {
    return this.evidenceDirectory.resolve(CAPTURES_DIRECTORY_NAME);
  }

  public String reportedPath(Path path) {
    if (this.gameDirectory == null || !path.startsWith(this.gameDirectory)) {
      return path.getFileName().toString();
    }

    return this.gameDirectory.relativize(path).toString().replace('\\', '/');
  }

  public CompletableFuture<Path> write(RunBundle bundle) {
    return CompletableFuture.supplyAsync(() -> writeBundle(bundle), this.worker);
  }

  public CompletableFuture<Path> writeScreenshot(
      RunDescriptor descriptor, String fileName, byte[] image) {
    return CompletableFuture.supplyAsync(
        () -> {
          Path directory = directoryFor(descriptor);
          try {
            Files.createDirectories(directory);
            Path target = directory.resolve(fileName);
            Files.write(target, image);

            return target;
          } catch (IOException writeFailure) {
            throw new EvidenceWriteException(directory, writeFailure);
          }
        },
        this.worker);
  }

  public void stop() {
    this.worker.shutdown();
    try {
      if (!this.worker.awaitTermination(SHUTDOWN_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)) {
        this.worker.shutdownNow();
      }
    } catch (InterruptedException interrupted) {
      this.worker.shutdownNow();
      Thread.currentThread().interrupt();
    }
  }

  private Path writeBundle(RunBundle bundle) {
    Path directory = directoryFor(bundle.descriptor());
    try {
      Files.createDirectories(directory);
      writeText(directory.resolve(FILE_RUN), describeRun(bundle).toString());
      writeText(directory.resolve(FILE_ACTIONS), actions(bundle.actions()));
      writeText(directory.resolve(FILE_EVENTS), events(bundle.events()));
      writeText(directory.resolve(FILE_SNAPSHOTS), snapshots(bundle.snapshots()));
      if (!bundle.notes().isEmpty()) {
        writeText(directory.resolve(FILE_NOTES), notes(bundle.notes()));
      }
      if (bundle.failure() != null) {
        writeText(directory.resolve(FILE_FAILURE), describeFailure(bundle.failure()).toString());
      }
      writeLogExcerpt(directory, bundle);
    } catch (IOException writeFailure) {
      throw new EvidenceWriteException(directory, writeFailure);
    }
    applyRetention();

    return directory;
  }

  private void writeLogExcerpt(Path directory, RunBundle bundle) throws IOException {
    if (this.logExcerptCollector == null) {
      return;
    }

    String excerpt = this.logExcerptCollector.collect(bundle.descriptor().startedAt());
    if (!excerpt.isEmpty()) {
      writeText(directory.resolve(FILE_LOG_EXCERPT), excerpt);
    }
  }

  private void applyRetention() {
    List<Path> runDirectories;
    try (Stream<Path> entries = Files.list(this.evidenceDirectory)) {
      runDirectories =
          entries
              .filter(Files::isDirectory)
              .filter(EvidenceWriter::isRunDirectory)
              .sorted(Comparator.comparing(directory -> directory.getFileName().toString()))
              .toList();
    } catch (IOException listFailure) {
      log.warn("Could not list the evidence directory {}.", this.evidenceDirectory, listFailure);
      return;
    }

    for (int i = 0; i < runDirectories.size() - this.keepRuns; i++) {
      remove(runDirectories.get(i));
    }
  }

  private void remove(Path runDirectory) {
    try (Stream<Path> files = Files.list(runDirectory)) {
      for (Path file : files.toList()) {
        if (Files.isRegularFile(file)) {
          Files.delete(file);
        }
      }
    } catch (IOException removeFailure) {
      log.warn("Could not clear the evidence run {}.", runDirectory, removeFailure);
      return;
    }

    try {
      Files.delete(runDirectory);
    } catch (IOException removeFailure) {
      log.warn("Could not remove the evidence run {}.", runDirectory, removeFailure);
    }
  }
}
