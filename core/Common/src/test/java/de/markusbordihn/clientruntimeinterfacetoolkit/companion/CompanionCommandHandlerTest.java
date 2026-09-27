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

package de.markusbordihn.clientruntimeinterfacetoolkit.companion;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventDispatcher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CompanionCommandHandlerTest {

  private static final int QUEUE_CAPACITY = 32;
  private static final int MAXIMUM_RATE_PER_SECOND = 5;

  private final EventDispatcher eventDispatcher = new EventDispatcher(QUEUE_CAPACITY);
  private final CompanionFeedService companionFeedService =
      new CompanionFeedService(
          this.eventDispatcher, SnapshotFixtures::profile, MAXIMUM_RATE_PER_SECOND);
  private final CompanionSubscribeCommandHandler subscribeHandler =
      new CompanionSubscribeCommandHandler(this.companionFeedService, this.eventDispatcher);
  private final CompanionUnsubscribeCommandHandler unsubscribeHandler =
      new CompanionUnsubscribeCommandHandler(this.companionFeedService);
  private final CommandContext context = CommandFixtures.context();

  @AfterEach
  void stopDispatcher() {
    this.eventDispatcher.stop();
  }

  @Test
  @DisplayName("Both commands need the companion capability")
  void bothCommandsNeedTheCompanionCapability() {
    Assertions.assertEquals(
        ToolkitCapability.COMPANION.capability(), this.subscribeHandler.capability());
    Assertions.assertEquals(
        ToolkitCapability.COMPANION.capability(), this.unsubscribeHandler.capability());
  }

  @Test
  @DisplayName("Subscribing without a rate answers with the default rate and the queue capacity")
  void subscribingWithoutRateAnswersWithDefaults() {
    JsonObject result = CommandFixtures.resultOf(this.subscribed(new JsonObject()));

    Assertions.assertEquals(
        EventName.COMPANION_STATE.wireName(), result.get("event").getAsString());
    Assertions.assertEquals(
        CompanionFeedService.DEFAULT_RATE_PER_SECOND, result.get("ratePerSecond").getAsInt());
    Assertions.assertEquals(QUEUE_CAPACITY, result.get("queueCapacity").getAsInt());
  }

  @Test
  @DisplayName("The answer carries the clamped rate, not the requested one")
  void answerCarriesClampedRate() {
    JsonObject result =
        CommandFixtures.resultOf(this.subscribed(this.rate(MAXIMUM_RATE_PER_SECOND + 3)));

    Assertions.assertEquals(MAXIMUM_RATE_PER_SECOND, result.get("ratePerSecond").getAsInt());
  }

  @Test
  @DisplayName("A rate below one is refused")
  void rateBelowOneIsRefused() {
    this.assertInvalid(this.subscribed(this.rate(0)));
    Assertions.assertFalse(this.companionFeedService.hasSubscribers());
  }

  @Test
  @DisplayName("A rate that is not a number is refused")
  void rateThatIsNotANumberIsRefused() {
    JsonObject params = new JsonObject();
    params.addProperty(CompanionSubscribeCommandHandler.PARAM_RATE_PER_SECOND, "fast");

    this.assertInvalid(this.subscribed(params));
  }

  @Test
  @DisplayName("Unsubscribing names the event and drops the feed")
  void unsubscribingNamesTheEventAndDropsTheFeed() {
    this.subscribed(new JsonObject());
    JsonObject result = CommandFixtures.resultOf(this.unsubscribed(new JsonObject()));

    Assertions.assertEquals(
        EventName.COMPANION_STATE.wireName(), result.get("event").getAsString());
    Assertions.assertFalse(this.companionFeedService.hasSubscribers());
  }

  @Test
  @DisplayName("Unsubscribing without a feed answers instead of failing")
  void unsubscribingWithoutFeedAnswers() {
    JsonObject result = CommandFixtures.resultOf(this.unsubscribed(new JsonObject()));

    Assertions.assertEquals(
        EventName.COMPANION_STATE.wireName(), result.get("event").getAsString());
  }

  private CommandResult subscribed(JsonObject params) {
    return CommandFixtures.handled(this.subscribeHandler, this.context, params);
  }

  private CommandResult unsubscribed(JsonObject params) {
    return CommandFixtures.handled(this.unsubscribeHandler, this.context, params);
  }

  private JsonObject rate(int ratePerSecond) {
    JsonObject params = new JsonObject();
    params.addProperty(CompanionSubscribeCommandHandler.PARAM_RATE_PER_SECOND, ratePerSecond);

    return params;
  }

  private void assertInvalid(CommandResult result) {
    CommandResult.Failed failed = Assertions.assertInstanceOf(CommandResult.Failed.class, result);
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, failed.error().code());
  }
}
