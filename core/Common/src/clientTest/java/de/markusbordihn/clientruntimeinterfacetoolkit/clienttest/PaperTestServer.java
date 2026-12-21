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

package de.markusbordihn.clientruntimeinterfacetoolkit.clienttest;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

final class PaperTestServer implements AutoCloseable {

  static final String SERVER_JAR_PROPERTY = "clientruntime.paperServerJar";
  static final String PLUGIN_JAR_PROPERTY = "clientruntime.paperPluginJar";
  static final String DIRECTORY_PROPERTY = "clientruntime.paperServerDirectory";

  private static final String LOOPBACK_ADDRESS = "127.0.0.1";
  private static final String PLUGIN_NAME = "ClientRuntimeInterfaceToolkit";
  private static final String PLUGIN_JAR_NAME = PLUGIN_NAME + ".jar";
  private static final String DEFAULT_MOTD = "A Paper test server";
  private static final String STOP_COMMAND = "stop";
  private static final String AGREE_TO_EULA = "-Dcom.mojang.eula.agree=true";
  private static final String SKIP_OUTDATED_BUILD_DELAY = "-DIReallyKnowWhatIAmDoingISwear=true";
  private static final int OUTPUT_TAIL_LINES = 40;
  private static final List<String> WORLD_FOLDERS =
      List.of("world", "world_nether", "world_the_end");

  // Paperclip patches the vanilla server on the first start, which takes about a minute alone.
  private static final Duration START_TIMEOUT = Duration.ofMinutes(4);
  private static final Duration STOP_TIMEOUT = Duration.ofSeconds(60);
  private static final Duration OUTPUT_POLL_INTERVAL = Duration.ofMillis(100);
  private static final Pattern STARTED = Pattern.compile("Done \\([0-9.,]+s\\)!");
  // Paper colors command feedback such as NBT with ANSI codes even when the output is a pipe.
  private static final Pattern ANSI_ESCAPE = Pattern.compile("\u001B\\[[0-9;]*m");

  private final Process process;
  private final int port;
  private final List<String> output = new CopyOnWriteArrayList<>();

  private PaperTestServer(Process process, int port) {
    this.process = process;
    this.port = port;
    Thread outputReader = new Thread(this::readOutput, "Paper test server output");
    outputReader.setDaemon(true);
    outputReader.start();
  }

  static PaperTestServer startWithoutPlugin(String motd) throws IOException {
    Path directory = serverDirectory();
    removePlugin(directory);
    return start(directory, motd);
  }

  static PaperTestServer startWithPlugin(String pluginConfig) throws IOException {
    Path directory = serverDirectory();
    removePlugin(directory);
    Path pluginDirectory = directory.resolve("plugins");
    Files.createDirectories(pluginDirectory.resolve(PLUGIN_NAME));
    Files.copy(
        Path.of(requiredProperty(PLUGIN_JAR_PROPERTY)),
        pluginDirectory.resolve(PLUGIN_JAR_NAME),
        StandardCopyOption.REPLACE_EXISTING);
    Files.writeString(
        pluginDirectory.resolve(PLUGIN_NAME).resolve("config.yml"),
        pluginConfig,
        StandardCharsets.UTF_8);
    return start(directory, DEFAULT_MOTD);
  }

  private static PaperTestServer start(Path directory, String motd) throws IOException {
    removeWorldsOfEarlierStarts(directory);
    int port = freeLoopbackPort();
    Files.writeString(directory.resolve("eula.txt"), "eula=true\n", StandardCharsets.UTF_8);
    writeServerProperties(directory, port, motd);

    ProcessBuilder builder =
        new ProcessBuilder(
            javaExecutable(),
            "-Xmx1G",
            AGREE_TO_EULA,
            SKIP_OUTDATED_BUILD_DELAY,
            "-jar",
            requiredProperty(SERVER_JAR_PROPERTY),
            "--nogui");
    builder.directory(directory.toFile());
    builder.redirectErrorStream(true);
    PaperTestServer server = new PaperTestServer(builder.start(), port);
    try {
      server.awaitOutput(STARTED, START_TIMEOUT);
    } catch (RuntimeException e) {
      server.close();
      throw e;
    }

    return server;
  }

  private static Path serverDirectory() throws IOException {
    return Files.createDirectories(Path.of(requiredProperty(DIRECTORY_PROPERTY)));
  }

