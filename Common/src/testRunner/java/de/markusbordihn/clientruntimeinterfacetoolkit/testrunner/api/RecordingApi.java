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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingMarkerResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingProvidersResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingSelectResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingStartResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingStopResult;

public final class RecordingApi {

  public static final String COMMAND_MARKER = "recording.marker";
  public static final String COMMAND_PROVIDERS = "recording.providers";
  public static final String COMMAND_SELECT = "recording.select";
  public static final String COMMAND_START = "recording.start";
  public static final String COMMAND_STOP = "recording.stop";

  private final GameClient client;

  RecordingApi(GameClient client) {
    this.client = client;
  }

  public RecordingMarkerResult marker(Parameters parameters) {
    return RecordingMarkerResult.from(this.client.run(COMMAND_MARKER, parameters));
  }

  public RecordingProvidersResult providers(Parameters parameters) {
    return RecordingProvidersResult.from(this.client.run(COMMAND_PROVIDERS, parameters));
  }

  public RecordingProvidersResult providers() {
    return this.providers(Parameters.of());
  }

  public RecordingSelectResult select(Parameters parameters) {
    return RecordingSelectResult.from(this.client.run(COMMAND_SELECT, parameters));
  }

  public RecordingStartResult start(Parameters parameters) {
    return RecordingStartResult.from(this.client.run(COMMAND_START, parameters));
  }

  public RecordingStartResult start() {
    return this.start(Parameters.of());
  }

  public RecordingStopResult stop(Parameters parameters) {
    return RecordingStopResult.from(this.client.run(COMMAND_STOP, parameters));
  }

  public RecordingStopResult stop() {
    return this.stop(Parameters.of());
  }
}
