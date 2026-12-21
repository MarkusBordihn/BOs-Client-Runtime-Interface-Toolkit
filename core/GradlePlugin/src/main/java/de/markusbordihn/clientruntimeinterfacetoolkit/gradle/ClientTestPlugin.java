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

import de.markusbordihn.clientruntimeinterfacetoolkit.gradle.ClientTestExtension.GameTestRun;
import de.markusbordihn.clientruntimeinterfacetoolkit.gradle.RunArtifacts.RunArtifactSources;
import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.artifacts.ConfigurationContainer;
import org.gradle.api.artifacts.ExternalModuleDependency;
import org.gradle.api.attributes.Bundling;
import org.gradle.api.attributes.Category;
import org.gradle.api.attributes.LibraryElements;
import org.gradle.api.attributes.Usage;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.plugins.JavaPlugin;
import org.gradle.api.tasks.ClasspathNormalizer;
import org.gradle.api.tasks.JavaExec;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.bundling.Jar;
import org.gradle.api.tasks.testing.Test;
import org.gradle.api.tasks.testing.logging.TestExceptionFormat;
import org.gradle.api.tasks.testing.logging.TestLogEvent;

public class ClientTestPlugin implements Plugin<Project> {

  public static final String EXTENSION_NAME = "clientRuntimeTest";
  static final String JAVA_HOME_VARIABLE = "JAVA_HOME";
  static final String ALL_CLIENT_TESTS_TASK_NAME = "allClientTests";
  static final String DEFAULT_RUN_NAME = "clientTest";
  static final String CLIENT_TEST_SOURCE_SET_NAME = "clientTest";
  static final String CLIENT_TEST_RUNTIME_ELEMENTS_NAME = "clientTestRuntimeElements";
  static final String CLIENT_TEST_JAR_TASK_NAME = "clientTestJar";
  static final String COMMON_CLIENT_TEST_CLASSPATH_NAME = "commonClientTestRuntimeClasspath";
  static final String COMMON_PROJECT_PATH = ":Common";
  static final String RUN_TASK_NAME = "runClientTest";
  static final String NATIVES_PATH_PROPERTY = "org.lwjgl.system.SharedLibraryExtractPath";
  static final String NATIVES_DIRECTORY = "clientTest/natives";
  static final String VERIFICATION_GROUP = "verification";
  static final String JUNIT_VERSION = "5.10.2";
  static final String GSON_VERSION = "2.10";
  static final String FABRIC_CACHE_DIRECTORY_NAME = ".fabric";
  static final String CONFIG_DIRECTORY_NAME = "config";
  static final String FML_CONFIGURATION_FILE_NAME = "fml.toml";
  static final String TEST_METHOD_TIMEOUT_PROPERTY =
      "junit.jupiter.execution.timeout.testable.method.default";
  static final String FAIL_FAST_PROPERTY = "clientruntime.failFast";
  static final String RERUN_PROPERTY = "clientruntime.rerun";
  static final String REPORT_TASK_NAME = "clientTestReport";

  static String aggregateTaskNameOf(String runName) {
    return "all" + capitalized(runName) + "s";
  }

  static String logTaskNameOf(String runName) {
    return runName + "Log";
  }

  static String prepareTaskNameOf(String runName) {
    return "prepare" + capitalized(runName);
  }

  // Fabric Loader caches the remapped mod jars in .fabric; keeping it saves a remap per run.
  private static void clearGameDirectory(File gameDirectory) {
    for (File entry :
        RunArtifacts.listSorted(
            gameDirectory,
            file ->
                !file.getName().equals(FABRIC_CACHE_DIRECTORY_NAME)
                    && !file.getName().equals(CONFIG_DIRECTORY_NAME))) {
      deleteGameDirectoryEntry(gameDirectory, entry);
    }

    for (File entry :
        RunArtifacts.listSorted(
            new File(gameDirectory, CONFIG_DIRECTORY_NAME),
            file -> !isLoaderConfiguration(file))) {
      deleteGameDirectoryEntry(gameDirectory, entry);
    }
  }

