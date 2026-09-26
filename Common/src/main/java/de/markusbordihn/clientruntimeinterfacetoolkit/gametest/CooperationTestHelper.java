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

package de.markusbordihn.clientruntimeinterfacetoolkit.gametest;

import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopPayloadCodec;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopProtocol;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopProtocolException;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopServerCoordinator;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.MinecraftCoopServerBridge;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.CooperationConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGrant;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopHello;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopPlayerStateRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequestEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponse;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponseEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestHelper;

public final class CooperationTestHelper {

  private static final String CONTROL = ToolkitCapability.COOP_CONTROL.capability().id();
  private static final String SETUP = ToolkitCapability.WORLD_SETUP.capability().id();
  private static final String PLAYER_STATE =
      ToolkitCapability.STATE_SERVER_PLAYER.capability().id();
  private static final String BLOCK_STATE = ToolkitCapability.STATE_BLOCK.capability().id();
  private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-00000000c00b");
  private static final UUID UNLISTED = UUID.fromString("00000000-0000-0000-0000-00000000dead");
  private static final String PLAYER_NAME = "Tester";

  private CooperationTestHelper() {}

  public static void listedPlayerIsGrantedOnThisServer(GameTestHelper helper) {
    List<CoopMessage> sent = new ArrayList<>();
    CoopServerCoordinator coordinator = coordinator(helper, sent, config(true));

    hello(coordinator, PLAYER);

    GameTestHelpers.assertEquals(
        helper,
        "The server granted the wrong capabilities!",
        List.of(PLAYER_STATE, BLOCK_STATE, CONTROL, SETUP),
        grantOf(helper, sent).capabilities());
    GameTestHelpers.assertTrue(
        helper, "The server kept no grant for the player!", coordinator.hasGrant(PLAYER));

    helper.succeed();
  }

  public static void worldSetupOffOmitsTheSetupCapability(GameTestHelper helper) {
    List<CoopMessage> sent = new ArrayList<>();

    hello(coordinator(helper, sent, config(false)), PLAYER);

    GameTestHelpers.assertEquals(
        helper,
        "The server granted world setup although it is switched off!",
        List.of(PLAYER_STATE, BLOCK_STATE, CONTROL),
        grantOf(helper, sent).capabilities());

    helper.succeed();
  }

  public static void unlistedPlayerIsGrantedNothing(GameTestHelper helper) {
    List<CoopMessage> sent = new ArrayList<>();
    CoopServerCoordinator coordinator = coordinator(helper, sent, config(true));

    hello(coordinator, UNLISTED);

    GameTestHelpers.assertEquals(
        helper, "The server granted an unlisted player!", CoopGrant.NOTHING, grantOf(helper, sent));
    GameTestHelpers.assertFalse(
        helper, "The server kept a grant for an unlisted player!", coordinator.hasGrant(UNLISTED));

    helper.succeed();
  }

  public static void revokedGrantDeniesTheNextRequest(GameTestHelper helper) {
    List<CoopMessage> sent = new ArrayList<>();
    CoopServerCoordinator coordinator = coordinator(helper, sent, config(true));
    hello(coordinator, PLAYER);
    String grantId = grantOf(helper, sent).grantId();

    coordinator.revoke(PLAYER, "The operator withdrew it.");
    request(coordinator, PLAYER, grantId, CoopPlayerStateRequest.INSTANCE);

    assertRefused(helper, sent, ApiErrorCode.UNAUTHORIZED);
    helper.succeed();
  }

  public static void worldSetupOffRefusesASetupRequest(GameTestHelper helper) {
    List<CoopMessage> sent = new ArrayList<>();
    CoopServerCoordinator coordinator = coordinator(helper, sent, config(false));
    hello(coordinator, PLAYER);
    String grantId = grantOf(helper, sent).grantId();
    long dayTime = helper.getLevel().getDayTime();

    request(coordinator, PLAYER, grantId, new CoopTimeRequest(1234L));

    assertRefused(helper, sent, ApiErrorCode.POLICY_DENIED);
    GameTestHelpers.assertEquals(
        helper,
        "A refused request still changed the world!",
        dayTime,
        helper.getLevel().getDayTime());

    helper.succeed();
  }

  public static void requestOfAPlayerOffThisServerIsRefused(GameTestHelper helper) {
    CoopResponse response =
        new MinecraftCoopServerBridge(helper.getLevel().getServer())
            .apply(PLAYER, CoopPlayerStateRequest.INSTANCE);

    GameTestHelpers.assertTrue(
        helper,
        "The server answered a player that is not on it with " + response + "!",
        response instanceof CoopRefusal);
    GameTestHelpers.assertEquals(
        helper,
        "A player off this server is refused with the wrong error code!",
        ApiErrorCode.CAPABILITY_UNAVAILABLE.name(),
        ((CoopRefusal) response).errorCode());

    helper.succeed();
  }

  private static CooperationConfig config(boolean worldSetup) {
    return new CooperationConfig(true, List.of(PLAYER), List.of(), worldSetup, true);
  }

  private static CoopServerCoordinator coordinator(
      GameTestHelper helper, List<CoopMessage> sent, CooperationConfig config) {
    return new CoopServerCoordinator(
        config,
        new MinecraftCoopServerBridge(helper.getLevel().getServer()),
        (player, payload) -> {
          try {
            sent.add(CoopPayloadCodec.decode(payload));
          } catch (CoopProtocolException e) {
            helper.fail("The server sent an unreadable payload: " + e.getMessage());
          }
        });
  }

  private static void hello(CoopServerCoordinator coordinator, UUID player) {
    coordinator.receive(
        player, PLAYER_NAME, CoopPayloadCodec.encode(new CoopHello(CoopProtocol.VERSION)));
  }

  private static void request(
      CoopServerCoordinator coordinator, UUID player, String grantId, CoopRequest request) {
    coordinator.receive(
        player, PLAYER_NAME, CoopPayloadCodec.encode(new CoopRequestEnvelope(grantId, 1, request)));
  }

  private static CoopGrant grantOf(GameTestHelper helper, List<CoopMessage> sent) {
    CoopMessage message = lastMessage(helper, sent);
    GameTestHelpers.assertTrue(
        helper,
        "The server answered a hello with " + message + " instead of a grant!",
        message instanceof CoopGrant);

    return (CoopGrant) message;
  }

  private static void assertRefused(
      GameTestHelper helper, List<CoopMessage> sent, ApiErrorCode expected) {
    CoopMessage message = lastMessage(helper, sent);
    GameTestHelpers.assertTrue(
        helper,
        "The server answered a request with " + message + " instead of a response!",
        message instanceof CoopResponseEnvelope);

    CoopResponse response = ((CoopResponseEnvelope) message).response();
    GameTestHelpers.assertTrue(
        helper,
        "The server answered a refused request with " + response + "!",
        response instanceof CoopRefusal);
    GameTestHelpers.assertEquals(
        helper,
        "The server refused with the wrong error code!",
        expected.name(),
        ((CoopRefusal) response).errorCode());
  }

  private static CoopMessage lastMessage(GameTestHelper helper, List<CoopMessage> sent) {
    GameTestHelpers.assertFalse(helper, "The server answered nothing!", sent.isEmpty());

    return sent.get(sent.size() - 1);
  }
}
