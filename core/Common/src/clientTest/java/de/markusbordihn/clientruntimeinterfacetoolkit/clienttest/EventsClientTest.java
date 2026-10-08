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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.HotbarSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WorldSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.EventRecorder;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.EventsSubscribeResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.EventsUnsubscribeResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.transport.RuntimeEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class EventsClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String PAUSE_SCREEN_ID = "minecraft:pause";

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(15);
  private static final Duration SILENCE_TIMEOUT = Duration.ofSeconds(2);
  private static final int FLOOD_TICKS = 60;
  private static final Duration FLOOD_DURATION =
      Duration.ofSeconds(FLOOD_TICKS).dividedBy(WorldSnapshot.TICKS_PER_SECOND);

  private static void assumeInputScenario() {
    Assumptions.assumeTrue(
        ClientScenarios.INPUT.equals(ClientScenarios.requested()),
        "The input client test scenario is not running, start it with -D"
            + ClientScenarios.SCENARIO_PROPERTY
            + "="
            + ClientScenarios.INPUT.id());

    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
  }

  private static EventsSubscribeResult subscribe(EventFamily... families) {
    return CLIENT
        .events()
        .subscribe(
            Parameters.of()
                .withStrings(
                    "families", Arrays.stream(families).map(EventFamily::wireName).toList()));
  }

  private static EventsSubscribeResult subscribe(EventName... events) {
    return CLIENT
        .events()
        .subscribe(
            Parameters.of()
                .withStrings("events", Arrays.stream(events).map(EventName::wireName).toList()));
  }

  private static void closeOpenScreen() {
    if (!CLIENT.state().screenGet().screen().open()) {
      return;
    }

    try {
      CLIENT.gui().close();
    } catch (CommandFailedException e) {
      Assertions.assertEquals(
          Optional.of(ApiErrorCode.POLICY_DENIED), e.errorCode(), e.getMessage());
    }

    CLIENT.await(OBSERVATION_TIMEOUT, Until.noScreen());
  }

  private static void pressEscape() {
    Assertions.assertTrue(CLIENT.input().key(Parameters.of("key", KeyNames.KEY_ESCAPE)).accepted());
  }

  private static long selectAnotherHotbarSlot() {
    long selectedSlot = CLIENT.state().hotbarGet().hotbar().orElseThrow().selectedSlot();
    long target = (selectedSlot + 1) % HotbarSnapshot.SLOT_COUNT;

    Assertions.assertTrue(
        CLIENT.control().hotbarSelect(Parameters.of().with("slot", target)).accepted());

    return target;
  }

  private static void assertSilentAbout(EventRecorder events, String event, String reason) {
    Optional<RuntimeEvent> received = events.poll(event, SILENCE_TIMEOUT);

    Assertions.assertTrue(received.isEmpty(), "The client sent " + event + " " + reason + ".");
  }

  @AfterEach
  void endEverySubscription() {
    CLIENT.events().unsubscribe();
  }

  @Test
  @DisplayName("Subscribing answers with the sorted families and the queue capacity")
  void subscribingAnswersWithFamiliesAndCapacity() {
    EventsSubscribeResult result = subscribe(EventFamily.HOTBAR, EventFamily.LIFECYCLE);

    Assertions.assertEquals(
        List.of(EventFamily.LIFECYCLE.wireName(), EventFamily.HOTBAR.wireName()),
        result.subscribed());
    Assertions.assertTrue(result.queueCapacity() > 0L, result.toString());
  }

  @Test
  @DisplayName("Unsubscribing without a family ends the subscription of the session")
  void unsubscribingWithoutFamilyEndsTheSubscription() {
    subscribe(EventFamily.HOTBAR, EventFamily.SCREEN);

    EventsUnsubscribeResult result = CLIENT.events().unsubscribe();

    Assertions.assertEquals(List.of(), result.subscribed());
  }

  @Test
  @DisplayName("A screen change reaches a session subscribed to the screen family")
  void screenChangeReachesASubscribedSession() {
    assumeInputScenario();
    closeOpenScreen();
    subscribe(EventFamily.SCREEN);

    try (EventRecorder events = CLIENT.record()) {
      pressEscape();

      RuntimeEvent event = events.await(EventName.SCREEN_CHANGED.wireName(), OBSERVATION_TIMEOUT);

      Assertions.assertEquals(
          PAUSE_SCREEN_ID, event.data().get("to").string("id"), event.toString());
      Assertions.assertFalse(event.data().get("from").flag("open"), event.toString());
    } finally {
      closeOpenScreen();
    }
  }

  @Test
  @DisplayName("A hotbar change reaches a session subscribed to the hotbar family")
  void hotbarChangeReachesASubscribedSession() {
    assumeInputScenario();
    closeOpenScreen();
    subscribe(EventFamily.HOTBAR);

    try (EventRecorder events = CLIENT.record()) {
      long selectedSlot = selectAnotherHotbarSlot();

      RuntimeEvent event = events.await(EventName.HOTBAR_CHANGED.wireName(), OBSERVATION_TIMEOUT);

      Assertions.assertEquals(selectedSlot, event.data().integer("selectedSlot"), event.toString());
    }
  }

  @Test
  @DisplayName("An event of a family the session did not subscribe to never arrives")
  void eventOfAnUnsubscribedFamilyNeverArrives() {
    assumeInputScenario();
    closeOpenScreen();
    subscribe(EventFamily.HOTBAR);

    try (EventRecorder events = CLIENT.record()) {
      selectAnotherHotbarSlot();
      events.await(EventName.HOTBAR_CHANGED.wireName(), OBSERVATION_TIMEOUT);

      pressEscape();
      CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(PAUSE_SCREEN_ID));

      assertSilentAbout(
          events, EventName.SCREEN_CHANGED.wireName(), "without a subscription for it");
    } finally {
      closeOpenScreen();
    }
  }

  @Test
  @DisplayName("A session subscribed to a single event name is spared its siblings")
  void sessionSubscribedToASingleNameIsSparedItsSiblings() {
    assumeInputScenario();

    try (EventRecorder events = CLIENT.record()) {
      EventsSubscribeResult result = subscribe(EventName.WORLD_CHANGED);

      Assertions.assertEquals(List.of(EventFamily.WORLD.wireName()), result.subscribed());
      Assertions.assertEquals(List.of(EventName.WORLD_CHANGED.wireName()), result.events());

      assertSilentAbout(
          events,
          EventName.WORLD_TIME_CHANGED.wireName(),
          "to a session that only asked for " + EventName.WORLD_CHANGED.wireName());
    }
  }

  @Test
  @DisplayName("A movement flood leaves the connection usable")
  void movementFloodLeavesTheConnectionUsable() throws InterruptedException {
    assumeInputScenario();
    closeOpenScreen();
    subscribe(EventFamily.PLAYER_MOVEMENT);

    try (EventRecorder events = CLIENT.record()) {
      Assertions.assertTrue(
          CLIENT
              .control()
              .playerMove(Parameters.of().with("forward", 1L).with("ticks", FLOOD_TICKS))
              .accepted());
      Thread.sleep(FLOOD_DURATION.toMillis());

      Assertions.assertTrue(CLIENT.isOpen(), "The event flood closed the connection.");
      events.await(EventName.PLAYER_MOVEMENT_CHANGED.wireName(), OBSERVATION_TIMEOUT);
      Assertions.assertTrue(
          CLIENT.state().screenGet().available(),
          "The connection stopped answering commands after the event flood.");
    }
  }
}
