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

package de.markusbordihn.clientruntimeinterfacetoolkit.wait;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ResponseField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateSection;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.StateResponses;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class WaitResponses {

  private WaitResponses() {}

  public static JsonObject satisfied(
      RuntimeSnapshot snapshot,
      long elapsedMillis,
      List<Integer> matchedIndexes,
      Set<StateSection> include,
      ProfileSnapshot profile) {
    JsonObject result = new JsonObject();
    result.addProperty("satisfied", true);
    result.addProperty(ResponseField.SEQUENCE.wireName(), snapshot.sequence());
    result.addProperty("elapsedMillis", elapsedMillis);
    JsonArray matched = new JsonArray();
    matchedIndexes.forEach(matched::add);
    result.add("matched", matched);
    if (!include.isEmpty()) {
      result.addProperty(ResponseField.CAPTURED_AT.wireName(), snapshot.capturedAt().toString());
      result.add(
          ResponseField.STATE.wireName(), StateResponses.sections(include, snapshot, profile));
      result.add(
          ResponseField.UNAVAILABLE.wireName(),
          StateResponses.unavailableSections(include, snapshot, profile));
    }

    return result;
  }

  public static JsonObject cancelled(int cancelled) {
    JsonObject result = new JsonObject();
    result.addProperty("cancelled", cancelled);

    return result;
  }

  public static ApiError timeout(
      RuntimeSnapshot snapshot, long startedSequence, long elapsedMillis) {
    return ApiError.timeout(
        "No condition matched within "
            + elapsedMillis
            + " ms after sequence "
            + startedSequence
            + ", last state: "
            + summary(snapshot)
            + ".");
  }

  private static String summary(RuntimeSnapshot snapshot) {
    StringBuilder summary = new StringBuilder(96);
    summary.append("sequence ").append(snapshot.sequence());
    summary.append(", screen ");
    if (snapshot.screen().open()) {
      summary.append(snapshot.screen().id());
    } else {
      summary.append(StateCondition.NO_SCREEN);
    }
    summary.append(", world ").append(snapshot.connectionMode().hasWorld());
    if (snapshot.world() != null) {
      summary.append(", dimension ").append(snapshot.world().dimension());
    }
    if (snapshot.playerAvailable()) {
      PositionSnapshot position = snapshot.player().position();
      summary.append(
          String.format(
              Locale.ROOT, ", position %.2f %.2f %.2f", position.x(), position.y(), position.z()));
    }

    return summary.toString();
  }
}
