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

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionAccessScope;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SessionRotateCommandHandlerTest {

  private static final Instant ROTATED_AT = Instant.parse("2026-09-16T10:15:30Z");

  private final SessionSecretService secretService =
      new SessionSecretService(SessionSecret.of("first"));
  private final SessionRotateCommandHandler handler =
      new SessionRotateCommandHandler(this.secretService, Clock.fixed(ROTATED_AT, ZoneOffset.UTC));

  @Test
  @DisplayName("Rotating answers with the new secret on the authenticated session")
  void rotatingAnswersWithTheNewSecret() {
    JsonObject result = this.rotate();

    Assertions.assertEquals(
        this.secretService.current().value(), result.get("secret").getAsString());
    Assertions.assertNotEquals("first", result.get("secret").getAsString());
    Assertions.assertEquals(ROTATED_AT.toString(), result.get("rotatedAt").getAsString());
  }

  @Test
  @DisplayName("The previous secret is refused right after the answer went out")
  void previousSecretIsRefusedAfterTheAnswer() {
    this.rotate();

    Assertions.assertFalse(this.secretService.matches("first"));
  }

  @Test
  @DisplayName("A granted browser page is refused and never sees a secret")
  void aGrantedBrowserPageIsRefused() {
    CommandContext context = CommandFixtures.context();
    context.session().markAuthenticated(SessionAccessScope.OBSERVING);

    CommandResult.Failed result =
        Assertions.assertInstanceOf(
            CommandResult.Failed.class, this.handler.handle(context, new JsonObject()));

    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, result.error().code());
    Assertions.assertTrue(this.secretService.matches("first"));
  }

  @Test
  @DisplayName("Rotating needs the session capability")
  void rotatingNeedsTheSessionCapability() {
    Assertions.assertEquals(ToolkitCapability.SESSION.capability(), this.handler.capability());
  }

  private JsonObject rotate() {
    return CommandFixtures.resultOf(
        this.handler.handle(CommandFixtures.context(), new JsonObject()));
  }
}
