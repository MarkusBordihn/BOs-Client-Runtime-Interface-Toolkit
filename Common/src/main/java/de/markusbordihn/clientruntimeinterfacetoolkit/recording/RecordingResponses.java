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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingStatus;
import java.util.Collection;

public final class RecordingResponses {

  private RecordingResponses() {}

  public static JsonObject started(
      RecordingStatus status, String runId, Collection<String> providerIds) {
    JsonObject result = status(status);
    result.addProperty("runId", runId);
    result.add("providers", providers(providerIds));

    return result;
  }

  public static JsonObject marked(RecordingStatus status, String label) {
    JsonObject result = status(status);
    result.addProperty("label", label);

    return result;
  }

  public static JsonObject stopped(RecordingStatus status) {
    return status(status);
  }

  private static JsonObject status(RecordingStatus status) {
    JsonObject result = new JsonObject();
    result.addProperty("provider", status.provider());
    result.addProperty("state", status.state().wireName());
    result.addProperty("markers", status.markers());
    result.addProperty("detail", status.detail());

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
