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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CameraAim;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.WalkOutcome;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.GuiResponses;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.StateResponses;
import java.util.List;

public final class ActionResponses {

  private ActionResponses() {}

  public static JsonObject accepted(String actionId, Long executedAtTick, long sequenceAfter) {
    JsonObject result = new JsonObject();
    result.addProperty("actionId", actionId);
    result.addProperty("accepted", true);
    result.addProperty("executedAtTick", executedAtTick);
    result.addProperty("sequenceAfter", sequenceAfter);
    return result;
  }

  public static JsonObject keyAccepted(
      String actionId,
      Long executedAtTick,
      long sequenceAfter,
      String keyName,
      List<String> keySharedWith) {
    JsonObject result = accepted(actionId, executedAtTick, sequenceAfter);
    result.addProperty("key", keyName);
    JsonArray sharedWith = new JsonArray();
    keySharedWith.forEach(sharedWith::add);
    result.add("keySharedWith", sharedWith);
    return result;
  }

  public static JsonObject cameraAccepted(
      String actionId, Long executedAtTick, long sequenceAfter, CameraAim aim) {
    JsonObject result = accepted(actionId, executedAtTick, sequenceAfter);
    result.add("eye", StateResponses.describePosition(aim.eye()));
    result.addProperty("yaw", aim.yawDegrees());
    result.addProperty("pitch", aim.pitchDegrees());
    return result;
  }

  public static JsonObject walkAccepted(
      String actionId, Long executedAtTick, long sequenceAfter, WalkOutcome.Arrived arrival) {
    JsonObject result = accepted(actionId, executedAtTick, sequenceAfter);
    result.add("position", StateResponses.describePosition(arrival.position()));
    result.addProperty("ticks", arrival.ticks());
    return result;
  }

  public static JsonObject guiAccepted(
      String actionId,
      Long executedAtTick,
      long sequenceAfter,
      GuiTarget target,
      ScreenSnapshot screenAfter) {
    JsonObject result = accepted(actionId, executedAtTick, sequenceAfter);
    result.add("target", GuiResponses.describeTarget(target));
    result.add("screenAfter", StateResponses.describeScreen(screenAfter));
    return result;
  }
}