  private static void removeWorldsOfEarlierStarts(Path directory) throws IOException {
    for (String worldFolder : WORLD_FOLDERS) {
      Path world = directory.resolve(worldFolder);
      if (!Files.exists(world)) {
        continue;
      }

      try (Stream<Path> paths = Files.walk(world)) {
        for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
          Files.delete(path);
        }
      }
    }
  }

  private static void removePlugin(Path directory) throws IOException {
    Path pluginDirectory = directory.resolve("plugins");
    Files.deleteIfExists(pluginDirectory.resolve(PLUGIN_JAR_NAME));
    Files.deleteIfExists(pluginDirectory.resolve(PLUGIN_NAME).resolve("config.yml"));
  }

  private static void writeServerProperties(Path directory, int port, String motd)
      throws IOException {
    Properties properties = new Properties();
    properties.setProperty("server-ip", LOOPBACK_ADDRESS);
    properties.setProperty("server-port", Integer.toString(port));
    properties.setProperty("online-mode", "false");
    properties.setProperty("enforce-secure-profile", "false");
    properties.setProperty("motd", motd);
    properties.setProperty("level-type", "minecraft:flat");
    properties.setProperty("generate-structures", "false");
    properties.setProperty("difficulty", "peaceful");
    properties.setProperty("spawn-monsters", "false");
    properties.setProperty("spawn-animals", "false");
    properties.setProperty("spawn-npcs", "false");
    properties.setProperty("spawn-protection", "0");
    properties.setProperty("white-list", "false");
    properties.setProperty("allow-nether", "false");
    properties.setProperty("view-distance", "4");
    properties.setProperty("simulation-distance", "4");
    properties.setProperty("max-players", "2");
    try (OutputStream stream = Files.newOutputStream(directory.resolve("server.properties"))) {
      properties.store(stream, null);
    }
  }

  private static int freeLoopbackPort() throws IOException {
    try (ServerSocket socket = new ServerSocket(0, 0, InetAddress.getLoopbackAddress())) {
      return socket.getLocalPort();
    }
  }

  private static String javaExecutable() {
    return ProcessHandle.current().info().command().orElse("java");
  }

  private static String requiredProperty(String name) {
    String value = System.getProperty(name, "");
    if (value.isBlank()) {
      throw new IllegalStateException(name + " is not set; run the clientServerTest tasks.");
    }

    return value;
  }

  String address() {
    return LOOPBACK_ADDRESS + ":" + this.port;
  }

  void runConsoleCommand(String command) {
    try {
      OutputStream input = this.process.getOutputStream();
      input.write((command + "\n").getBytes(StandardCharsets.UTF_8));
      input.flush();
    } catch (IOException e) {
      throw new UncheckedIOException("The Paper test server no longer reads its console.", e);
    }
  }

  String awaitOutput(Pattern pattern, Duration timeout) {
    Instant deadline = Instant.now().plus(timeout);
    while (Instant.now().isBefore(deadline)) {
      Optional<String> match = this.firstMatch(pattern);
      if (match.isPresent()) {
        return match.get();
      }
      if (!this.process.isAlive()) {
        throw new IllegalStateException(
            "The Paper test server exited with "
                + this.process.exitValue()
                + " before it printed "
                + pattern.pattern()
                + ":\n"
                + this.outputTail());
      }

      try {
        Thread.sleep(OUTPUT_POLL_INTERVAL.toMillis());
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IllegalStateException("Interrupted while waiting for the Paper test server.", e);
      }
    }

    throw new IllegalStateException(
        "The Paper test server did not print "
            + pattern.pattern()
            + " within "
            + timeout.toSeconds()
            + " s:\n"
            + this.outputTail());
  }

  private Optional<String> firstMatch(Pattern pattern) {
    for (String line : this.output) {
      Matcher matcher = pattern.matcher(line);
      if (matcher.find()) {
        if (matcher.groupCount() > 0) {
          return Optional.of(matcher.group(1));
        }

        return Optional.of(line);
      }
    }

    return Optional.empty();
  }

  private String outputTail() {
    List<String> lines = List.copyOf(this.output);
    int firstLine = Math.max(0, lines.size() - OUTPUT_TAIL_LINES);
    return String.join("\n", lines.subList(firstLine, lines.size()));
  }

  private void readOutput() {
    try (BufferedReader reader =
        new BufferedReader(
            new InputStreamReader(this.process.getInputStream(), StandardCharsets.UTF_8))) {
      String line;
      while ((line = reader.readLine()) != null) {
        this.output.add(ANSI_ESCAPE.matcher(line).replaceAll(""));
      }
    } catch (IOException e) {
      this.output.add("Reading the server output failed: " + e.getMessage());
    }
  }

  @Override
  public void close() {
    if (this.process.isAlive()) {
      try {
        this.runConsoleCommand(STOP_COMMAND);
        if (this.process.waitFor(STOP_TIMEOUT.toSeconds(), TimeUnit.SECONDS)) {
          return;
        }
      } catch (UncheckedIOException e) {
        this.output.add("Stopping the server failed: " + e.getMessage());
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }

    try (Stream<ProcessHandle> descendants = this.process.descendants()) {
      descendants.forEach(ProcessHandle::destroyForcibly);
    }
    this.process.destroyForcibly();
  }
}