  // Forge 52 and FML warn about every key of a loader config created on a first start.
  private static boolean isLoaderConfiguration(File file) {
    String name = file.getName();
    return name.equals(FML_CONFIGURATION_FILE_NAME)
        || name.startsWith("forge-")
        || name.startsWith("neoforge-");
  }

  private static void deleteGameDirectoryEntry(File gameDirectory, File entry) {
    try {
      RunArtifacts.deleteDirectory(entry);
    } catch (IOException e) {
      throw new GradleException(
          "Could not empty " + gameDirectory + ", is a client of an earlier run still open?", e);
    }
  }

  private static String capitalized(String name) {
    return name.isEmpty() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
  }

  private static String decapitalized(String name) {
    return name.isEmpty() ? name : Character.toLowerCase(name.charAt(0)) + name.substring(1);
  }

  private static String artifactRunNameOf(String loader, String taskName) {
    return loader.toLowerCase(Locale.ROOT) + "-" + taskName;
  }

  // Loom runs the client on the Gradle JVM, and the Mixin of fabric-loader 0.16 fails on Java 25.
  private static String gradleJavaHomeOption() {
    return "-Dorg.gradle.java.home=" + System.getProperty("java.home");
  }

  // gradlew.bat and gradlew need a Java to start the wrapper before org.gradle.java.home applies.
  static boolean lacksJavaHome(Map<String, ?> environment) {
    Object javaHome = environment.get(JAVA_HOME_VARIABLE);
    return javaHome == null || javaHome.toString().isBlank();
  }

  // Clients starting together would otherwise extract the LWJGL natives over each other in the
  // shared temp directory, Windows then refuses the half written library with error 193.
  private static void useOwnNativesDirectory(Project loaderProject) {
    String nativesDirectory =
        loaderProject
            .getLayout()
            .getBuildDirectory()
            .dir(NATIVES_DIRECTORY)
            .get()
            .getAsFile()
            .getAbsolutePath();
    loaderProject
        .getTasks()
        .withType(JavaExec.class)
        .matching(task -> task.getName().equals(RUN_TASK_NAME))
        .configureEach(task -> task.systemProperty(NATIVES_PATH_PROPERTY, nativesDirectory));
  }

  private static SourceSet clientTestSourceSetOf(Project commonProject) {
    return commonProject
        .getExtensions()
        .getByType(SourceSetContainer.class)
        .getByName(CLIENT_TEST_SOURCE_SET_NAME);
  }

  private static SourceSet mainSourceSetOf(Project loaderProject) {
    return loaderProject
        .getExtensions()
        .getByType(SourceSetContainer.class)
        .getByName(SourceSet.MAIN_SOURCE_SET_NAME);
  }

  static boolean passedWithin(File resultsDirectory, Duration reuseWindow) {
    Instant now = Instant.now();
    Instant oldestReusable = now.minus(reuseWindow);
    return RunArtifacts.listSorted(resultsDirectory, File::isFile).stream()
        .map(result -> Instant.ofEpochMilli(result.lastModified()))
        .anyMatch(written -> written.isAfter(oldestReusable) && !written.isAfter(now));
  }

  @Override
  public void apply(Project project) {
    if (project != project.getRootProject()) {
      throw new GradleException(
          "The client test plugin belongs into the root project, not into " + project + ".");
    }

    ClientTestExtension extension =
        project
            .getExtensions()
            .create(EXTENSION_NAME, ClientTestExtension.class, project, ToolkitMetadata.load());
    project.afterEvaluate(evaluatedProject -> this.configure(evaluatedProject, extension));
  }

