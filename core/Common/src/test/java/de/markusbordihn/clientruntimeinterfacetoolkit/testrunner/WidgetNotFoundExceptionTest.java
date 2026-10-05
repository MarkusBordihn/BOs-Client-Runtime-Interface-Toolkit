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
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WidgetNotFoundExceptionTest {

  private static final JsonValue SCREEN = JsonValue.parse("{\"id\":\"minecraft:options\"}");

  @Test
  @DisplayName("The message lists what the screen offered instead")
  void messageListsTheWidgetsOfTheScreen() {
    List<JsonValue> widgets =
        List.of(
            JsonValue.parse(
                "{\"id\":\"button_0\",\"text\":\"Done\",\"translationKey\":\"gui.done\"}"),
            JsonValue.parse("{\"id\":\"button_1\",\"tooltip\":\"Delete\"}"));

    String message =
        new WidgetNotFoundException(By.text("Cancel"), Duration.ofSeconds(1), SCREEN, widgets)
            .getMessage();

    Assertions.assertTrue(message.contains("on screen minecraft:options."), message);
    Assertions.assertTrue(
        message.contains("{id=button_0, text=Done, translationKey=gui.done}"), message);
    Assertions.assertTrue(message.contains("{id=button_1, tooltip=Delete}"), message);
  }

  @Test
  @DisplayName("A crowded screen lists its first widgets and the total count")
  void crowdedScreenIsCapped() {
    List<JsonValue> widgets = Collections.nCopies(45, JsonValue.parse("{\"id\":\"slot\"}"));

    String message =
        new WidgetNotFoundException(By.text("Cancel"), Duration.ofSeconds(1), SCREEN, widgets)
            .getMessage();

    Assertions.assertTrue(message.contains("First 40 of 45 widgets"), message);
    Assertions.assertEquals(40, message.lines().filter(line -> line.contains("{id=slot}")).count());
  }

  @Test
  @DisplayName("An empty screen says so")
  void emptyScreenSaysSo() {
    String message =
        new WidgetNotFoundException(By.text("Cancel"), Duration.ofSeconds(1), SCREEN).getMessage();

    Assertions.assertTrue(message.endsWith("The screen has no widgets."), message);
  }
}
