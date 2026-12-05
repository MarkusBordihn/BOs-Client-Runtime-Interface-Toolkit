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

package de.markusbordihn.clientruntimeinterfacetoolkit.paper;

import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopPayloadCodec;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopProtocol;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopProtocolException;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopServerBridge;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopServerCoordinator;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGrant;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopHello;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CooperationGrantTest {

  private static final UUID PLAYER = UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");
  private static final String CONFIG =
      """
      cooperation_enabled: true
      cooperation_allowed_players:
        - Steve
      """;
  private static final CoopServerBridge ONLINE_BRIDGE =
      new CoopServerBridge() {
        @Override
        public boolean onlineMode() {
          return true;
        }

        @Override
        public boolean isHost(UUID player) {
          return false;
        }

        @Override
        public CoopResponse apply(UUID player, CoopRequest request) {
          return new CoopRefusal(ApiErrorCode.CAPABILITY_UNAVAILABLE.name(), "unused");
        }
      };

  private final List<byte[]> framedPayloads = new ArrayList<>();

  private CoopGrant grantAfterHelloOf(String playerName)
      throws InvalidConfigurationException, CoopProtocolException {
    YamlConfiguration configuration = new YamlConfiguration();
    configuration.loadFromString(CONFIG);
    CoopServerCoordinator coordinator =
        new CoopServerCoordinator(
            CooperationConfigReader.read(configuration),
            ONLINE_BRIDGE,
            (player, payload) -> this.framedPayloads.add(CoopPayloadFraming.frame(payload)));

    byte[] framedHello =
        CoopPayloadFraming.frame(CoopPayloadCodec.encode(new CoopHello(CoopProtocol.VERSION)));
    coordinator.receive(PLAYER, playerName, CoopPayloadFraming.unframe(framedHello));

    Assertions.assertEquals(1, this.framedPayloads.size());
    return Assertions.assertInstanceOf(
        CoopGrant.class,
        CoopPayloadCodec.decode(CoopPayloadFraming.unframe(this.framedPayloads.get(0))));
  }

  @Test
  @DisplayName("A listed player is granted control but no world setup")
  void listedPlayerIsGrantedControl() throws Exception {
    CoopGrant grant = this.grantAfterHelloOf("steve");

    Assertions.assertTrue(
        grant.capabilities().contains(ToolkitCapability.COOP_CONTROL.capability().id()));
    Assertions.assertFalse(
        grant.capabilities().contains(ToolkitCapability.WORLD_SETUP.capability().id()));
  }

  @Test
  @DisplayName("A player missing from the list is granted nothing")
  void unlistedPlayerIsGrantedNothing() throws Exception {
    Assertions.assertFalse(this.grantAfterHelloOf("Alex").grantsAnything());
  }
}