  private void configure(Project project, ClientTestExtension extension) {
    RunArtifacts runArtifacts =
        new RunArtifacts(project.file(RunArtifacts.DIRECTORY_NAME), project.getLogger());
    TaskProvider<ClientTestReport> report =
        project
            .getTasks()
            .register(
                REPORT_TASK_NAME,
                ClientTestReport.class,
                task -> {
                  task.setGroup(VERIFICATION_GROUP);
                  task.setDescription(
                      "Prints the result of every requested test run and the reason of each"
                          + " failure.");
                  task.setArtifactsRoot(runArtifacts.root());
                });
    for (GameTestRun gameTestRun : extension.gameTestRuns()) {
      this.registerGameTestArtifacts(project, runArtifacts, report, gameTestRun);
    }

    List<String> loaders = extension.getLoaders().get();
    if (loaders.isEmpty()) {
      throw new GradleException(EXTENSION_NAME + ".loaders names no loader project.");
    }
    if (extension.getRuns().isEmpty()) {
      extension.getRuns().create(DEFAULT_RUN_NAME);
    }

    if (!extension.isAvailable()) {
      project
          .getLogger()
          .lifecycle(
              "Skipping the client tests: the {} {} jars for Minecraft {} are not in {}.",
              extension.toolkitMetadata().modId(),
              extension.toolkitMetadata().version(),
              extension.minecraftVersion(),
              extension.mavenLocalDirectory());
      return;
    }

    if (extension.isEntryPointRequested() && !project.hasProperty(FAIL_FAST_PROPERTY)) {
      project.getGradle().getStartParameter().setContinueOnFailure(true);
    }

    for (Project subproject : project.getSubprojects()) {
      subproject
          .getRepositories()
          .mavenLocal(
              repository ->
                  repository.content(
                      content -> content.includeGroup(extension.toolkitMetadata().group())));
    }
    for (String loader : loaders) {
      LoaderRunWiring.wireBeforeLoaderPluginsCreateRunTasks(
          project.project(":" + loader), extension);
    }

    Project commonProject = project.project(COMMON_PROJECT_PATH);
    commonProject
        .getPlugins()
        .withType(
            JavaPlugin.class, javaPlugin -> this.addClientTestSourceSet(commonProject, extension));

    for (String loader : loaders) {
      this.addCommonClientTestClasspath(project.project(":" + loader));
      useOwnNativesDirectory(project.project(":" + loader));
    }

    String loaderNames = String.join(" and ", loaders);
    List<TaskProvider<Test>> allClientTests = new ArrayList<>();
    String previousRunName = null;
    for (ClientTestRun run : extension.runsInDeclarationOrder()) {
      List<TaskProvider<Test>> testTasks = new ArrayList<>();
      String previousLoaderPath = null;
      for (String loader : loaders) {
        Project loaderProject = project.project(":" + loader);
        testTasks.add(
            this.registerRun(
                loaderProject,
                commonProject,
                extension,
                run,
                runArtifacts,
                report,
                previousRunName,
                previousLoaderPath));
        if (run.getLoadersInSequence().get()) {
          previousLoaderPath = loaderProject.getPath();
        }
      }
      if (run.getInAllClientTests().get()) {
        allClientTests.addAll(testTasks);
      }

      String aggregateName = aggregateTaskNameOf(run.getName());
      if (!aggregateName.equals(ALL_CLIENT_TESTS_TASK_NAME)) {
        project
            .getTasks()
            .register(
                aggregateName,
                task -> {
                  task.setGroup(VERIFICATION_GROUP);
                  task.setDescription("Runs " + run.getName() + " against " + loaderNames + ".");
                  task.dependsOn(testTasks);
                });
      }
      previousRunName = run.getName();
    }

    project
        .getTasks()
        .register(
            ALL_CLIENT_TESTS_TASK_NAME,
            task -> {
              task.setGroup(VERIFICATION_GROUP);
              task.setDescription("Runs every client test run against " + loaderNames + ".");
              task.dependsOn(allClientTests);
            });
    project
        .getTasks()
        .matching(task -> task.getName().equals(ClientTestExtension.FULL_CHECK_TASK_NAME))
        .configureEach(task -> task.dependsOn(ALL_CLIENT_TESTS_TASK_NAME));
  }

