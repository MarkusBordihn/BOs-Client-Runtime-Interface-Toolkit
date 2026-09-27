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

package de.markusbordihn.clientruntimeinterfacetoolkit.verification;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.condition.ConditionEvaluator;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionOutcome;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionSet;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AssertionResponsesTest {

  private final RuntimeSnapshot inWorld = SnapshotFixtures.inWorld();

  @Test
  @DisplayName("A passing assertion reports every condition with its actual value")
  void passingAssertionReportsEveryCondition() {
    List<ConditionOutcome> outcomes = this.outcomes(new StateCondition.PlayerAvailable(true));
    JsonObject result = AssertionResponses.passed(this.inWorld.sequence(), outcomes);

    Assertions.assertTrue(result.get("passed").getAsBoolean());
    Assertions.assertEquals(SnapshotFixtures.SEQUENCE, result.get("sequence").getAsLong());

    JsonObject condition = result.getAsJsonArray("conditions").get(0).getAsJsonObject();
    Assertions.assertEquals("playerAvailable", condition.get("condition").getAsString());
    Assertions.assertEquals("true", condition.get("expected").getAsString());
    Assertions.assertEquals("true", condition.get("actual").getAsString());
    Assertions.assertTrue(condition.get("matched").getAsBoolean());
  }

  @Test
  @DisplayName("A failed assertion answers ASSERTION_FAILED with expected and actual")
  void failedAssertionCarriesExpectedAndActual() {
    List<ConditionOutcome> outcomes = this.outcomes(new StateCondition.ScreenIs("minecraft:title"));
    ApiError error = AssertionResponses.failed(this.inWorld.sequence(), true, outcomes);

    Assertions.assertEquals(ApiErrorCode.ASSERTION_FAILED, error.code());
    Assertions.assertEquals(
        "Assertion failed: screen expected minecraft:title, actual "
            + SnapshotFixtures.containerScreen().id()
            + ".",
        error.message());

    JsonObject data = error.data().getAsJsonObject();
    Assertions.assertFalse(data.get("passed").getAsBoolean());
    Assertions.assertTrue(data.get("requireAll").getAsBoolean());

    JsonObject condition = data.getAsJsonArray("conditions").get(0).getAsJsonObject();
    Assertions.assertEquals("minecraft:title", condition.get("expected").getAsString());
    Assertions.assertEquals(
        SnapshotFixtures.containerScreen().id(), condition.get("actual").getAsString());
    Assertions.assertFalse(condition.get("matched").getAsBoolean());
  }

  @Test
  @DisplayName("The message of a failed assertion names only the conditions that did not match")
  void messageNamesOnlyTheFailedConditions() {
    List<ConditionOutcome> outcomes =
        this.outcomes(
            new StateCondition.PlayerAvailable(true),
            new StateCondition.SequenceAbove(SnapshotFixtures.SEQUENCE));
    ApiError error = AssertionResponses.failed(this.inWorld.sequence(), true, outcomes);

    Assertions.assertEquals(
        "Assertion failed: sequenceAbove expected above "
            + SnapshotFixtures.SEQUENCE
            + ", actual "
            + SnapshotFixtures.SEQUENCE
            + ".",
        error.message());
    Assertions.assertEquals(2, error.data().getAsJsonObject().getAsJsonArray("conditions").size());
  }

  private List<ConditionOutcome> outcomes(StateCondition... conditions) {
    return ConditionEvaluator.inspect(
        new ConditionSet(List.of(conditions), true),
        this.inWorld,
        null,
        Set.of(),
        ConditionContext.EMPTY);
  }
}
