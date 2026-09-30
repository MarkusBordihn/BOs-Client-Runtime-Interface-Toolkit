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
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

// NeoForge has no annotation based game test discovery, so every function is registered here and
// turned into a test instance.
@EventBusSubscriber
public final class ModGameTests {

  private static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
      DeferredRegister.create(BuiltInRegistries.TEST_FUNCTION, Constants.MOD_ID);
  private static final List<DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>>>
      TEST_FUNCTION_HOLDERS = new ArrayList<>();
  private static final int MAX_TICKS = 100;
  private static final Identifier STRUCTURE_3X3X3 =
      Identifier.fromNamespaceAndPath(Constants.MOD_ID, "gametest.3x3x3");

  private static final SmokeTest SMOKE_TESTS = new SmokeTest();

  static {
    register("mod_registered", SMOKE_TESTS::testModRegistered);
    register("server_level_available", SMOKE_TESTS::testServerLevelAvailable);
    register("loader_constants_resolved", SMOKE_TESTS::testLoaderConstantsResolved);
    register("web_socket_codec_available", SMOKE_TESTS::testWebSocketCodecAvailable);
    register("message_codec_round_trip", SMOKE_TESTS::testMessageCodecRoundTrip);
    register("contract_resource_is_readable_from_the_mod_jar", SMOKE_TESTS::testContractResourceIsReadableFromTheModJar);
    register("hotbar_reports_the_seeded_items", SMOKE_TESTS::testHotbarReportsTheSeededItems);
    register("hotbar_response_carries_the_seeded_items", SMOKE_TESTS::testHotbarResponseCarriesTheSeededItems);
    register("every_format_encodes_inside_the_game_runtime", SMOKE_TESTS::testEveryFormatEncodesInsideTheGameRuntime);
    register("auto_follows_the_transport_budget", SMOKE_TESTS::testAutoFollowsTheTransportBudget);
    register("auto_never_costs_more_than_the_png", SMOKE_TESTS::testAutoNeverCostsMoreThanThePng);
    register("unavailable_formats_stay_unavailable", SMOKE_TESTS::testUnavailableFormatsStayUnavailable);
    register("binary_frame_carries_the_encoded_image", SMOKE_TESTS::testBinaryFrameCarriesTheEncodedImage);
    register("listed_player_is_granted_on_this_server", SMOKE_TESTS::testListedPlayerIsGrantedOnThisServer);
    register("world_setup_off_omits_the_setup_capability", SMOKE_TESTS::testWorldSetupOffOmitsTheSetupCapability);
    register("unlisted_player_is_granted_nothing", SMOKE_TESTS::testUnlistedPlayerIsGrantedNothing);
    register("revoked_grant_denies_the_next_request", SMOKE_TESTS::testRevokedGrantDeniesTheNextRequest);
    register("world_setup_off_refuses_a_setup_request", SMOKE_TESTS::testWorldSetupOffRefusesASetupRequest);
    register("request_of_a_player_off_this_server_is_refused", SMOKE_TESTS::testRequestOfAPlayerOffThisServerIsRefused);
    register("teleport_beyond_the_world_border_is_refused", SMOKE_TESTS::testTeleportBeyondTheWorldBorderIsRefused);
    register("time_request_from_the_nether_sets_the_overworld_time", SMOKE_TESTS::testTimeRequestFromTheNetherSetsTheOverworldTime);
    register("operator_items_are_refused_to_a_guest", SMOKE_TESTS::testOperatorItemsAreRefusedToAGuest);
  }

  private ModGameTests() {}

  public static void register(IEventBus modEventBus) {
    if (FMLEnvironment.isProduction()) {
      return;
    }

    TEST_FUNCTIONS.register(modEventBus);
  }

  private static void register(String name, Consumer<GameTestHelper> testFunction) {
    TEST_FUNCTION_HOLDERS.add(TEST_FUNCTIONS.register(name, () -> testFunction));
  }

  @SubscribeEvent
  public static void registerGameTests(RegisterGameTestsEvent event) {
    Holder<TestEnvironmentDefinition<?>> environment =
        event.registerEnvironment(
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "default"),
            new TestEnvironmentDefinition.AllOf(List.of()));

    for (DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> testFunction :
        TEST_FUNCTION_HOLDERS) {
      event.registerTest(
          testFunction.getId(),
          new FunctionGameTestInstance(
              testFunction.getKey(),
              new TestData<>(environment, STRUCTURE_3X3X3, MAX_TICKS, 0, true)));
    }
  }
}