  private void addClientTestSourceSet(Project commonProject, ClientTestExtension extension) {
    SourceSet clientTest =
        commonProject
            .getExtensions()
            .getByType(SourceSetContainer.class)
            .maybeCreate(CLIENT_TEST_SOURCE_SET_NAME);
    String implementation = clientTest.getImplementationConfigurationName();
    String runtimeOnly = clientTest.getRuntimeOnlyConfigurationName();
    ExternalModuleDependency testRunner =
        (ExternalModuleDependency)
            commonProject.getDependencies().create(extension.testRunnerCoordinate());
    testRunner.setChanging(true);
    commonProject.getDependencies().add(implementation, testRunner);
    commonProject
        .getDependencies()
        .add(implementation, "org.junit.jupiter:junit-jupiter:" + JUNIT_VERSION);
    commonProject.getDependencies().add(runtimeOnly, "org.junit.platform:junit-platform-launcher");
    commonProject.getDependencies().add(runtimeOnly, "com.google.code.gson:gson:" + GSON_VERSION);

    ConfigurationContainer configurations = commonProject.getConfigurations();
    configurations.create(
        CLIENT_TEST_RUNTIME_ELEMENTS_NAME,
        runtimeElements -> {
          runtimeElements.setCanBeResolved(false);
          runtimeElements.extendsFrom(
              configurations.getByName(implementation), configurations.getByName(runtimeOnly));
        });
    TaskProvider<Jar> clientTestJar =
        commonProject
            .getTasks()
            .register(
                CLIENT_TEST_JAR_TASK_NAME,
                Jar.class,
                jar -> {
                  jar.getArchiveClassifier().set("clienttest");
                  jar.from(clientTest.getOutput());
                });
    commonProject
        .getArtifacts()
        .add(
            CLIENT_TEST_RUNTIME_ELEMENTS_NAME,
            commonProject.getTasks().named(JavaPlugin.JAR_TASK_NAME));
    commonProject.getArtifacts().add(CLIENT_TEST_RUNTIME_ELEMENTS_NAME, clientTestJar);
  }

  // Gradle 9 fails a loader task that resolves a configuration of ':Common' without its lock.
  private void addCommonClientTestClasspath(Project loaderProject) {
    ObjectFactory objects = loaderProject.getObjects();
    loaderProject
        .getConfigurations()
        .create(
            COMMON_CLIENT_TEST_CLASSPATH_NAME,
            classpath -> {
              classpath.setCanBeConsumed(false);
              classpath
                  .getAttributes()
                  .attribute(
                      Usage.USAGE_ATTRIBUTE, objects.named(Usage.class, Usage.JAVA_RUNTIME))
                  .attribute(
                      Category.CATEGORY_ATTRIBUTE,
                      objects.named(Category.class, Category.LIBRARY))
                  .attribute(
                      LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE,
                      objects.named(LibraryElements.class, LibraryElements.JAR))
                  .attribute(
                      Bundling.BUNDLING_ATTRIBUTE,
                      objects.named(Bundling.class, Bundling.EXTERNAL));
            });
    loaderProject
        .getDependencies()
        .add(
            COMMON_CLIENT_TEST_CLASSPATH_NAME,
            loaderProject
                .getDependencies()
                .project(
                    Map.of(
                        "path",
                        COMMON_PROJECT_PATH,
                        "configuration",
                        CLIENT_TEST_RUNTIME_ELEMENTS_NAME)));
  }

