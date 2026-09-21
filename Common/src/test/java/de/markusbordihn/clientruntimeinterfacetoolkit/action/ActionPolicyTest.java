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

package de.markusbordihn.clientruntimeinterfacetoolkit.action;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ClientAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ReleaseAllAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.TextInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ActionPolicyTest {

  private static final ClientAction ACTION = new TextInputAction("hi", false);
  private static final ActionPolicy DENYING = new ActionPolicy(false, () -> false);
  private static final ActionPolicy ALLOWING = new ActionPolicy(true, () -> false);
  private static final ActionPolicy GRANTED = new ActionPolicy(false, () -> true);

  @Test
  @DisplayName("Allows synthetic input in the menu and in singleplayer")
  void allowsInputOutsideMultiplayer() {
    Assertions.assertTrue(DENYING.refusalFor(ACTION, ConnectionMode.MENU).isEmpty());
    Assertions.assertTrue(DENYING.refusalFor(ACTION, ConnectionMode.SINGLEPLAYER).isEmpty());
  }

  @Test
  @DisplayName("Denies synthetic input on a multiplayer server by default")
  void deniesInputInMultiplayer() {
    Optional<ApiError> refusal = DENYING.refusalFor(ACTION, ConnectionMode.MULTIPLAYER);

    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, refusal.orElseThrow().code());
  }

  @Test
  @DisplayName("Allows synthetic input on a multiplayer server once it is opted in")
  void allowsInputInMultiplayerWhenConfigured() {
    Assertions.assertTrue(ALLOWING.refusalFor(ACTION, ConnectionMode.MULTIPLAYER).isEmpty());
  }

  @Test
  @DisplayName("Allows synthetic input on a multiplayer server that grants control")
  void allowsInputInMultiplayerWhenGranted() {
    Assertions.assertTrue(GRANTED.refusalFor(ACTION, ConnectionMode.MULTIPLAYER).isEmpty());
  }

  @Test
  @DisplayName("Denies the chat screen on a multiplayer server that grants control")
  void deniesTheChatScreenWhenGranted() {
    Optional<ApiError> refusal =
        GRANTED.refusalFor(ACTION, InputFixtures.chatScreen(ConnectionMode.MULTIPLAYER));

    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, refusal.orElseThrow().code());
  }

  @Test
  @DisplayName("Always allows a release, even on a multiplayer server")
  void alwaysAllowsARelease() {
    Assertions.assertTrue(
        DENYING.refusalFor(ReleaseAllAction.INSTANCE, ConnectionMode.MULTIPLAYER).isEmpty());
    Assertions.assertTrue(
        DENYING
            .refusalFor(
                ReleaseAllAction.INSTANCE, InputFixtures.chatScreen(ConnectionMode.MULTIPLAYER))
            .isEmpty());
  }

  @Test
  @DisplayName("Denies the chat screen on a multiplayer server even when input is opted in")
  void deniesTheChatScreenInMultiplayer() {
    Optional<ApiError> refusal =
        ALLOWING.refusalFor(ACTION, InputFixtures.chatScreen(ConnectionMode.MULTIPLAYER));

    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, refusal.orElseThrow().code());
  }

  @Test
  @DisplayName("Allows the chat screen in singleplayer")
  void allowsTheChatScreenInSingleplayer() {
    Assertions.assertTrue(
        DENYING
            .refusalFor(ACTION, InputFixtures.chatScreen(ConnectionMode.SINGLEPLAYER))
            .isEmpty());
  }

  @Test
  @DisplayName("Allows another screen on a multiplayer server once input is opted in")
  void allowsAnotherScreenInMultiplayer() {
    Assertions.assertTrue(
        ALLOWING
            .refusalFor(ACTION, InputFixtures.screen(ConnectionMode.MULTIPLAYER, false, 0.0d, 0.0d))
            .isEmpty());
  }
}
