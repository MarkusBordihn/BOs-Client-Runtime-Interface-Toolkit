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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.MultiplayerConsentSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StatusGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.extension.RegisterExtension;

@EnabledIfSystemProperty(named = PaperTestServer.SERVER_JAR_PROPERTY, matches = ".+")
@Timeout(value = 6, unit = TimeUnit.MINUTES)
class PaperServerWithoutConsentClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final long MOTD_ARRIVAL_TICKS = 40L;

  @Test
  @DisplayName("A server that never consents leaves the client only its own player and screen")
  void serverWithoutConsentRefusesControl() throws IOException {
    try (PaperTestServer server = PaperTestServer.startWithoutPlugin("A Paper test server")) {
      CLIENT.joinServer(server.address());
      CLIENT.await(Until.ticksElapsed(MOTD_ARRIVAL_TICKS));

      StatusGetResult status = CLIENT.api().status().get();
      Assertions.assertEquals(
          MultiplayerConsentSource.NONE.wireName(), status.multiplayerConsent(), status.toString());
      Assertions.assertTrue(CLIENT.state().playerGet().available());

      CommandFailedException refusedLook =
          Assertions.assertThrows(
              CommandFailedException.class,
              () -> PaperServerClientTest.lookAtTheGroundAhead(CLIENT));
      Assertions.assertEquals(
          Optional.of(ApiErrorCode.POLICY_DENIED),
          refusedLook.errorCode(),
          refusedLook.getMessage());

      CommandFailedException refusedEntities =
          Assertions.assertThrows(
              CommandFailedException.class, () -> CLIENT.state().entitiesGet());
      Assertions.assertEquals(
          Optional.of(ApiErrorCode.CAPABILITY_UNAVAILABLE),
          refusedEntities.errorCode(),
          refusedEntities.getMessage());
    }

    CLIENT.await(Until.worldLoaded(false));
  }
}