  private TaskProvider<Test> registerRun(
      Project loaderProject,
      Project commonProject,
      ClientTestExtension extension,
      ClientTestRun run,
      RunArtifacts runArtifacts,
      TaskProvider<ClientTestReport> report,
      String previousRunName,
      String previousLoaderPath) {
    String loader = loaderProject.getName();
    String artifactRunName = artifactRunNameOf(loader, run.getName());
    File gameDirectory = loaderProject.file(extension.getGameDirectory().get());
    File toolkitDirectory = new File(gameDirectory, extension.toolkitMetadata().toolkitDirectory());
    SessionSecretCapture secretCapture = new SessionSecretCapture(toolkitDirectory);

    TaskProvider<Task> prepareTask =
        loaderProject
            .getTasks()
            .register(
                prepareTaskNameOf(run.getName()),
                task -> {
                  task.setGroup(VERIFICATION_GROUP);
                  task.setDescription(
                      "Empties the game directory of " + run.getName() + " for a fresh client.");
                  task.doLast(
                      "clearGameDirectory", preparingTask -> clearGameDirectory(gameDirectory));
                  if (previousRunName != null) {
                    task.mustRunAfter(previousRunName, logTaskNameOf(previousRunName));
                  }
                });

    TaskProvider<Test> testTask =
        loaderProject
            .getTasks()
            .register(
                run.getName(),
                Test.class,
                task -> {
                  task.setGroup(VERIFICATION_GROUP);
                  task.setDescription(
                      run.getDescription()
                          .getOrElse(
                              "Runs the client tests against a "
                                  + loader
                                  + " development client the test runner starts and stops."));
                  task.setTestClassesDirs(
                      loaderProject.files(
                          (Callable<Object>)
                              () ->
                                  clientTestSourceSetOf(commonProject)
                                      .getOutput()
                                      .getClassesDirs()));
                  task.setClasspath(
                      loaderProject
                          .getConfigurations()
                          .getByName(COMMON_CLIENT_TEST_CLASSPATH_NAME));
                  task.useJUnitPlatform();
                  run.getIncludedTests().get().forEach(task.getFilter()::includeTestsMatching);
                  task.setMaxParallelForks(1);
                  task.getInputs()
                      .files(
                          loaderProject.files(
                              (Callable<Object>)
                                  () -> mainSourceSetOf(loaderProject).getRuntimeClasspath()))
                      .withPropertyName("modRuntimeClasspathOfNestedBuild")
                      .withNormalizer(ClasspathNormalizer.class);
                  task.getOutputs()
                      .upToDateWhen(
                          upToDateTask ->
                              !loaderProject.hasProperty(RERUN_PROPERTY)
                                  && passedWithin(
                                      task.getReports()
                                          .getJunitXml()
                                          .getOutputLocation()
                                          .get()
                                          .getAsFile(),
                                      Duration.ofMinutes(
                                          run.getReusePassedRunMinutes()
                                              .orElse(extension.getReusePassedRunMinutes())
                                              .get())));
                  task.getTestLogging()
                      .events(TestLogEvent.PASSED, TestLogEvent.SKIPPED, TestLogEvent.FAILED);
                  task.getTestLogging().setExceptionFormat(TestExceptionFormat.FULL);
                  task.getTestLogging().getQuiet().events(TestLogEvent.FAILED);
                  task.getTestLogging().getQuiet().setExceptionFormat(TestExceptionFormat.FULL);
                  task.setFailFast(loaderProject.hasProperty(FAIL_FAST_PROPERTY));

                  task.systemProperty(
                      "java.util.logging.SimpleFormatter.format", "%4$s %5$s%6$s%n");
                  task.systemProperty(
                      "clientruntime.runTask", loaderProject.getPath() + ":" + RUN_TASK_NAME);
                  task.systemProperty(
                      "clientruntime.projectDirectory",
                      loaderProject.getRootDir().getAbsolutePath());
                  task.systemProperty(
                      "clientruntime.gameDirectory", gameDirectory.getAbsolutePath());
                  task.systemProperty("clientruntime.loader", loader.toLowerCase(Locale.ROOT));
                  task.systemProperty("clientruntime.suiteName", loader);
                  task.systemProperty(
                      "clientruntime.screenshotDirectory",
                      new File(runArtifacts.directoryOf(artifactRunName), "screenshots")
                          .getAbsolutePath());
                  task.systemProperty(
                      LoaderRunWiring.SCENARIO_PROPERTY, run.getScenario().get());
                  task.systemProperty(
                      TEST_METHOD_TIMEOUT_PROPERTY,
                      extension.getTestTimeoutSeconds().get() + " s");
                  task.systemProperties(run.getSystemProperties().get());
                  task.environment("GRADLE_OPTS", gradleJavaHomeOption());
                  if (lacksJavaHome(task.getEnvironment())) {
                    task.environment(JAVA_HOME_VARIABLE, System.getProperty("java.home"));
                  }
                  task.environment(
                      "ORG_GRADLE_PROJECT_" + LoaderRunWiring.SCENARIO_PROPERTY,
                      run.getScenario().get());

                  task.addTestListener(secretCapture);
                  task.dependsOn(prepareTask);
                  task.doFirst(
                      "beginClientTestRun",
                      startedTask -> {
                        secretCapture.clear();
                        runArtifacts.begin(
                            artifactRunName,
                            Map.of(
                                "loader", loader,
                                "task", run.getName(),
                                "scenario", run.getScenario().get(),
                                "minecraftVersion", extension.minecraftVersion(),
                                "toolkitVersion", extension.toolkitMetadata().version()));
                      });
                  if (previousRunName != null) {
                    task.mustRunAfter(previousRunName, logTaskNameOf(previousRunName));
                  }
                  if (previousLoaderPath != null) {
                    task.mustRunAfter(
                        previousLoaderPath + ":" + run.getName(),
                        previousLoaderPath + ":" + logTaskNameOf(run.getName()));
                  }
                  task.finalizedBy(logTaskNameOf(run.getName()), report);
                });

    TaskProvider<ClientTestLog> logTask =
        loaderProject
            .getTasks()
            .register(
                logTaskNameOf(run.getName()),
                ClientTestLog.class,
                task -> {
                  Test test = testTask.get();
                  task.setGroup(VERIFICATION_GROUP);
                  task.setDescription(
                      "Collects the logs of " + run.getName() + " and checks them for errors.");
                  task.getArtifactRunName().set(artifactRunName);
                  task.getArtifactsRoot().set(runArtifacts.root());
                  task.getGameDirectory().set(gameDirectory);
                  task.getToolkitDirectory().set(toolkitDirectory);
                  task.getErrorLogMarkers().set(extension.getErrorLogMarkers());
                  task.getResultsDirectory()
                      .set(test.getReports().getJunitXml().getOutputLocation());
                  task.getReport()
                      .set(test.getReports().getHtml().getOutputLocation().file("index.html"));
                  task.getSecrets().set(loaderProject.provider(secretCapture::secrets));
                  task.getTestTaskFailed()
                      .set(loaderProject.provider(() -> test.getState().getFailure() != null));
                  task.onlyIf(
                      "the client test ran instead of reusing a passed run",
                      checkedTask -> !test.getState().getUpToDate());
                });
    report.configure(
        task -> {
          task.mustRunAfter(logTask);
          task.addRun(
              loader + " " + run.getName(),
              testTask,
              List.of(logTask),
              runArtifacts.directoryOf(artifactRunName));
        });
    return testTask;
  }

