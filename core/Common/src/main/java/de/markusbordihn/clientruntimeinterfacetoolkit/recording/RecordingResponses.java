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

package de.markusbordihn.clientruntimeinterfacetoolkit.recording;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.RecordingStatusField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingDisplay;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingDisplayMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingStatus;
import java.util.Collection;
import java.util.List;

public final class RecordingResponses {

  private RecordingResponses() {}

  public static JsonObject started(
      RecordingStatus status,
      RecordingDisplay display,
      String runId,
      Collection<String> providerIds) {
    JsonObject result = status(status);
    result.addProperty("runId", runId);
    result.add("providers", providers(providerIds));
    result.addProperty("preset", display.preset().wireName());
    RecordingDisplayMode displayMode = display.mode();
    result.addProperty("displayMode", displayMode == null ? null : displayMode.wireName());

    return result;
  }

  public static JsonObject marked(RecordingStatus status, String label) {
    JsonObject result = status(status);
    result.addProperty("label", label);
    result.addProperty("timecode", status.timecode());

    return result;
  }

  public static JsonObject stopped(RecordingStatus status) {
    JsonObject result = status(status);
    result.addProperty("outputPath", status.outputPath());

    return result;
  }

  public static JsonObject selected(RecordingStatus status) {
    return status(status);
  }

  public static JsonObject providers(
      List<RecordingStatus> statuses, String selectedProviderId, String builtInProviderId) {
    JsonArray described = new JsonArray();
    for (RecordingStatus status : statuses) {
      described.add(status(status));
    }

    JsonObject result = new JsonObject();
    result.add("providers", described);
    result.addProperty("selected", selectedProviderId);
    result.addProperty("builtIn", builtInProviderId);

    return result;
  }

  public static JsonObject stateChanged(RecordingStatus status) {
    return status(status);
  }

  private static JsonObject status(RecordingStatus status) {
    JsonObject result = new JsonObject();
    result.addProperty(RecordingStatusField.PROVIDER.wireName(), status.provider());
    result.addProperty(RecordingStatusField.STATE.wireName(), status.state().wireName());
    result.addProperty(RecordingStatusField.MARKERS.wireName(), status.markers());
    result.addProperty(RecordingStatusField.DETAIL.wireName(), status.detail());

    return result;
  }

  private static JsonArray providers(Collection<String> providerIds) {
    JsonArray providers = new JsonArray();
    for (String providerId : providerIds) {
      providers.add(providerId);
    }

    return providers;
  }
}
