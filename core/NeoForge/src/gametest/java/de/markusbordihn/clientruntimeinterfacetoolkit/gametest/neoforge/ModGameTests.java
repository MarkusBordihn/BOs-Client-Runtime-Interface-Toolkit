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

package de.markusbordihn.clientruntimeinterfacetoolkit.gametest.neoforge;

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
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

// NeoForge has no annotation based game test discovery, so every function is registered here and
// turned into a test instance. A separate test mod, so consumers of the published jar do not run
// the toolkit's own game tests; its own package, as JPMS refuses a package split between two mods.
@Mod(Constants.MOD_ID + "_gametest")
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
  private static final LoaderRuntimeTest LOADER_RUNTIME_TESTS = new LoaderRuntimeTest();
  private static final LocalStateTest LOCAL_STATE_TESTS = new LocalStateTest();
  private static final CooperationTest COOPERATION_TESTS = new CooperationTest();

  static {
    register("mod_registered", SMOKE_TESTS::testModRegistered);
    register("loader_constants_resolved", LOADER_RUNTIME_TESTS::testLoaderConstantsResolved);
    register("web_socket_codec_available", LOADER_RUNTIME_TESTS::testWebSocketCodecAvailable);
    register(
        "contract_resource_is_readable_from_the_mod_jar",
        LOADER_RUNTIME_TESTS::testContractResourceIsReadableFromTheModJar);
    register("hotbar_reports_the_seeded_items", LOCAL_STATE_TESTS::testHotbarReportsTheSeededItems);
    register(
        "listed_player_is_granted_on_this_server",
        COOPERATION_TESTS::testListedPlayerIsGrantedOnThisServer);
    register(
        "world_setup_off_omits_the_setup_capability",
        COOPERATION_TESTS::testWorldSetupOffOmitsTheSetupCapability);
    register(
        "unlisted_player_is_granted_nothing",
        COOPERATION_TESTS::testUnlistedPlayerIsGrantedNothing);
    register(
        "revoked_grant_denies_the_next_request",
        COOPERATION_TESTS::testRevokedGrantDeniesTheNextRequest);
    register(
        "world_setup_off_refuses_a_setup_request",
        COOPERATION_TESTS::testWorldSetupOffRefusesASetupRequest);
    register(
        "request_of_a_player_off_this_server_is_refused",
        COOPERATION_TESTS::testRequestOfAPlayerOffThisServerIsRefused);
    register(
        "teleport_beyond_the_world_border_is_refused",
        COOPERATION_TESTS::testTeleportBeyondTheWorldBorderIsRefused);
    register(
        "teleport_inside_the_world_border_moves_the_player",
        COOPERATION_TESTS::testTeleportInsideTheWorldBorderMovesThePlayer);
    register(
        "player_state_reports_what_the_server_knows",
        COOPERATION_TESTS::testPlayerStateReportsWhatTheServerKnows);
    register(
        "block_break_check_names_what_keeps_a_block",
        COOPERATION_TESTS::testBlockBreakCheckNamesWhatKeepsABlock);
    register("unknown_item_is_refused", COOPERATION_TESTS::testUnknownItemIsRefused);
    register(
        "time_request_from_the_nether_sets_the_overworld_time",
        COOPERATION_TESTS::testTimeRequestFromTheNetherSetsTheOverworldTime);
    register(
        "time_request_beyond_a_day_keeps_the_day_count",
        COOPERATION_TESTS::testTimeRequestBeyondADayKeepsTheDayCount);
    register(
        "game_rules_apply_and_report_the_previous_values",
        COOPERATION_TESTS::testGameRulesApplyAndReportThePreviousValues);
    register(
        "invalid_game_rule_refuses_the_whole_request",
        COOPERATION_TESTS::testInvalidGameRuleRefusesTheWholeRequest);
    register(
        "game_mode_request_switches_the_player",
        COOPERATION_TESTS::testGameModeRequestSwitchesThePlayer);
    register(
        "difficulty_request_sets_the_server_difficulty",
        COOPERATION_TESTS::testDifficultyRequestSetsTheServerDifficulty);
    register(
        "data_command_reports_result_and_feedback_to_an_operator",
        COOPERATION_TESTS::testDataCommandReportsResultAndFeedbackToAnOperator);
    register(
        "data_command_is_refused_to_a_guest",
        COOPERATION_TESTS::testDataCommandIsRefusedToAGuest);
    register(
        "operator_items_are_refused_to_a_guest",
        COOPERATION_TESTS::testOperatorItemsAreRefusedToAGuest);
    register(
        "item_components_are_refused_to_a_guest",
        COOPERATION_TESTS::testItemComponentsAreRefusedToAGuest);
    register(
        "give_into_a_slot_replaces_its_stack",
        COOPERATION_TESTS::testGiveIntoASlotReplacesItsStack);
    register(
        "inventory_clear_empties_every_slot",
        COOPERATION_TESTS::testInventoryClearEmptiesEverySlot);
    register(
        "only_spawned_fixtures_can_be_removed",
        COOPERATION_TESTS::testOnlySpawnedFixturesCanBeRemoved);
    register(
        "players_and_unknown_entity_types_are_not_spawned",
        COOPERATION_TESTS::testPlayersAndUnknownEntityTypesAreNotSpawned);
    register(
        "entity_nbt_and_rotation_apply_for_an_operator",
        COOPERATION_TESTS::testEntityNbtAndRotationApplyForAnOperator);
    register("entity_nbt_is_refused_to_a_guest", COOPERATION_TESTS::testEntityNbtIsRefusedToAGuest);
    register(
        "riders_uuid_and_malformed_entity_nbt_are_refused",
        COOPERATION_TESTS::testRidersUuidAndMalformedEntityNbtAreRefused);
    register(
        "structure_is_placed_by_id_and_unknown_ones_are_refused",
        COOPERATION_TESTS::testStructureIsPlacedByIdAndUnknownOnesAreRefused);
    register(
        "unloaded_area_is_loaded_up_to_the_chunk_limit",
        COOPERATION_TESTS::testUnloadedAreaIsLoadedUpToTheChunkLimit);
    register(
        "fill_removes_the_crops_it_dropped", COOPERATION_TESTS::testFillRemovesTheCropsItDropped);
    register(
        "structure_removes_leftover_entities_but_keeps_fixtures",
        COOPERATION_TESTS::testStructureRemovesLeftoverEntitiesButKeepsFixtures);
    register(
        "structure_save_is_refused_to_a_guest",
        COOPERATION_TESTS::testStructureSaveIsRefusedToAGuest);
    register(
        "scoreboard_objective_is_shown_and_scored",
        COOPERATION_TESTS::testScoreboardObjectiveIsShownAndScored);
    register(
        "scoreboard_team_is_joined_and_left",
        COOPERATION_TESTS::testScoreboardTeamIsJoinedAndLeft);
    register(
        "weather_request_sets_and_reports_the_previous_weather",
        COOPERATION_TESTS::testWeatherRequestSetsAndReportsThePreviousWeather);
    register(
        "entity_clear_removes_only_the_given_type_nearby",
        COOPERATION_TESTS::testEntityClearRemovesOnlyTheGivenTypeNearby);
    register(
        "entity_clear_is_refused_to_a_guest",
        COOPERATION_TESTS::testEntityClearIsRefusedToAGuest);
    register(
        "scene_reset_clears_the_scene_and_restores_the_player",
        COOPERATION_TESTS::testSceneResetClearsTheSceneAndRestoresThePlayer);
    register(
        "scene_reset_is_refused_to_a_guest",
        COOPERATION_TESTS::testSceneResetIsRefusedToAGuest);
    register(
        "command_runs_silently_and_reports_its_result",
        COOPERATION_TESTS::testCommandRunsSilentlyAndReportsItsResult);
    register(
        "command_runs_with_the_guests_own_rights",
        COOPERATION_TESTS::testCommandRunsWithTheGuestsOwnRights);
  }

  public ModGameTests(IEventBus modEventBus) {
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