  private void registerGameTestArtifacts(
      Project rootProject,
      RunArtifacts runArtifacts,
      TaskProvider<ClientTestReport> report,
      GameTestRun gameTestRun) {
    Project loaderProject = rootProject.project(gameTestRun.projectPath());
    String taskName = gameTestRun.taskName();
    String taskSuffix = taskName.startsWith("run") ? taskName.substring("run".length()) : taskName;
    String artifactRunName = artifactRunNameOf(loaderProject.getName(), decapitalized(taskSuffix));
    File gameLog = new File(loaderProject.file(gameTestRun.runDirectory()), "logs/latest.log");

    TaskProvider<Task> collector =
        rootProject
            .getTasks()
            .register(
                "collect"
                    + capitalized(loaderProject.getName())
                    + capitalized(taskSuffix)
                    + "Artifacts",
                task -> {
                  task.setGroup(VERIFICATION_GROUP);
                  task.setDescription(
                      "Collects the artifacts of "
                          + loaderProject.getPath()
                          + ":"
                          + taskName
                          + ".");
                  task.getOutputs().upToDateWhen(upToDateTask -> false);
                });

    loaderProject
        .getTasks()
        .matching(task -> task.getName().equals(taskName))
        .configureEach(
            gameTestTask -> {
              gameTestTask.finalizedBy(collector, report);
              report.configure(
                  task -> {
                    task.mustRunAfter(collector);
                    task.addRun(
                        loaderProject.getName() + " " + taskName,
                        loaderProject.provider(() -> gameTestTask),
                        List.of(),
                        runArtifacts.directoryOf(artifactRunName));
                  });
              gameTestTask.doFirst(
                  "beginRunArtifacts",
                  startedTask ->
                      runArtifacts.begin(
                          artifactRunName,
                          Map.of("loader", loaderProject.getName(), "task", taskName)));
              collector.configure(
                  task ->
                      task.doLast(
                          "finishRunArtifacts",
                          finishingTask ->
                              runArtifacts.finish(
                                  artifactRunName,
                                  new RunArtifactSources(
                                      Map.of(RunArtifacts.GAME_LOG_FILE_NAME, gameLog),
                                      gameTestTask.getState().getFailure() == null
                                          ? "passed"
                                          : "failed"))));
            });
  }
}
