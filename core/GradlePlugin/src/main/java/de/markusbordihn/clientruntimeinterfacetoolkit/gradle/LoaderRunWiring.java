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

import org.codehaus.groovy.runtime.InvokerHelper;
import org.gradle.api.NamedDomainObjectContainer;
import org.gradle.api.Project;
import org.gradle.api.artifacts.ExternalModuleDependency;
import org.gradle.api.file.DirectoryProperty;

// Loom, ForgeGradle and ModDevGradle are not on the plugin classpath, so their extensions are called
// dynamically.
final class LoaderRunWiring {

  static final String LOADER_RUN_NAME = "clientTest";
  static final String SCENARIO_PROPERTY = "clientruntime.testScenario";
  private static final String FABRIC_EXTENSION_NAME = "loom";
  private static final String FABRIC_RUNTIME_CONFIGURATION_NAME = "modLocalRuntime";
  private static final String FORGE_EXTENSION_NAME = "minecraft";
  private static final String FORGE_RUNTIME_CONFIGURATION_NAME = "runtimeOnly";
  private static final String NEOFORGE_EXTENSION_NAME = "neoForge";
  private static final String NEOFORGE_RUNTIME_CONFIGURATION_NAME = "runtimeOnly";

  private LoaderRunWiring() {}

  static void wireBeforeLoaderPluginsCreateRunTasks(
      Project loaderProject, ClientTestExtension extension) {
    loaderProject.afterEvaluate(
        evaluatedProject -> {
          if (evaluatedProject.getExtensions().findByName(FABRIC_EXTENSION_NAME) != null) {
            wireFabric(evaluatedProject, extension);
          } else if (evaluatedProject.getExtensions().findByName(NEOFORGE_EXTENSION_NAME) != null) {
            wireNeoForge(evaluatedProject, extension);
          } else if (evaluatedProject.getExtensions().findByName(FORGE_EXTENSION_NAME) != null) {
            wireForge(evaluatedProject, extension);
          }
        });
  }

  private static void wireFabric(Project loaderProject, ClientTestExtension extension) {
    Object loom = loaderProject.getExtensions().getByName(FABRIC_EXTENSION_NAME);
    NamedDomainObjectContainer<?> runs = runsOf(loom, "getRunConfigs");
    if (runs.findByName(LOADER_RUN_NAME) == null) {
      Object run = runs.create(LOADER_RUN_NAME);
      InvokerHelper.invokeMethod(run, "client", null);
      InvokerHelper.invokeMethod(run, "setConfigName", loaderProject.getName() + " Client Test");
      InvokerHelper.invokeMethod(run, "runDir", extension.getGameDirectory().get());
      InvokerHelper.invokeMethod(
          run, "property", new Object[] {SCENARIO_PROPERTY, scenarioOf(loaderProject)});
    }

    addToolkitRuntimeDependency(
        loaderProject, extension, "fabric", FABRIC_RUNTIME_CONFIGURATION_NAME);
  }

  // ForgeGradle 7 only inherits the launch settings of the Forge metadata for runs named like one
  // of its own, so a 'clientTest' run cannot be derived from 'client' here.
  private static void wireForge(Project loaderProject, ClientTestExtension extension) {
    Object minecraft = loaderProject.getExtensions().getByName(FORGE_EXTENSION_NAME);
    if (runsOf(minecraft, "getRuns").findByName(LOADER_RUN_NAME) == null) {
      loaderProject
          .getLogger()
          .warn(
              "{} has no '{}' run, define it like the 'client' run with its own working"
                  + " directory.",
              loaderProject,
              LOADER_RUN_NAME);
    }

    addToolkitRuntimeDependency(
        loaderProject, extension, "forge", FORGE_RUNTIME_CONFIGURATION_NAME);
  }

  private static void wireNeoForge(Project loaderProject, ClientTestExtension extension) {
    Object neoForge = loaderProject.getExtensions().getByName(NEOFORGE_EXTENSION_NAME);
    NamedDomainObjectContainer<?> runs = runsOf(neoForge, "getRuns");
    if (runs.findByName(LOADER_RUN_NAME) == null) {
      Object run = runs.create(LOADER_RUN_NAME);
      InvokerHelper.invokeMethod(run, "client", null);
      DirectoryProperty gameDirectory =
          (DirectoryProperty) InvokerHelper.invokeMethod(run, "getGameDirectory", null);
      gameDirectory.set(loaderProject.file(extension.getGameDirectory().get()));
      InvokerHelper.invokeMethod(
          run, "systemProperty", new Object[] {SCENARIO_PROPERTY, scenarioOf(loaderProject)});
    }

    addToolkitRuntimeDependency(
        loaderProject, extension, "neoforge", NEOFORGE_RUNTIME_CONFIGURATION_NAME);
  }

  private static void addToolkitRuntimeDependency(
      Project loaderProject,
      ClientTestExtension extension,
      String loaderName,
      String configurationName) {
    String coordinate = extension.toolkitCoordinate(loaderName);
    if (extension.isClientTestRun() && !declaresModule(loaderProject, coordinate)) {
      ExternalModuleDependency toolkit =
          (ExternalModuleDependency) loaderProject.getDependencies().create(coordinate);
      toolkit.setChanging(true);
      loaderProject.getDependencies().add(configurationName, toolkit);
    }
  }

  private static NamedDomainObjectContainer<?> runsOf(Object loaderExtension, String getterName) {
    return (NamedDomainObjectContainer<?>)
        InvokerHelper.invokeMethod(loaderExtension, getterName, null);
  }

  private static String scenarioOf(Project loaderProject) {
    Object scenario = loaderProject.findProperty(SCENARIO_PROPERTY);
    return scenario == null ? "" : scenario.toString();
  }

  private static boolean declaresModule(Project loaderProject, String coordinate) {
    return loaderProject.getConfigurations().stream()
        .flatMap(configuration -> configuration.getDependencies().stream())
        .anyMatch(
            dependency ->
                coordinate.startsWith(dependency.getGroup() + ":" + dependency.getName() + ":"));
  }
}
