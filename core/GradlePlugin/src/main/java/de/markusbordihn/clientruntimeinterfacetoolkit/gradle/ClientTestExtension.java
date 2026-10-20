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

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.inject.Inject;
import org.gradle.api.Action;
import org.gradle.api.NamedDomainObjectContainer;
import org.gradle.api.Project;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;

public abstract class ClientTestExtension {

  static final String FULL_CHECK_TASK_NAME = "fullCheck";
  private static final String MAVEN_LOCAL_PROPERTY = "maven.repo.local";
  private static final String TESTRUNNER_CLASSIFIER = "testrunner";
  private static final String COMMON_ARTIFACT = "common";
  private static final List<String> WIRED_LOADER_PROJECT_NAMES =
      List.of("Fabric", "Forge", "NeoForge");
  private static final int DEFAULT_TEST_TIMEOUT_SECONDS = 60;

  private final Project project;
  private final ToolkitMetadata toolkitMetadata;
  private final NamedDomainObjectContainer<ClientTestRun> runs;
  private final List<String> runNamesInDeclarationOrder = new ArrayList<>();
  private final List<GameTestRun> gameTestRuns = new ArrayList<>();

  @Inject
  public ClientTestExtension(Project project, ToolkitMetadata toolkitMetadata) {
    this.project = project;
    this.toolkitMetadata = toolkitMetadata;
    this.runs = project.getObjects().domainObjectContainer(ClientTestRun.class);
    this.runs.whenObjectAdded(run -> this.runNamesInDeclarationOrder.add(run.getName()));
    this.getLoaders()
        .convention(
            project.provider(
                () ->
                    WIRED_LOADER_PROJECT_NAMES.stream()
                        .filter(loader -> project.findProject(":" + loader) != null)
                        .toList()));
    this.getErrorLogMarkers()
        .convention(
            project.provider(
                () ->
                    Stream.of(this.projectProperty("mod_name"), this.projectProperty("mod_id"))
                        .filter(marker -> marker != null && !marker.isBlank())
                        .toList()));
    this.getGameDirectory().convention("run/clienttest");
    this.getReusePassedRunMinutes().convention(60);
    this.getTestTimeoutSeconds().convention(DEFAULT_TEST_TIMEOUT_SECONDS);
  }

  static String lastSegmentOf(String taskName) {
    return taskName.substring(taskName.lastIndexOf(':') + 1);
  }

  private String projectProperty(String name) {
    Object value = this.project.findProperty(name);
    return value == null ? null : value.toString();
  }

  public abstract ListProperty<String> getLoaders();

  public abstract ListProperty<String> getErrorLogMarkers();

  public abstract Property<String> getGameDirectory();

  public abstract Property<Integer> getReusePassedRunMinutes();

  public abstract Property<Integer> getTestTimeoutSeconds();

  public NamedDomainObjectContainer<ClientTestRun> getRuns() {
    return this.runs;
  }

  public void runs(Action<? super NamedDomainObjectContainer<ClientTestRun>> action) {
    action.execute(this.runs);
  }

  public void gameTestArtifacts(String projectPath, String taskName, String runDirectory) {
    this.gameTestRuns.add(new GameTestRun(projectPath, taskName, runDirectory));
  }

  public String toolkitCoordinate(String loader) {
    return String.join(
        ":",
        this.toolkitMetadata.group(),
        this.artifactName(loader.toLowerCase(Locale.ROOT)),
        this.toolkitMetadata.version());
  }

  String testRunnerCoordinate() {
    return this.toolkitCoordinate(COMMON_ARTIFACT) + ":" + TESTRUNNER_CLASSIFIER;
  }

  public boolean isClientTestRun() {
    return this.requestedTaskNames()
        .anyMatch(
            taskName ->
                taskName.equals(ClientTestPlugin.RUN_TASK_NAME)
                    || this.entryPoints().contains(taskName));
  }

  boolean isEntryPointRequested() {
    return this.requestedTaskNames().anyMatch(this.entryPoints()::contains);
  }

  private Stream<String> requestedTaskNames() {
    return this.project.getGradle().getStartParameter().getTaskNames().stream()
        .map(ClientTestExtension::lastSegmentOf);
  }

  String minecraftVersion() {
    return this.projectProperty("minecraft_version");
  }

  public boolean isAvailable() {
    return this.getLoaders().get().stream()
            .allMatch(loader -> this.jarOf(loader.toLowerCase(Locale.ROOT), null).isFile())
        && this.jarOf(COMMON_ARTIFACT, TESTRUNNER_CLASSIFIER).isFile();
  }

  Set<String> entryPoints() {
    Stream<String> aggregates =
        this.runNamesInDeclarationOrder.stream().map(ClientTestPlugin::aggregateTaskNameOf);
    return Stream.concat(
            Stream.concat(this.runNamesInDeclarationOrder.stream(), aggregates),
            Stream.of(ClientTestPlugin.ALL_CLIENT_TESTS_TASK_NAME, FULL_CHECK_TASK_NAME))
        .collect(Collectors.toSet());
  }

  List<ClientTestRun> runsInDeclarationOrder() {
    return this.runNamesInDeclarationOrder.stream().map(this.runs::getByName).toList();
  }

  List<GameTestRun> gameTestRuns() {
    return List.copyOf(this.gameTestRuns);
  }

  ToolkitMetadata toolkitMetadata() {
    return this.toolkitMetadata;
  }

  File mavenLocalDirectory() {
    String configuredDirectory = System.getProperty(MAVEN_LOCAL_PROPERTY, "").trim();
    return configuredDirectory.isEmpty()
        ? new File(System.getProperty("user.home"), ".m2/repository")
        : new File(configuredDirectory);
  }

  private String artifactName(String loader) {
    return this.toolkitMetadata.modId() + "-" + loader + "-" + this.minecraftVersion();
  }

  private File jarOf(String loader, String classifier) {
    String artifact = this.artifactName(loader);
    String version = this.toolkitMetadata.version();
    String jarName =
        artifact + "-" + version + (classifier == null ? "" : "-" + classifier) + ".jar";
    File groupDirectory =
        new File(this.mavenLocalDirectory(), this.toolkitMetadata.group().replace('.', '/'));
    return new File(new File(new File(groupDirectory, artifact), version), jarName);
  }

  record GameTestRun(String projectPath, String taskName, String runDirectory) {}
}
