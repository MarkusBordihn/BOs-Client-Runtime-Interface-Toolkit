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

package de.markusbordihn.clientruntimeinterfacetoolkit.window;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.window.WindowState;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GameWindowServiceTest {

  private static final String SESSION_ID = "session";

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final List<WindowState> appliedStates = new ArrayList<>();
  private int resetCalls;

  private final GameWindowController recordingController =
      new GameWindowController() {
        @Override
        public void apply(WindowState state) {
          GameWindowServiceTest.this.appliedStates.add(state);
        }

        @Override
        public void reset() {
          GameWindowServiceTest.this.resetCalls++;
        }
      };

  @Test
  @DisplayName("A window state is applied on the client tick and reported back")
  void windowStateIsAppliedOnTheClientTick() {
    GameWindowService service =
        new GameWindowService(this.clientTaskExecutor, this.recordingController);
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(
            CommandResult.Deferred.class, service.set(SESSION_ID, WindowState.MAXIMIZED));

    Assertions.assertTrue(this.appliedStates.isEmpty());
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(List.of(WindowState.MAXIMIZED), this.appliedStates);
    Assertions.assertEquals(
        WindowState.MAXIMIZED.wireName(),
        CommandFixtures.resultOf(deferred.future().getNow(null))
            .get(GameWindowService.PARAM_STATE)
            .getAsString());
  }

  @Test
  @DisplayName("Closing the owning session restores the window, another session leaves it")
  void onlyTheOwningSessionRestoresTheWindow() {
    GameWindowService service =
        new GameWindowService(this.clientTaskExecutor, this.recordingController);
    service.set(SESSION_ID, WindowState.BORDERLESS);
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    service.sessionClosed("other");
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);
    Assertions.assertEquals(0, this.resetCalls);

    service.sessionClosed(SESSION_ID);
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);
    Assertions.assertEquals(1, this.resetCalls);
  }

  @Test
  @DisplayName("A window held by a recording preset answers policy denied")
  void windowHeldByARecordingIsPolicyDenied() {
    GameWindowService service =
        new GameWindowService(
            this.clientTaskExecutor,
            new GameWindowController() {
              @Override
              public void apply(WindowState state) {
                throw new GameWindowBusyException("A recording holds the window.");
              }

              @Override
              public void reset() {
                throw new GameWindowBusyException("A recording holds the window.");
              }
            });
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(
            CommandResult.Deferred.class, service.set(SESSION_ID, WindowState.FULLSCREEN));
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        Assertions.assertInstanceOf(CommandResult.Failed.class, deferred.future().getNow(null))
            .error()
            .code());
  }

  @Test
  @DisplayName("A client without a window controller answers capability unavailable")
  void clientWithoutAControllerAnswersCapabilityUnavailable() {
    GameWindowService service = new GameWindowService(this.clientTaskExecutor, null);

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        Assertions.assertInstanceOf(
                CommandResult.Failed.class, service.set(SESSION_ID, WindowState.WINDOWED))
            .error()
            .code());
    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        Assertions.assertInstanceOf(CommandResult.Failed.class, service.reset()).error().code());
  }
}
