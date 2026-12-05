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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.scenario.ClientScenario;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import java.util.Optional;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.commons.support.AnnotationSupport;

final class ScenarioCondition implements ExecutionCondition {

  private static boolean isMetBy(ScenarioRequirement requirement, ClientScenario scenario) {
    return switch (requirement) {
      case NONE -> scenario.id().isEmpty();
      case ANY -> !scenario.id().isEmpty();
      case INPUT -> ClientScenarios.INPUT.equals(scenario);
      case HOTBAR -> ClientScenarios.HOTBAR.equals(scenario);
      case BENCHMARK -> ClientScenarios.BENCHMARK.equals(scenario);
      case OBSERVABLE_CHANGES -> scenario.observableChanges();
      case PLAYER_MAY_CHANGE -> scenario.id().isEmpty() || scenario.observableChanges();
    };
  }

  private static String reasonFor(ScenarioRequirement requirement, ClientScenario scenario) {
    return switch (requirement) {
      case NONE -> "A client test scenario drives the client into a world.";
      case ANY -> "Only a client test scenario drives the client into a world.";
      case INPUT -> notRunning(ClientScenarios.INPUT);
      case HOTBAR -> notRunning(ClientScenarios.HOTBAR);
      case BENCHMARK -> notRunning(ClientScenarios.BENCHMARK);
      case OBSERVABLE_CHANGES ->
          "Only a scenario that acts on its own walks into a world and opens a screen there.";
      case PLAYER_MAY_CHANGE -> "The " + scenario.id() + " scenario keeps the local player still.";
    };
  }

  private static String notRunning(ClientScenario scenario) {
    return "The "
        + scenario.id()
        + " client test scenario is not running, start it with -D"
        + ClientScenarios.SCENARIO_PROPERTY
        + "="
        + scenario.id()
        + ".";
  }

  @Override
  public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
    Optional<EnabledInScenario> annotation =
        AnnotationSupport.findAnnotation(context.getElement(), EnabledInScenario.class);
    if (annotation.isEmpty()) {
      return ConditionEvaluationResult.enabled("No client test scenario is required.");
    }

    ScenarioRequirement requirement = annotation.get().value();
    ClientScenario scenario = ClientScenarios.requested();
    if (isMetBy(requirement, scenario)) {
      return ConditionEvaluationResult.enabled(
          "The client test scenario meets " + requirement + ".");
    }

    return ConditionEvaluationResult.disabled(reasonFor(requirement, scenario));
  }
}
