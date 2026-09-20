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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CompanionStateField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.HotbarSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PlayerSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.StateResponses;

public final class CompanionResponses {

  private CompanionResponses() {}

  public static JsonObject state(RuntimeSnapshot snapshot, ProfileSnapshot profile) {
    JsonObject state = new JsonObject();
    state.add(
        CompanionStateField.SCREEN.wireName(), StateResponses.describeScreen(snapshot.screen()));
    state.addProperty(CompanionStateField.DIMENSION.wireName(), dimension(snapshot.player()));
    state.add(CompanionStateField.VITALS.wireName(), vitals(snapshot.player()));
    state.add(CompanionStateField.HELD_ITEM.wireName(), heldItem(snapshot.hotbar()));
    state.add(
        CompanionStateField.TARGET.wireName(), StateResponses.describeTarget(snapshot.target()));
    state.add(CompanionStateField.PROFILE.wireName(), StateResponses.describeProfile(profile));
    return state;
  }

  public static JsonObject subscribed(int ratePerSecond, int queueCapacity) {
    JsonObject result = new JsonObject();
    result.addProperty("event", EventName.COMPANION_STATE.wireName());
    result.addProperty("ratePerSecond", ratePerSecond);
    result.addProperty("queueCapacity", queueCapacity);
    return result;
  }

  public static JsonObject unsubscribed() {
    JsonObject result = new JsonObject();
    result.addProperty("event", EventName.COMPANION_STATE.wireName());
    return result;
  }

  private static String dimension(PlayerSnapshot player) {
    if (player == null) {
      return null;
    }

    return player.dimension();
  }

  private static JsonObject vitals(PlayerSnapshot player) {
    if (player == null || player.vitals() == null) {
      return null;
    }

    return StateResponses.describeVitals(player.vitals());
  }

  private static JsonObject heldItem(HotbarSnapshot hotbar) {
    if (hotbar == null) {
      return null;
    }

    return StateResponses.describeItemStack(hotbar.slots().get(hotbar.selectedSlot()));
  }
}
