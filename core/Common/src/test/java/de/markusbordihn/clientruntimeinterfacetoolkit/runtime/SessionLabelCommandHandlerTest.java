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

package de.markusbordihn.clientruntimeinterfacetoolkit.runtime;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionAccessScope;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SessionLabelCommandHandlerTest {

  private final SessionLabelService labelService = new SessionLabelService();
  private final SessionLabelCommandHandler handler =
      new SessionLabelCommandHandler(this.labelService);

  private static JsonObject named(String name) {
    JsonObject params = new JsonObject();
    params.addProperty(SessionLabelCommandHandler.PARAM_NAME, name);
    return params;
  }

  @Test
  @DisplayName("A label is stored for the asking session and answered as stored")
  void labelIsStoredForTheSession() {
    CommandContext context = CommandFixtures.context();

    JsonObject result =
        CommandFixtures.resultOf(this.handler.handle(context, named("  Easy NPC config-ui  ")));

    Assertions.assertEquals("Easy NPC config-ui", result.get("name").getAsString());
    Assertions.assertEquals(
        Optional.of("Easy NPC config-ui"), this.labelService.label(context.session().id()));
    Assertions.assertEquals(Optional.of("Easy NPC config-ui"), this.labelService.latest());
  }

  @Test
  @DisplayName("Formatting codes and control characters never reach the banner")
  void formattingCodesAndControlCharactersAreRemoved() {
    Assertions.assertEquals(
        "cRed suiteNext", SessionLabelService.sanitize("\u00a7cRed suite\nNext\u0007"));
  }

  @Test
  @DisplayName("Bidirectional controls, zero-width and line separators never reach the banner")
  void bidirectionalAndInvisibleCharactersAreRemoved() {
    Assertions.assertEquals(
        "Suite Test",
        SessionLabelService.sanitize(
            "\u2028Suite\u202e\u200b Test\ufeff\u2029"));
  }

  @Test
  @DisplayName("A label with nothing printable is refused")
  void labelWithNothingPrintableIsRefused() {
    Assertions.assertThrows(
        InvalidParameterException.class,
        () -> this.handler.handle(CommandFixtures.context(), named("\u00a7\u00a7")));
  }

  @Test
  @DisplayName("A label of 128 characters fits suite, class and test method")
  void labelOfTheLimitIsStored() {
    CommandContext context = CommandFixtures.context();

    this.handler.handle(context, named("x".repeat(128)));

    Assertions.assertEquals(Optional.of("x".repeat(128)), this.labelService.latest());
  }

  @Test
  @DisplayName("A label longer than the limit is refused")
  void overlongLabelIsRefused() {
    Assertions.assertThrows(
        InvalidParameterException.class,
        () ->
            this.handler.handle(
                CommandFixtures.context(),
                named("x".repeat(SessionLabelService.MAXIMUM_LENGTH + 1))));
  }

  @Test
  @DisplayName("A granted browser page cannot label the session")
  void grantedBrowserPageIsRefused() {
    CommandContext context = CommandFixtures.context();
    context.session().markAuthenticated(SessionAccessScope.OBSERVING);

    CommandResult.Failed result =
        Assertions.assertInstanceOf(
            CommandResult.Failed.class, this.handler.handle(context, named("spoofed")));

    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, result.error().code());
    Assertions.assertEquals(Optional.empty(), this.labelService.latest());
  }

  @Test
  @DisplayName("Closing the session forgets its label")
  void closingTheSessionForgetsItsLabel() {
    CommandContext context = CommandFixtures.context("s1", ConnectionMode.MENU);
    this.handler.handle(context, named("suite"));

    this.labelService.sessionClosed("s1");

    Assertions.assertEquals(Optional.empty(), this.labelService.label("s1"));
    Assertions.assertEquals(Optional.empty(), this.labelService.latest());
  }
}
