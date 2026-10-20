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

// Loom, ForgeGradle and NeoGradle are not on the plugin classpath, so their extensions are called
// dynamically.
final class LoaderRunWiring {

  static final String LOADER_RUN_NAME = "clientTest";
  static final String SCENARIO_PROPERTY = "clientruntime.testScenario";
  private static final String FABRIC_EXTENSION_NAME = "loom";
  private static final String FABRIC_RUNTIME_CONFIGURATION_NAME = "modLocalRuntime";
  private static final String FORGE_EXTENSION_NAME = "minecraft";
  private static final String FORGE_DEPENDENCY_EXTENSION_NAME = "fg";
  private static final String FORGE_RUNTIME_CONFIGURATION_NAME = "runtimeOnly";
  private static final String NEOFORGE_RUNS_EXTENSION_NAME = "runs";
  private static final String NEOFORGE_CLIENT_RUN_TYPE = "client";
  private static final String NEOFORGE_RUNTIME_CONFIGURATION_NAME = "runtimeOnly";

  private LoaderRunWiring() {}

  static void wireBeforeLoaderPluginsCreateRunTasks(
      Project loaderProject, ClientTestExtension extension) {
    loaderProject.afterEvaluate(
        evaluatedProject -> {
          if (evaluatedProject.getExtensions().findByName(FABRIC_EXTENSION_NAME) != null) {
            wireFabric(evaluatedProject, extension);
          } else if (evaluatedProject.getExtensions().findByName(FORGE_DEPENDENCY_EXTENSION_NAME)
              != null) {
            wireForge(evaluatedProject, extension);
          } else if (evaluatedProject.getExtensions().findByName(NEOFORGE_RUNS_EXTENSION_NAME)
              != null) {
            wireNeoForge(evaluatedProject, extension);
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

    String coordinate = extension.toolkitCoordinate("fabric");
    if (extension.isClientTestRun() && !declaresModule(loaderProject, coordinate)) {
      ExternalModuleDependency toolkit =
          (ExternalModuleDependency) loaderProject.getDependencies().create(coordinate);
      toolkit.setChanging(true);
      loaderProject.getDependencies().add(FABRIC_RUNTIME_CONFIGURATION_NAME, toolkit);
    }
  }

  // ForgeGradle 7 cannot derive 'clientTest' from 'client', so ForgeGradle 6 does not either.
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

    String coordinate = extension.toolkitCoordinate("forge");
    if (extension.isClientTestRun() && !declaresModule(loaderProject, coordinate)) {
      Object forgeDependencies =
          loaderProject.getExtensions().getByName(FORGE_DEPENDENCY_EXTENSION_NAME);
      Object toolkit = InvokerHelper.invokeMethod(forgeDependencies, "deobf", coordinate);
      if (toolkit instanceof ExternalModuleDependency moduleDependency) {
        moduleDependency.setChanging(true);
      }
      loaderProject.getDependencies().add(FORGE_RUNTIME_CONFIGURATION_NAME, toolkit);
    }
  }

  private static void wireNeoForge(Project loaderProject, ClientTestExtension extension) {
    NamedDomainObjectContainer<?> runs =
        (NamedDomainObjectContainer<?>)
            loaderProject.getExtensions().getByName(NEOFORGE_RUNS_EXTENSION_NAME);
    if (runs.findByName(LOADER_RUN_NAME) == null) {
      Object run = runs.create(LOADER_RUN_NAME);
      InvokerHelper.invokeMethod(run, "configure", NEOFORGE_CLIENT_RUN_TYPE);
      InvokerHelper.invokeMethod(
          run, "workingDirectory", loaderProject.file(extension.getGameDirectory().get()));
      InvokerHelper.invokeMethod(
          run, "systemProperty", new Object[] {SCENARIO_PROPERTY, scenarioOf(loaderProject)});
    }

    String coordinate = extension.toolkitCoordinate("neoforge");
    if (extension.isClientTestRun() && !declaresModule(loaderProject, coordinate)) {
      ExternalModuleDependency toolkit =
          (ExternalModuleDependency) loaderProject.getDependencies().create(coordinate);
      toolkit.setChanging(true);
      loaderProject.getDependencies().add(NEOFORGE_RUNTIME_CONFIGURATION_NAME, toolkit);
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
