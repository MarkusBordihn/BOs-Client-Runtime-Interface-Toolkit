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

package de.markusbordihn.clientruntimeinterfacetoolkit.verification;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ResponseField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunCheckpoint;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;

public final class RunResponses {

  private RunResponses() {}

  public static JsonObject begun(RunDescriptor descriptor) {
    JsonObject result = new JsonObject();
    result.addProperty("runId", descriptor.runId());
    result.addProperty("name", descriptor.name());
    result.add("tags", tags(descriptor));
    result.addProperty("startedAt", descriptor.startedAt().toString());

    return result;
  }

  public static JsonObject checkpoint(RunDescriptor descriptor, RunCheckpoint checkpoint) {
    JsonObject result = new JsonObject();
    result.addProperty("runId", descriptor.runId());
    result.addProperty("name", checkpoint.name());
    result.addProperty(ResponseField.SEQUENCE.wireName(), checkpoint.sequence());
    result.addProperty(ResponseField.GAME_TICK.wireName(), checkpoint.gameTick());
    if (checkpoint.screenshotFile() != null) {
      result.addProperty("screenshot", checkpoint.screenshotFile());
    }

    return result;
  }

  public static JsonObject ended(
      RunDescriptor descriptor, RunStatus status, String evidencePath, long durationMillis) {
    JsonObject result = new JsonObject();
    result.addProperty("runId", descriptor.runId());
    result.addProperty("status", status.name());
    result.addProperty("durationMillis", durationMillis);
    if (evidencePath != null) {
      result.addProperty("evidencePath", evidencePath);
    }

    return result;
  }

  private static JsonArray tags(RunDescriptor descriptor) {
    JsonArray tags = new JsonArray();
    for (String tag : descriptor.tags()) {
      tags.add(tag);
    }

    return tags;
  }
}
