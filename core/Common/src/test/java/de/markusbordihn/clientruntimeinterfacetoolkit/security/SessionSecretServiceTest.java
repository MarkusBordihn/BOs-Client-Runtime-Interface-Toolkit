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

package de.markusbordihn.clientruntimeinterfacetoolkit.security;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SessionSecretServiceTest {

  @Test
  @DisplayName("The current secret is the one the service accepts")
  void currentSecretIsAccepted() {
    SessionSecretService service = new SessionSecretService(SessionSecret.of("first"));

    Assertions.assertEquals("first", service.current().value());
    Assertions.assertTrue(service.matches("first"));
    Assertions.assertFalse(service.matches("second"));
  }

  @Test
  @DisplayName("Rotating refuses the previous secret immediately")
  void rotatingRefusesPreviousSecret() {
    SessionSecretService service = new SessionSecretService(SessionSecret.of("first"));

    SessionSecret rotated = service.rotate();

    Assertions.assertNotEquals("first", rotated.value());
    Assertions.assertFalse(service.matches("first"));
    Assertions.assertTrue(service.matches(rotated.value()));
    Assertions.assertEquals(rotated, service.current());
  }

  @Test
  @DisplayName("Every rotation reaches the listeners that keep the discovery file current")
  void rotationReachesListeners() {
    SessionSecretService service = new SessionSecretService(SessionSecret.of("first"));
    List<String> rotations = new ArrayList<>();
    service.onRotated(rotated -> rotations.add(rotated.value()));

    String second = service.rotate().value();
    String third = service.rotate().value();

    Assertions.assertEquals(List.of(second, third), rotations);
  }

  @Test
  @DisplayName("A generated service starts with a secret of its own")
  void generatedServiceStartsWithSecret() {
    Assertions.assertNotEquals(
        new SessionSecretService().current(), new SessionSecretService().current());
  }

  @Test
  @DisplayName("The secret never reaches a log line through toString")
  void secretNeverReachesToString() {
    Assertions.assertFalse(
        new SessionSecretService(SessionSecret.of("first")).toString().contains("first"));
  }
}
