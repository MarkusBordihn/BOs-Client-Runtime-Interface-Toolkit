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

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.registries.DeferredRegister;

// Forge does not scan game test annotations, so every function is registered here and paired with
// a data/<mod id>/test_instance entry.
public final class ModGameTests {

  private static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
      DeferredRegister.create(Registries.TEST_FUNCTION, Constants.MOD_ID);

  private static final SmokeTest SMOKE_TESTS = new SmokeTest();

  static {
    register("mod_registered", SMOKE_TESTS::testModRegistered);
    register("server_level_available", SMOKE_TESTS::testServerLevelAvailable);
    register("loader_constants_resolved", SMOKE_TESTS::testLoaderConstantsResolved);
    register("web_socket_codec_available", SMOKE_TESTS::testWebSocketCodecAvailable);
    register("message_codec_round_trip", SMOKE_TESTS::testMessageCodecRoundTrip);
    register(
        "contract_resource_is_readable_from_the_mod_jar",
        SMOKE_TESTS::testContractResourceIsReadableFromTheModJar);
    register("hotbar_reports_the_seeded_items", SMOKE_TESTS::testHotbarReportsTheSeededItems);
    register(
        "hotbar_response_carries_the_seeded_items",
        SMOKE_TESTS::testHotbarResponseCarriesTheSeededItems);
    register(
        "every_format_encodes_inside_the_game_runtime",
        SMOKE_TESTS::testEveryFormatEncodesInsideTheGameRuntime);
    register("auto_follows_the_transport_budget", SMOKE_TESTS::testAutoFollowsTheTransportBudget);
    register("auto_never_costs_more_than_the_png", SMOKE_TESTS::testAutoNeverCostsMoreThanThePng);
    register(
        "unavailable_formats_stay_unavailable", SMOKE_TESTS::testUnavailableFormatsStayUnavailable);
    register(
        "binary_frame_carries_the_encoded_image",
        SMOKE_TESTS::testBinaryFrameCarriesTheEncodedImage);
    register(
        "listed_player_is_granted_on_this_server",
        SMOKE_TESTS::testListedPlayerIsGrantedOnThisServer);
    register(
        "world_setup_off_omits_the_setup_capability",
        SMOKE_TESTS::testWorldSetupOffOmitsTheSetupCapability);
    register("unlisted_player_is_granted_nothing", SMOKE_TESTS::testUnlistedPlayerIsGrantedNothing);
    register(
        "revoked_grant_denies_the_next_request", SMOKE_TESTS::testRevokedGrantDeniesTheNextRequest);
    register(
        "world_setup_off_refuses_a_setup_request",
        SMOKE_TESTS::testWorldSetupOffRefusesASetupRequest);
    register(
        "request_of_a_player_off_this_server_is_refused",
        SMOKE_TESTS::testRequestOfAPlayerOffThisServerIsRefused);
    register(
        "teleport_beyond_the_world_border_is_refused",
        SMOKE_TESTS::testTeleportBeyondTheWorldBorderIsRefused);
    register(
        "time_request_from_the_nether_sets_the_overworld_time",
        SMOKE_TESTS::testTimeRequestFromTheNetherSetsTheOverworldTime);
    register(
        "operator_items_are_refused_to_a_guest", SMOKE_TESTS::testOperatorItemsAreRefusedToAGuest);
  }

  private ModGameTests() {}

  public static void register(BusGroup modBusGroup) {
    if (FMLLoader.isProduction()) {
      return;
    }

    TEST_FUNCTIONS.register(modBusGroup);
  }

  private static void register(String name, Consumer<GameTestHelper> testFunction) {
    TEST_FUNCTIONS.register(name, () -> testFunction);
  }
}
