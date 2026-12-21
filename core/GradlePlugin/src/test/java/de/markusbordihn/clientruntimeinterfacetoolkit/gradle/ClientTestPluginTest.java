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
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.GradleRunner;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ClientTestPluginTest {

  private static final String TOOLKIT_VERSION = ToolkitMetadata.load().version();
  private static final String MINECRAFT_VERSION = "26.1.2";
  private static final String SECRET = "fixture-session-secret";

  @TempDir Path projectDirectory;
  @TempDir Path mavenLocalDirectory;

  private static void write(Path file, String text) throws IOException {
    Files.createDirectories(file.getParent());
    Files.writeString(file, text, StandardCharsets.UTF_8);
  }

  private static final String LOADER_PLUGIN_STANDINS =
      """
      class StandInRun {
        final String name
        final List<String> calls = []
        StandInRun(String name) { this.name = name }
        void client() { calls << 'client' }
        void setConfigName(String configName) { calls << "configName ${configName}" }
        void runDir(String directory) { calls << "runDir ${directory}" }
        void property(String key, Object value) { calls << "property ${key}=${value}" }
      }
      class StandInLoom {
        def runConfigs
      }
      class StandInMinecraft {
        def runs
      }
      def standInRuns = { loaderProject ->
        loaderProject.container(StandInRun) { runName -> new StandInRun(runName) }
      }
      project(':Fabric') {
        configurations { localRuntime }
        extensions.add('loom', new StandInLoom(runConfigs: standInRuns(it)))
      }
      project(':Forge') {
        def minecraft = new StandInMinecraft(runs: standInRuns(it))
        minecraft.runs.create('client')
        extensions.add('minecraft', minecraft)
      }
      gradle.projectsEvaluated {
        def modulesOf = { configuration ->
          configuration.dependencies.collect { dependency -> "${dependency.name}" }
        }
        project(':Fabric').loom.runConfigs.each { run -> println "Fabric run ${run.name} ${run.calls}" }
        project(':Forge').minecraft.runs.each { run -> println "Forge run ${run.name} ${run.calls}" }
        println "Fabric localRuntime ${modulesOf(project(':Fabric').configurations.localRuntime)}"
        println "Forge runtimeOnly ${modulesOf(project(':Forge').configurations.runtimeOnly)}"
      }
      """;

  private void writeSettings(String... subprojects) throws IOException {
    write(
        this.projectDirectory.resolve("settings.gradle"),
        "rootProject.name = 'fixture'\ninclude('" + String.join("', '", subprojects) + "')\n");
    // Gradle 9 refuses to configure an included project whose directory does not exist.
    for (String subproject : subprojects) {
      Files.createDirectories(this.projectDirectory.resolve(subproject));
    }
  }

  private void writeBuild(String clientRuntimeTest) throws IOException {
    this.writeBuild(clientRuntimeTest, "");
  }

  private void writeBuild(String clientRuntimeTest, String additionalScript) throws IOException {
    this.writeSettings("Common", "Fabric", "Forge");
    write(this.projectDirectory.resolve("gradle.properties"), "minecraft_version=26.1.2\n");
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
            def clientTest = project(':Fabric').tasks.findByName('clientTest')
            if (clientTest != null) {
              def timeout = clientTest.systemProperties['%s']
              println "clientTest timeout ${timeout}"
            }
            def structureRun = project(':Forge').tasks.findByName('saveTestStructures')
            if (structureRun != null) {
              println "saveTestStructures includes ${structureRun.filter.includePatterns.sort()}"
            }
          }
        }
        """
                .formatted(clientRuntimeTest, ClientTestPlugin.TEST_METHOD_TIMEOUT_PROPERTY)
            + additionalScript);
  }

  private void installToolkitJars() throws IOException {
    for (String artifact : new String[] {"fabric", "forge", "neoforge", "common"}) {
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

  private void writeStandInClientTest(String testSuiteXml, String lastStatement)
      throws IOException {
    this.writeBuild(
        "",
        """
        gradle.projectsEvaluated {
          project(':Fabric').tasks.named('clientTest') { test ->
            test.testClassesDirs = test.project.files('standInClasses')
            test.classpath = test.project.files()
            test.actions.clear()
            test.doLast {
              def results = test.reports.junitXml.outputLocation.get().asFile
              results.mkdirs()
              new File(results, 'TEST-ExampleClientTest.xml').text = '''%s'''
              %s
            }
          }
        }
        """
            .formatted(testSuiteXml, lastStatement));
    this.installToolkitJars();
    write(this.projectDirectory.resolve("Fabric/standInClasses/ExampleClientTest.class"), "");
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
  @DisplayName("Takes the existing loader projects when no loaders are named")
  void defaultsToExistingLoaderProjects() throws IOException {
    this.writeSettings("Common", "Fabric");
    write(this.projectDirectory.resolve("gradle.properties"), "minecraft_version=26.1.2\n");
    write(
        this.projectDirectory.resolve("build.gradle"),
        """
        plugins {
          id 'de.markusbordihn.clientruntimeinterfacetoolkit.client-test'
        }
        subprojects {
          apply plugin: 'java'
        }
        """);
    this.installToolkitJars();

    String output = this.runner("tasks", "--all").build().getOutput();

    Assertions.assertTrue(output.contains("Fabric:clientTest "), output);
    Assertions.assertFalse(output.contains("Forge:"), output);
    Assertions.assertFalse(output.contains("Common:clientTest "), output);
  }

  @Test
  @DisplayName("Limits every client test method to 60 seconds unless the mod sets its own limit")
  void limitsTestMethodDuration() throws IOException {
    this.writeBuild("");
    this.installToolkitJars();

    String defaultOutput = this.runner("printClientTestWiring").build().getOutput();
    this.writeBuild("  testTimeoutSeconds = 120");
    String configuredOutput = this.runner("printClientTestWiring").build().getOutput();

    Assertions.assertTrue(defaultOutput.contains("clientTest timeout 60 s"), defaultOutput);
    Assertions.assertTrue(configuredOutput.contains("clientTest timeout 120 s"), configuredOutput);
  }

  @Test
  @DisplayName("Wires the toolkit into Loom and ForgeGradle, and a clientTest run into Loom")
  void wiresLoaderProjects() throws IOException {
    this.writeBuild("", LOADER_PLUGIN_STANDINS);
    this.installToolkitJars();

    String output = this.runner("allClientTests", "--dry-run").build().getOutput();

    Assertions.assertTrue(
        output.contains(
            "Fabric run clientTest [client, configName Fabric Client Test, runDir run/clienttest,"
                + " property clientruntime.testScenario=]"),
        output);
    Assertions.assertTrue(output.contains("Forge run client []"), output);
    Assertions.assertFalse(output.contains("Forge run clientTest"), output);
    Assertions.assertTrue(output.contains("has no 'clientTest' run"), output);
    Assertions.assertTrue(
        output.contains(
            "Fabric localRuntime [client_runtime_interface_toolkit-fabric-26.1.2]"),
        output);
    Assertions.assertTrue(
        output.contains("Forge runtimeOnly [client_runtime_interface_toolkit-forge-26.1.2]"),
        output);
  }

  @Test
  @DisplayName("Wires a clientTest run and the toolkit into the ModDevGradle project")
  void wiresNeoForgeProject() throws IOException {
    this.writeSettings("Common", "NeoForge");
    write(this.projectDirectory.resolve("gradle.properties"), "minecraft_version=26.1.2\n");
    write(
        this.projectDirectory.resolve("build.gradle"),
        """
        plugins {
          id 'de.markusbordihn.clientruntimeinterfacetoolkit.client-test'
        }
        subprojects {
          apply plugin: 'java'
        }
        class StandInNeoForgeRun {
          final String name
          final DirectoryProperty gameDirectory
          final List<String> calls = []
          StandInNeoForgeRun(String name, DirectoryProperty gameDirectory) {
            this.name = name
            this.gameDirectory = gameDirectory
          }
          void client() { calls << 'client' }
          void systemProperty(String key, String value) { calls << "systemProperty ${key}=${value}" }
        }
        class StandInNeoForge {
          def runs
        }
        project(':NeoForge') {
          def loaderProject = it
          extensions.add('neoForge', new StandInNeoForge(runs: container(StandInNeoForgeRun) {
            runName -> new StandInNeoForgeRun(runName, loaderProject.objects.directoryProperty())
          }))
        }
        gradle.projectsEvaluated {
          def neoForge = project(':NeoForge')
          neoForge.neoForge.runs.each { run ->
            def gameDirectory = run.gameDirectory.get().asFile
            println "NeoForge run ${run.name} ${run.calls}" +
                " gameDirectory ${gameDirectory.parentFile.name}/${gameDirectory.name}"
          }
          def modules = neoForge.configurations.runtimeOnly.dependencies.collect { dependency ->
            dependency.name
          }
          println "NeoForge runtimeOnly ${modules}"
        }
        """);
    this.installToolkitJars();

    String output = this.runner("allClientTests", "--dry-run").build().getOutput();

    Assertions.assertTrue(
        output.contains(
            "NeoForge run clientTest [client, systemProperty clientruntime.testScenario=]"
                + " gameDirectory run/clienttest"),
        output);
    Assertions.assertTrue(
        output.contains(
            "NeoForge runtimeOnly [client_runtime_interface_toolkit-neoforge-26.1.2]"),
        output);
  }

  @Test
  @DisplayName("Keeps a clientTest run and a toolkit dependency the mod declares itself")
  void keepsOwnLoaderWiring() throws IOException {
    this.writeBuild(
        "",
        LOADER_PLUGIN_STANDINS
            + """
            project(':Fabric').loom.runConfigs.create('clientTest')
            project(':Forge').dependencies {
              implementation 'de.markusbordihn.clientruntimeinterfacetoolkit:client_runtime_interface_toolkit-forge-26.1.2:1.0.0'
            }
            """);
    this.installToolkitJars();

    String output = this.runner("allClientTests", "--dry-run").build().getOutput();

    Assertions.assertTrue(output.contains("Fabric run clientTest []"), output);
    Assertions.assertTrue(output.contains("Forge runtimeOnly []"), output);
  }

  @Test
  @DisplayName("Adds the toolkit to the loader projects only for a client test run")
  void addsToolkitOnlyForClientTestRun() throws IOException {
    this.writeBuild("", LOADER_PLUGIN_STANDINS);
    this.installToolkitJars();

    String output = this.runner("help").build().getOutput();

    Assertions.assertTrue(output.contains("Fabric run clientTest [client"), output);
    Assertions.assertTrue(output.contains("Fabric localRuntime []"), output);
    Assertions.assertTrue(output.contains("Forge runtimeOnly []"), output);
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
  @DisplayName("Empties the game directory but keeps the Fabric cache and loader configs")
  void preparesFreshGameDirectory() throws IOException {
    this.writeBuild("");
    this.installToolkitJars();
    write(this.gameDirectory().resolve("saves/World/level.dat"), "");
    write(this.gameDirectory().resolve("options.txt"), "guiScale:2\n");
    write(this.gameDirectory().resolve(".fabric/processedMods/mod.jar"), "");
    write(this.gameDirectory().resolve("config/fml.toml"), "versionCheck = false\n");
    write(this.gameDirectory().resolve("config/forge-client.toml"), "");
    write(this.gameDirectory().resolve("config/example-common.toml"), "");

    this.runner(":Fabric:prepareClientTest").build();

    Assertions.assertFalse(Files.exists(this.gameDirectory().resolve("saves")));
    Assertions.assertFalse(Files.exists(this.gameDirectory().resolve("options.txt")));
    Assertions.assertFalse(Files.exists(this.gameDirectory().resolve("config/example-common.toml")));
    Assertions.assertTrue(
        Files.isRegularFile(this.gameDirectory().resolve(".fabric/processedMods/mod.jar")));
    Assertions.assertTrue(Files.isRegularFile(this.gameDirectory().resolve("config/fml.toml")));
    Assertions.assertTrue(
        Files.isRegularFile(this.gameDirectory().resolve("config/forge-client.toml")));
  }

  @Test
  @DisplayName("Reuses a passed run only within its time window")
  void reusesPassedRunWithinWindow() throws IOException {
    Path results = this.projectDirectory.resolve("results");
    Path result = results.resolve("TEST-ExampleClientTest.xml");
    Duration window = Duration.ofMinutes(60);

    Assertions.assertFalse(ClientTestPlugin.passedWithin(results.toFile(), window));
    write(result, "<testsuite/>");
    Assertions.assertTrue(ClientTestPlugin.passedWithin(results.toFile(), window));
    Files.setLastModifiedTime(result, FileTime.from(Instant.now().minus(Duration.ofMinutes(61))));
    Assertions.assertFalse(ClientTestPlugin.passedWithin(results.toFile(), window));
    Assertions.assertFalse(ClientTestPlugin.passedWithin(results.toFile(), Duration.ZERO));
    Files.setLastModifiedTime(result, FileTime.from(Instant.now().plus(Duration.ofMinutes(5))));
    Assertions.assertFalse(ClientTestPlugin.passedWithin(results.toFile(), window));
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
    Path results = this.projectDirectory.resolve("Fabric/build/test-results/clientTest");
    write(results.resolve("TEST-ExampleClientTest.xml"), "<testsuite/>");

    BuildResult result = this.runner(":Fabric:clientTestLog").buildAndFail();

    Assertions.assertTrue(result.getOutput().contains("1 error line(s)"), result.getOutput());
    Assertions.assertFalse(Files.exists(results), "a failed log check must force a rerun");
    String summary =
        Files.readString(
            this.projectDirectory.resolve(".client_test/fabric-clientTest/summary.md"));
    Assertions.assertTrue(summary.contains("- Status: failed"), summary);
    Assertions.assertTrue(
        Files.isRegularFile(this.projectDirectory.resolve(".client_test/index.md")));
  }

  @Test
  @DisplayName("The results block names a failed test with its reason and location")
  void resultsBlockNamesAFailedTest() throws IOException {
    this.writeStandInClientTest(
        """
        <testsuite name="ExampleClientTest" tests="2" failures="1" errors="0" skipped="0">
          <testcase name="first" classname="ExampleClientTest" time="0.1"/>
          <testcase name="second" classname="ExampleClientTest" time="0.1">
            <failure message="expected: 1 but was: 2" type="AssertionError">
              AssertionError: expected: 1 but was: 2
              at org.junit.Assertions.fail(Assertions.java:1)
              at ExampleClientTest.second(ExampleClientTest.java:12)
            </failure>
          </testcase>
        </testsuite>""",
        "throw new GradleException('There were failing tests.')");
    write(this.gameDirectory().resolve("logs/latest.log"), "[12:00:00] [Render thread/INFO]: ok\n");

    String output = this.runner(":Fabric:clientTest").buildAndFail().getOutput();

    Assertions.assertTrue(output.contains("Test results"), output);
    Assertions.assertTrue(
        output.contains("Fabric clientTest  2 tests, 1 passed, 0 skipped, 1 failed"), output);
    Assertions.assertTrue(output.contains("FAILED ExampleClientTest.second"), output);
    Assertions.assertTrue(output.contains("expected: 1 but was: 2"), output);
    Assertions.assertTrue(
        output.contains("at ExampleClientTest.second(ExampleClientTest.java:12)"), output);
  }

  @Test
  @DisplayName("The results block does not report a run without test classes as passed")
  void resultsBlockReportsARunWithoutTestClasses() throws IOException {
    this.writeBuild("");
    this.installToolkitJars();
    write(this.gameDirectory().resolve("logs/latest.log"), "[12:00:00] [Render thread/INFO]: ok\n");

    String output = this.runner(":Fabric:clientTest").build().getOutput();

    Assertions.assertTrue(output.contains("Fabric clientTest  it has no test classes"), output);
    Assertions.assertFalse(output.contains("a passed run with unchanged inputs"), output);
  }

  @Test
  @DisplayName("Reports a reused passed run, and the rerun property runs it again")
  void rerunPropertyRunsAReusedRunAgain() throws IOException {
    this.writeStandInClientTest(
        """
        <testsuite name="ExampleClientTest" tests="1" failures="0" errors="0" skipped="0">
          <testcase name="first" classname="ExampleClientTest" time="0.1"/>
        </testsuite>""",
        "println 'The stand-in client test ran.'");

    String firstOutput = this.runner(":Fabric:clientTest").build().getOutput();
    String reusedOutput = this.runner(":Fabric:clientTest").build().getOutput();
    String rerunOutput =
        this.runner(":Fabric:clientTest", "-P" + ClientTestPlugin.RERUN_PROPERTY)
            .build()
            .getOutput();

    Assertions.assertTrue(firstOutput.contains("The stand-in client test ran."), firstOutput);
    Assertions.assertTrue(
        firstOutput.contains("Fabric clientTest  1 tests, 1 passed, 0 skipped"), firstOutput);
    Assertions.assertFalse(reusedOutput.contains("The stand-in client test ran."), reusedOutput);
    Assertions.assertTrue(reusedOutput.contains("REUSED"), reusedOutput);
    Assertions.assertTrue(
        reusedOutput.contains("Fabric clientTest  a passed run with unchanged inputs"),
        reusedOutput);
    Assertions.assertTrue(rerunOutput.contains("The stand-in client test ran."), rerunOutput);
  }

  @Test
  @DisplayName("The fail fast property stops at the first failure instead of continuing")
  void failFastPropertyStopsAtTheFirstFailure() throws IOException {
    this.writeBuild(
        "",
        """
        gradle.projectsEvaluated {
          def failFast = project(':Fabric').tasks.named('clientTest').get().failFast
          println "continue ${gradle.startParameter.continueOnFailure}, failFast ${failFast}"
        }
        """);
    this.installToolkitJars();

    String defaultOutput = this.runner("allClientTests", "--dry-run").build().getOutput();
    String failFastOutput =
        this.runner("allClientTests", "--dry-run", "-P" + ClientTestPlugin.FAIL_FAST_PROPERTY)
            .build()
            .getOutput();

    Assertions.assertTrue(defaultOutput.contains("continue true, failFast false"), defaultOutput);
    Assertions.assertTrue(
        failFastOutput.contains("continue false, failFast true"), failFastOutput);
  }

  @Test
  @DisplayName("The results block reports a game test run with the reason and errors of a failure")
  void resultsBlockReportsAGameTestRun() throws IOException {
    this.writeBuild(
        "  gameTestArtifacts(':Forge', 'runGameTestServer', 'run/gametestserver')",
        """
        project(':Forge').tasks.register('runGameTestServer') {
          doLast {
            if (project.hasProperty('failGameTests')) {
              throw new GradleException('2 required game tests failed')
            }
          }
        }
        """);
    this.installToolkitJars();
    write(
        this.projectDirectory.resolve("Forge/run/gametestserver/logs/latest.log"),
        "[12:00:00] [Server thread/INFO]: Running 3 game tests\n"
            + "[12:00:01] [Server thread/ERROR]: example:broken_block failed\n");

    String passedOutput = this.runner(":Forge:runGameTestServer").build().getOutput();
    String failedOutput =
        this.runner(":Forge:runGameTestServer", "-PfailGameTests").buildAndFail().getOutput();

    Assertions.assertTrue(
        passedOutput.contains("Forge runGameTestServer  all game tests passed"), passedOutput);
    Assertions.assertTrue(
        failedOutput.contains("Forge runGameTestServer  the game test run failed"), failedOutput);
    Assertions.assertTrue(failedOutput.contains("2 required game tests failed"), failedOutput);
    Assertions.assertTrue(failedOutput.contains("example:broken_block failed"), failedOutput);
    Assertions.assertTrue(failedOutput.contains("game-errors.log"), failedOutput);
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

  @Test
  @DisplayName("A missing or blank JAVA_HOME is reported as lacking")
  void missingOrBlankJavaHomeIsLacking() {
    Assertions.assertTrue(ClientTestPlugin.lacksJavaHome(Map.of()));
    Assertions.assertTrue(
        ClientTestPlugin.lacksJavaHome(Map.of(ClientTestPlugin.JAVA_HOME_VARIABLE, " ")));
  }

  @Test
  @DisplayName("A configured JAVA_HOME is never overwritten")
  void configuredJavaHomeIsKept() {
    Assertions.assertFalse(
        ClientTestPlugin.lacksJavaHome(
            Map.of(ClientTestPlugin.JAVA_HOME_VARIABLE, "D:/jdks/configured")));
  }

  @Test
  @DisplayName("Gives the client of every loader its own directory for the LWJGL natives")
  void givesEveryLoaderItsOwnNativesDirectory() throws IOException {
    this.writeBuild(
        "",
        """
        ['Fabric', 'Forge'].each { loader ->
          project(":${loader}").tasks.register('runClientTest', JavaExec)
          project(":${loader}").tasks.register('runClient', JavaExec)
        }
        gradle.projectsEvaluated {
          ['Fabric', 'Forge'].each { loader ->
            ['runClientTest', 'runClient'].each { run ->
              def path = project(":${loader}").tasks.getByName(run).systemProperties['org.lwjgl.system.SharedLibraryExtractPath']
              println "${loader} ${run} natives ${path == null ? 'shared' : projectDir.toPath().relativize(new File(path).toPath()).toString().replace('\\\\', '/')}"
            }
          }
        }
        """);
    this.installToolkitJars();

    String output = this.runner("help").build().getOutput();

    for (String loader : List.of("Fabric", "Forge")) {
      Assertions.assertTrue(
          output.contains(loader + " runClientTest natives " + loader + "/build/clientTest/natives"),
          output);
      Assertions.assertTrue(output.contains(loader + " runClient natives shared"), output);
    }
  }
}
