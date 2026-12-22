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

package de.markusbordihn.clientruntimeinterfacetoolkit.coop;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ResponseField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopBlockBreakAnswer;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopChangeAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopDataAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopEntityAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopEntityClearAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameRulesAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGrantState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopSceneResetAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopWeatherAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ServerPlayerSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.StateResponses;

public final class CoopResponses {

  public static final String FIELD_APPLIED = "applied";
  public static final String FIELD_UUID = "uuid";
  public static final String FIELD_FROM = "from";
  public static final String FIELD_TO = "to";
  public static final String FIELD_PREVIOUS_GAME_RULES = "previousGameRules";
  public static final String FIELD_PREVIOUS_DAY_TIME = "previousDayTime";
  public static final String FIELD_RESULT = "result";
  public static final String FIELD_FEEDBACK = "feedback";
  public static final String FIELD_CHANGED = "changed";
  public static final String FIELD_SCORE = "score";
  public static final String FIELD_PREVIOUS_WEATHER = "previousWeather";
  public static final String FIELD_REMOVED = "removed";
  public static final String FIELD_REMOVED_ITEMS = "removedItems";
  public static final String FIELD_BLOCK = "block";
  public static final String FIELD_BREAKABLE = "breakable";
  public static final String FIELD_REASON = "reason";

  private CoopResponses() {}

  private static JsonObject applied(long gameTick) {
    JsonObject result = new JsonObject();
    result.addProperty(FIELD_APPLIED, true);
    result.addProperty(ResponseField.GAME_TICK.wireName(), gameTick);
    return result;
  }

  public static JsonObject applied(CoopAcknowledgement acknowledgement) {
    return applied(acknowledgement.gameTick());
  }

  public static JsonObject spawned(CoopEntityAcknowledgement acknowledgement) {
    JsonObject result = applied(acknowledgement.gameTick());
    result.addProperty(FIELD_UUID, acknowledgement.entity().toString());
    return result;
  }

  public static JsonObject structureBox(CoopStructureAcknowledgement acknowledgement) {
    JsonObject result = applied(acknowledgement.gameTick());
    result.add(FIELD_FROM, StateResponses.describeBlockPosition(acknowledgement.from()));
    result.add(FIELD_TO, StateResponses.describeBlockPosition(acknowledgement.to()));
    return result;
  }

  public static JsonObject gameRules(CoopGameRulesAcknowledgement acknowledgement) {
    JsonObject previousGameRules = new JsonObject();
    acknowledgement
        .previousGameRules()
        .forEach((name, value) -> previousGameRules.add(name, gameRuleValueOf(value)));

    JsonObject result = applied(acknowledgement.gameTick());
    result.add(FIELD_PREVIOUS_GAME_RULES, previousGameRules);
    return result;
  }

  public static JsonObject time(CoopTimeAcknowledgement acknowledgement) {
    JsonObject result = applied(acknowledgement.gameTick());
    result.addProperty(FIELD_PREVIOUS_DAY_TIME, acknowledgement.previousDayTime());
    return result;
  }

  public static JsonObject data(CoopDataAcknowledgement acknowledgement) {
    JsonObject result = applied(acknowledgement.gameTick());
    result.addProperty(FIELD_RESULT, acknowledgement.result());
    result.addProperty(FIELD_FEEDBACK, acknowledgement.feedback());
    return result;
  }

  public static JsonObject changed(CoopChangeAcknowledgement acknowledgement) {
    JsonObject result = applied(acknowledgement.gameTick());
    result.addProperty(FIELD_CHANGED, acknowledgement.changed());
    return result;
  }

  public static JsonObject score(CoopScoreAcknowledgement acknowledgement) {
    JsonObject result = applied(acknowledgement.gameTick());
    result.addProperty(FIELD_SCORE, acknowledgement.score());
    return result;
  }

  public static JsonObject weather(CoopWeatherAcknowledgement acknowledgement) {
    JsonObject result = applied(acknowledgement.gameTick());
    result.addProperty(FIELD_PREVIOUS_WEATHER, acknowledgement.previousWeather().wireName());
    return result;
  }

  public static JsonObject entityClear(CoopEntityClearAcknowledgement acknowledgement) {
    JsonObject result = applied(acknowledgement.gameTick());
    result.addProperty(FIELD_REMOVED, acknowledgement.removed());
    return result;
  }

  public static JsonObject sceneReset(CoopSceneResetAcknowledgement acknowledgement) {
    JsonObject result = applied(acknowledgement.gameTick());
    result.addProperty(FIELD_REMOVED, acknowledgement.removedEntities());
    result.addProperty(FIELD_REMOVED_ITEMS, acknowledgement.removedItems());
    return result;
  }

  private static JsonPrimitive gameRuleValueOf(String value) {
    if (value.equals("true") || value.equals("false")) {
      return new JsonPrimitive(Boolean.parseBoolean(value));
    }

    try {
      return new JsonPrimitive(Long.parseLong(value));
    } catch (NumberFormatException e) {
      return new JsonPrimitive(value);
    }
  }

  public static JsonObject blockBreak(CoopBlockBreakAnswer answer) {
    JsonObject result = new JsonObject();
    result.addProperty(FIELD_BLOCK, answer.block());
    result.addProperty(FIELD_BREAKABLE, answer.breakable());
    if (answer.refusal() != null) {
      result.addProperty(FIELD_REASON, answer.refusal().wireName());
    }

    result.addProperty(ResponseField.GAME_TICK.wireName(), answer.gameTick());
    return result;
  }

  public static JsonObject grantState(CoopGrantState state) {
    JsonArray capabilities = new JsonArray();
    state.capabilities().forEach(capabilities::add);

    JsonObject result = new JsonObject();
    result.addProperty("accepted", state.accepted());
    result.addProperty("granted", state.granted());
    result.addProperty("grantId", state.grantId());
    result.addProperty("grantNumber", state.grantNumber());
    result.add("capabilities", capabilities);
    result.addProperty("revocationReason", state.revocationReason());
    return result;
  }

  public static JsonObject playerState(ServerPlayerSnapshot snapshot) {
    JsonObject position = new JsonObject();
    position.addProperty("x", snapshot.x());
    position.addProperty("y", snapshot.y());
    position.addProperty("z", snapshot.z());

    JsonObject rotation = new JsonObject();
    rotation.addProperty("yaw", snapshot.yaw());
    rotation.addProperty("pitch", snapshot.pitch());

    JsonObject result = new JsonObject();
    result.addProperty("dimension", snapshot.dimension());
    result.add("position", position);
    result.add("rotation", rotation);
    result.addProperty("onGround", snapshot.onGround());
    result.addProperty("health", snapshot.health());
    result.addProperty("foodLevel", snapshot.foodLevel());
    result.addProperty("experienceLevel", snapshot.experienceLevel());
    result.addProperty("gameMode", snapshot.gameMode());
    result.addProperty(ResponseField.GAME_TICK.wireName(), snapshot.gameTick());
    return result;
  }
}
