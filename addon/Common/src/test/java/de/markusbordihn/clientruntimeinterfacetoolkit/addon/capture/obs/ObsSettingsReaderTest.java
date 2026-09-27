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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs;

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsSettings;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import java.util.Properties;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ObsSettingsReaderTest {

  private static ToolkitConfig config(String... keysAndValues) {
    Properties properties = new Properties();
    for (int i = 0; i < keysAndValues.length; i += 2) {
      properties.setProperty(keysAndValues[i], keysAndValues[i + 1]);
    }

    return new ToolkitConfig(properties);
  }

  @Test
  @DisplayName("Without a URL OBS is not set up")
  void withoutUrlNothingIsSetUp() {
    Assertions.assertNull(ObsSettingsReader.read(ToolkitConfig.DEFAULT));
  }

  @Test
  @DisplayName("A loopback URL is read with scene, marker source and timeout")
  void loopbackUrlIsRead() {
    ObsSettings settings =
        ObsSettingsReader.read(
            config(
                "obs_websocket_url", "ws://127.0.0.1:4455",
                "obs_websocket_password_file", "obs.password",
                "obs_scene", "Scene",
                "obs_marker_text_source", "Marker",
                "obs_request_timeout_ms", "2000"));

    Assertions.assertNotNull(settings);
    Assertions.assertEquals(4455, settings.endpoint().port());
    Assertions.assertEquals("obs.password", settings.passwordFile());
    Assertions.assertEquals("Scene", settings.scene());
    Assertions.assertEquals("Marker", settings.markerTextSource());
    Assertions.assertEquals(2000, settings.requestTimeoutMillis());
  }

  @ParameterizedTest
  @ValueSource(strings = {"ws://192.168.1.20:4455", "http://127.0.0.1:4455", "127.0.0.1"})
  @DisplayName("A remote or malformed URL is refused")
  void remoteOrMalformedUrlIsRefused(String url) {
    Assertions.assertNull(ObsSettingsReader.read(config("obs_websocket_url", url)));
  }

  @Test
  @DisplayName("A password file outside the configuration directory is refused")
  void passwordFileOutsideTheDirectoryIsRefused() {
    Assertions.assertNull(
        ObsSettingsReader.read(
            config(
                "obs_websocket_url", "ws://localhost:4455",
                "obs_websocket_password_file", "../obs.password")));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "abc", "100", "9001", "2.5"})
  @DisplayName("A missing or out-of-range timeout falls back to the default")
  void invalidTimeoutFallsBackToTheDefault(String timeout) {
    Assertions.assertEquals(
        ObsSettings.DEFAULT_REQUEST_TIMEOUT_MILLIS,
        ObsSettingsReader.requestTimeoutMillis(config("obs_request_timeout_ms", timeout)));
  }
}
