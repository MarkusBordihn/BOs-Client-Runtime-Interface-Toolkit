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
package de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture;

import java.util.Objects;

public record ObsSettings(
    ObsEndpoint endpoint,
    String passwordFile,
    String scene,
    String markerTextSource,
    int requestTimeoutMillis) {

  public static final int DEFAULT_REQUEST_TIMEOUT_MILLIS = 5000;
  public static final int MINIMUM_REQUEST_TIMEOUT_MILLIS = 500;
  // Below the core's 10 s recorder answer timeout, so OBS's own reason reaches the caller.
  public static final int MAXIMUM_REQUEST_TIMEOUT_MILLIS = 9000;

  public ObsSettings {
    Objects.requireNonNull(endpoint, "endpoint");
    passwordFile = Objects.requireNonNullElse(passwordFile, "");
    scene = Objects.requireNonNullElse(scene, "");
    markerTextSource = Objects.requireNonNullElse(markerTextSource, "");
  }
}
