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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.AssertOutcome;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConditionNotMetExceptionTest {

  @Test
  @DisplayName("An observation adds expected and actual value per condition and the open screen")
  void observationNamesEveryCondition() {
    ConditionNotMetException notMet =
        new ConditionNotMetException(
            "all",
            List.of(Until.screenNot("minecraft:title")),
            Duration.ofSeconds(2),
            JsonValue.EMPTY);

    ConditionNotMetException observed =
        notMet.withObservation(
            List.of(
                new AssertOutcome("screenNot", "not minecraft:title", "minecraft:title", false),
                new AssertOutcome("worldLoaded", "true", "true", true)),
            "minecraft:title");

    String message = observed.getMessage();
    Assertions.assertTrue(message.startsWith(notMet.getMessage()), message);
    Assertions.assertTrue(
        message.contains(
            "not held: screenNot, expected not minecraft:title, actual minecraft:title"),
        message);
    Assertions.assertTrue(message.contains("held:     worldLoaded"), message);
    Assertions.assertTrue(message.endsWith("open screen: minecraft:title"), message);
    Assertions.assertEquals(notMet.conditions(), observed.conditions());
    Assertions.assertEquals(notMet.timeout(), observed.timeout());
  }
}
