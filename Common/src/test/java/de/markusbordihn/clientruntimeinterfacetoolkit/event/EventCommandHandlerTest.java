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

package de.markusbordihn.clientruntimeinterfacetoolkit.event;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ToolkitCapabilities;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EventCommandHandlerTest {

  private static final int QUEUE_CAPACITY = 32;

  private final EventDispatcher eventDispatcher = new EventDispatcher(QUEUE_CAPACITY);
  private final EventSubscribeCommandHandler subscribeHandler =
      new EventSubscribeCommandHandler(this.eventDispatcher);
  private final EventUnsubscribeCommandHandler unsubscribeHandler =
      new EventUnsubscribeCommandHandler(this.eventDispatcher);
  private final CommandContext context = CommandFixtures.context();

  @AfterEach
  void stopDispatcher() {
    this.eventDispatcher.stop();
  }

  @Test
  @DisplayName("Both commands need the events capability")
  void bothCommandsNeedTheEventsCapability() {
    Assertions.assertEquals(ToolkitCapabilities.EVENTS, this.subscribeHandler.capability());
    Assertions.assertEquals(ToolkitCapabilities.EVENTS, this.unsubscribeHandler.capability());
  }

  @Test
  @DisplayName("Subscribing answers with the sorted families and the queue capacity")
  void subscribingAnswersWithFamiliesAndCapacity() {
    JsonObject result =
        CommandFixtures.resultOf(
            this.subscribeHandler.handle(
                this.context, this.families(EventFamily.HOTBAR, EventFamily.LIFECYCLE)));

    Assertions.assertEquals(
        List.of(EventFamily.LIFECYCLE.wireName(), EventFamily.HOTBAR.wireName()),
        this.wireNames(result));
    Assertions.assertEquals(QUEUE_CAPACITY, result.get("queueCapacity").getAsInt());
  }

  @Test
  @DisplayName("Subscribing again replaces the families of the session")
  void subscribingAgainReplacesFamilies() {
    this.subscribeHandler.handle(this.context, this.families(EventFamily.HOTBAR));
    JsonObject result =
        CommandFixtures.resultOf(
            this.subscribeHandler.handle(this.context, this.families(EventFamily.SCREEN)));

    Assertions.assertEquals(List.of(EventFamily.SCREEN.wireName()), this.wireNames(result));
  }

  @Test
  @DisplayName("Subscribing without a family is refused")
  void subscribingWithoutFamilyIsRefused() {
    this.assertInvalid(this.subscribeHandler.handle(this.context, new JsonObject()));
    this.assertInvalid(this.subscribeHandler.handle(this.context, this.families()));
  }

  @Test
  @DisplayName("An unknown family name is refused")
  void unknownFamilyNameIsRefused() {
    JsonArray names = new JsonArray();
    names.add("player.mood");
    JsonObject params = new JsonObject();
    params.add("families", names);

    this.assertInvalid(this.subscribeHandler.handle(this.context, params));
  }

  @Test
  @DisplayName("A coalesce flag that is not a boolean is refused")
  void nonBooleanCoalesceIsRefused() {
    JsonObject params = this.families(EventFamily.SCREEN);
    params.addProperty("coalesce", "yes");

    this.assertInvalid(this.subscribeHandler.handle(this.context, params));
  }

  @Test
  @DisplayName("Unsubscribing a single family keeps the remaining ones")
  void unsubscribingSingleFamilyKeepsTheRest() {
    this.subscribeHandler.handle(
        this.context, this.families(EventFamily.HOTBAR, EventFamily.SCREEN));
    JsonObject result =
        CommandFixtures.resultOf(
            this.unsubscribeHandler.handle(this.context, this.families(EventFamily.HOTBAR)));

    Assertions.assertEquals(List.of(EventFamily.SCREEN.wireName()), this.wireNames(result));
    Assertions.assertTrue(this.eventDispatcher.hasSubscribers());
  }

  @Test
  @DisplayName("Unsubscribing without a family drops the whole subscription")
  void unsubscribingWithoutFamilyDropsEverything() {
    this.subscribeHandler.handle(
        this.context, this.families(EventFamily.HOTBAR, EventFamily.SCREEN));
    JsonObject result =
        CommandFixtures.resultOf(this.unsubscribeHandler.handle(this.context, new JsonObject()));

    Assertions.assertEquals(List.of(), this.wireNames(result));
    Assertions.assertFalse(this.eventDispatcher.hasSubscribers());
  }

  @Test
  @DisplayName("Unsubscribing without a subscription answers with an empty list")
  void unsubscribingWithoutSubscriptionAnswersEmpty() {
    JsonObject result =
        CommandFixtures.resultOf(
            this.unsubscribeHandler.handle(
                CommandFixtures.context("s2", ConnectionMode.SINGLEPLAYER),
                this.families(EventFamily.HOTBAR)));

    Assertions.assertEquals(List.of(), this.wireNames(result));
  }

  private JsonObject families(EventFamily... families) {
    JsonArray names = new JsonArray();
    for (EventFamily family : families) {
      names.add(family.wireName());
    }
    JsonObject params = new JsonObject();
    params.add("families", names);

    return params;
  }

  private List<String> wireNames(JsonObject result) {
    List<String> names = new ArrayList<>();
    for (JsonElement entry : result.getAsJsonArray("subscribed")) {
      names.add(entry.getAsString());
    }

    return names;
  }

  private void assertInvalid(CommandResult result) {
    CommandResult.Failed failed = Assertions.assertInstanceOf(CommandResult.Failed.class, result);
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, failed.error().code());
  }
}
