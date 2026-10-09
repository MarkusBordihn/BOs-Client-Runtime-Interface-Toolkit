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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.GradleRunner;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ClientTestPluginTest {

  private static final String TOOLKIT_VERSION = ToolkitMetadata.load().version();
  private static final String MINECRAFT_VERSION = "1.20.1";
  private static final String SECRET = "fixture-session-secret";

  @TempDir Path projectDirectory;
  @TempDir Path mavenLocalDirectory;

  private static void write(Path file, String text) throws IOException {
    Files.createDirectories(file.getParent());
    Files.writeString(file, text, StandardCharsets.UTF_8);
  }

  private void writeBuild(String clientRuntimeTest) throws IOException {
    write(
        this.projectDirectory.resolve("settings.gradle"),
        "rootProject.name = 'fixture'\ninclude('Common', 'Fabric', 'Forge')\n");
    // Gradle 9 refuses to configure an included project whose directory does not exist.
    for (String subproject : new String[] {"Common", "Fabric", "Forge"}) {
      Files.createDirectories(this.projectDirectory.resolve(subproject));
    }
    write(this.projectDirectory.resolve("gradle.properties"), "minecraft_version=1.20.1\n");
    write(
        this.projectDirectory.resolve("build.gradle"),
        """
        plugins {
          id 'de.markusbordihn.clientruntimeinterfacetoolkit.client-test'
        }
        subprojects {
          apply plugin: 'java'
        }
        clientRuntimeTest {
          loaders = ['Fabric', 'Forge']
        %s
        }
        tasks.register('printClientTestWiring') {
          doLast {
            def namesOf = { task, dependencies ->
              dependencies.getDependencies(task).collect { dependency -> dependency.path }.sort()
            }
            ['allClientTests', 'allClientSmokeTests', 'allClientObsTests'].each { name ->
              def task = tasks.findByName(name)
              if (task != null) {
                println "${name} -> ${namesOf(task, task.taskDependencies)}"
              }
            }
            def obsTest = project(':Fabric').tasks.findByName('clientObsTest')
            if (obsTest != null) {
              println "clientObsTest after ${namesOf(obsTest, obsTest.mustRunAfter)}"
              println "clientObsTest needs ${namesOf(obsTest, obsTest.taskDependencies)}"
              def obsPrepare = project(':Fabric').tasks.findByName('prepareClientObsTest')
              println "prepareClientObsTest after ${namesOf(obsPrepare, obsPrepare.mustRunAfter)}"
              def forgeObsTest = project(':Forge').tasks.findByName('clientObsTest')
              // Resolving a task path of another project while a task runs deadlocks Gradle 9.
              def forgeObsOrder = forgeObsTest.mustRunAfter.mutableValues.collect { value -> "${value}" }
              println "Forge clientObsTest after ${forgeObsOrder.sort()}"
            }
            def structureRun = project(':Forge').tasks.findByName('saveTestStructures')
            if (structureRun != null) {
              println "saveTestStructures includes ${structureRun.filter.includePatterns.sort()}"
            }
          }
        }
        """
            .formatted(clientRuntimeTest));
  }

  private void installToolkitJars() throws IOException {
    for (String artifact : new String[] {"fabric", "forge", "common"}) {
      String artifactId = "client_runtime_interface_toolkit-" + artifact + "-" + MINECRAFT_VERSION;
      String classifier = artifact.equals("common") ? "-testrunner" : "";
      Path versionDirectory =
          this.mavenLocalDirectory
              .resolve("de/markusbordihn/clientruntimeinterfacetoolkit")
              .resolve(artifactId)
              .resolve(TOOLKIT_VERSION);
      write(versionDirectory.resolve(artifactId + "-" + TOOLKIT_VERSION + classifier + ".jar"), "");
    }
  }

  private Path gameDirectory() {
    return this.projectDirectory.resolve("Fabric/run/clienttest");
  }

  private GradleRunner runner(String... tasks) {
    String[] arguments = new String[tasks.length + 2];
    arguments[0] = "-Dmaven.repo.local=" + this.mavenLocalDirectory.toAbsolutePath();
    arguments[1] = "--stacktrace";
    System.arraycopy(tasks, 0, arguments, 2, tasks.length);
    return GradleRunner.create()
        .withProjectDir(this.projectDirectory.toFile())
        .withPluginClasspath()
        .withArguments(arguments);
  }

  @Test
  @DisplayName("Skips the client tests when the toolkit jars are missing")
  void skipsWithoutToolkitJars() throws IOException {
    this.writeBuild("");

    BuildResult result = this.runner("tasks", "--all").build();

    Assertions.assertTrue(result.getOutput().contains("Skipping the client tests"));
    Assertions.assertFalse(result.getOutput().contains("allClientTests"));
  }

  @Test
  @DisplayName("Registers the default clientTest run for every loader")
  void registersDefaultRun() throws IOException {
    this.writeBuild("");
    this.installToolkitJars();

    BuildResult result = this.runner("tasks", "--all").build();

    Assertions.assertTrue(result.getOutput().contains("Fabric:clientTest "));
    Assertions.assertTrue(result.getOutput().contains("Forge:clientTestLog"));
    Assertions.assertTrue(result.getOutput().contains("allClientTests"));
  }

  @Test
  @DisplayName("Chains the runs per loader and keeps opted out runs from allClientTests")
  void wiresAggregatesAndOrder() throws IOException {
    this.writeBuild(
        """
          runs {
            clientSmokeTest
            clientObsTest {
              inAllClientTests = false
            }
          }
        """);
    this.installToolkitJars();

    String output = this.runner("printClientTestWiring").build().getOutput();

    Assertions.assertTrue(
        output.contains("allClientTests -> [:Fabric:clientSmokeTest, :Forge:clientSmokeTest]"),
        output);
    Assertions.assertTrue(
        output.contains("allClientObsTests -> [:Fabric:clientObsTest, :Forge:clientObsTest]"),
        output);
    Assertions.assertTrue(
        output.contains(
            "clientObsTest after [:Fabric:clientSmokeTest, :Fabric:clientSmokeTestLog]"),
        output);
    Assertions.assertTrue(
        output.contains(
            "prepareClientObsTest after [:Fabric:clientSmokeTest, :Fabric:clientSmokeTestLog]"),
        output);
    Assertions.assertTrue(
        output
            .lines()
            .anyMatch(
                line ->
                    line.startsWith("clientObsTest needs")
                        && line.contains(":Fabric:prepareClientObsTest")),
        output);
    Assertions.assertTrue(
        output.contains(
            "Forge clientObsTest after [clientSmokeTest, clientSmokeTestLog]"),
        output);
  }

  @Test
  @DisplayName("Runs the loaders of a run one after another when it asks for it")
  void ordersLoadersInSequence() throws IOException {
    this.writeBuild(
        """
          runs {
            clientObsTest {
              loadersInSequence = true
            }
          }
        """);
    this.installToolkitJars();

    String output = this.runner("printClientTestWiring").build().getOutput();

    Assertions.assertTrue(output.contains("clientObsTest after []"), output);
    Assertions.assertTrue(
        output.contains(
            "Forge clientObsTest after [:Fabric:clientObsTest, :Fabric:clientObsTestLog]"),
        output);
  }

  @Test
  @DisplayName("Empties the game directory before a run but keeps the Fabric remap cache")
  void preparesFreshGameDirectory() throws IOException {
    this.writeBuild("");
    this.installToolkitJars();
    write(this.gameDirectory().resolve("saves/World/level.dat"), "");
    write(this.gameDirectory().resolve("options.txt"), "guiScale:2\n");
    write(this.gameDirectory().resolve(".fabric/processedMods/mod.jar"), "");

    this.runner(":Fabric:prepareClientTest").build();

    Assertions.assertFalse(Files.exists(this.gameDirectory().resolve("saves")));
    Assertions.assertFalse(Files.exists(this.gameDirectory().resolve("options.txt")));
    Assertions.assertTrue(
        Files.isRegularFile(this.gameDirectory().resolve(".fabric/processedMods/mod.jar")));
  }

  @Test
  @DisplayName("Limits a run to its included tests")
  void limitsRunToIncludedTests() throws IOException {
    this.writeBuild(
        """
          runs {
            clientTest
            saveTestStructures {
              inAllClientTests = false
              includeTests '*.TestStructures'
            }
          }
        """);
    this.installToolkitJars();

    String output = this.runner("printClientTestWiring").build().getOutput();

    Assertions.assertTrue(
        output.contains("saveTestStructures includes [*.TestStructures]"), output);
    Assertions.assertTrue(
        output.contains("allClientTests -> [:Fabric:clientTest, :Forge:clientTest]"), output);
  }

  @Test
  @DisplayName("Fails the log check on a mod error line, not on the vanilla data fixer notice")
  void failsOnModErrorLine() throws IOException {
    this.writeBuild("  errorLogMarkers = ['Example Mod', 'example_mod']");
    this.installToolkitJars();
    write(
        this.gameDirectory().resolve("logs/latest.log"),
        "[12:00:00] [Render thread/INFO]: Example Mod loaded\n"
            + "[12:00:01] [Render thread/ERROR]: Example Mod failed to load a texture\n"
            + "[12:00:02] [Render thread/ERROR]: Another Mod failed\n"
            + "[12:00:03] [Render thread/ERROR] (Minecraft) No data fixer registered for"
            + " ResourceKey[minecraft:entity_type / example_mod:statue]\n");

    BuildResult result = this.runner(":Fabric:clientTestLog").buildAndFail();

    Assertions.assertTrue(result.getOutput().contains("1 error line(s)"), result.getOutput());
    String summary =
        Files.readString(
            this.projectDirectory.resolve(".client_test/fabric-clientTest/summary.md"));
    Assertions.assertTrue(summary.contains("- Status: failed"), summary);
    Assertions.assertTrue(
        Files.isRegularFile(this.projectDirectory.resolve(".client_test/index.md")));
  }

  @Test
  @DisplayName("Fails on a left-over session file and redacts its secret from the copied log")
  void failsOnLeftOverSessionFile() throws IOException {
    this.writeBuild("");
    this.installToolkitJars();
    write(
        this.gameDirectory().resolve("config/client_runtime_interface_toolkit/session.json"),
        "{\"secret\": \"" + SECRET + "\"}");
    write(
        this.gameDirectory().resolve("logs/latest.log"),
        "[12:00:00] [Render thread/INFO]: Leaked " + SECRET + "\n");

    BuildResult result = this.runner(":Fabric:clientTestLog").buildAndFail();

    Assertions.assertTrue(result.getOutput().contains("session.json behind"), result.getOutput());
    Assertions.assertTrue(result.getOutput().contains("A secret of this run appears"));
    String copiedLog =
        Files.readString(this.projectDirectory.resolve(".client_test/fabric-clientTest/game.log"));
    Assertions.assertFalse(copiedLog.contains(SECRET), copiedLog);
    Assertions.assertTrue(copiedLog.contains("<redacted>"), copiedLog);
  }
}
