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
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

@SuppressWarnings("unused")
public class CooperationTest {

  private static final String TEMPLATE = Constants.MOD_ID_PREFIX + "gametest.3x3x3";

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testListedPlayerIsGrantedOnThisServer(GameTestHelper helper) {
    CooperationTestHelper.listedPlayerIsGrantedOnThisServer(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testWorldSetupOffOmitsTheSetupCapability(GameTestHelper helper) {
    CooperationTestHelper.worldSetupOffOmitsTheSetupCapability(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testUnlistedPlayerIsGrantedNothing(GameTestHelper helper) {
    CooperationTestHelper.unlistedPlayerIsGrantedNothing(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testRevokedGrantDeniesTheNextRequest(GameTestHelper helper) {
    CooperationTestHelper.revokedGrantDeniesTheNextRequest(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testWorldSetupOffRefusesASetupRequest(GameTestHelper helper) {
    CooperationTestHelper.worldSetupOffRefusesASetupRequest(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testRequestOfAPlayerOffThisServerIsRefused(GameTestHelper helper) {
    CooperationTestHelper.requestOfAPlayerOffThisServerIsRefused(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testTeleportBeyondTheWorldBorderIsRefused(GameTestHelper helper) {
    CooperationTestHelper.teleportBeyondTheWorldBorderIsRefused(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testTeleportInsideTheWorldBorderMovesThePlayer(GameTestHelper helper) {
    CooperationTestHelper.teleportInsideTheWorldBorderMovesThePlayer(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testPlayerStateReportsWhatTheServerKnows(GameTestHelper helper) {
    CooperationTestHelper.playerStateReportsWhatTheServerKnows(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testBlockBreakCheckNamesWhatKeepsABlock(GameTestHelper helper) {
    CooperationTestHelper.blockBreakCheckNamesWhatKeepsABlock(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testUnknownItemIsRefused(GameTestHelper helper) {
    CooperationTestHelper.unknownItemIsRefused(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testTimeRequestFromTheNetherSetsTheOverworldTime(GameTestHelper helper) {
    CooperationTestHelper.timeRequestFromTheNetherSetsTheOverworldTime(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testTimeRequestBeyondADayKeepsTheDayCount(GameTestHelper helper) {
    CooperationTestHelper.timeRequestBeyondADayKeepsTheDayCount(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testGameRulesApplyAndReportThePreviousValues(GameTestHelper helper) {
    CooperationTestHelper.gameRulesApplyAndReportThePreviousValues(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testInvalidGameRuleRefusesTheWholeRequest(GameTestHelper helper) {
    CooperationTestHelper.invalidGameRuleRefusesTheWholeRequest(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testGameModeRequestSwitchesThePlayer(GameTestHelper helper) {
    CooperationTestHelper.gameModeRequestSwitchesThePlayer(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testDifficultyRequestSetsTheServerDifficulty(GameTestHelper helper) {
    CooperationTestHelper.difficultyRequestSetsTheServerDifficulty(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testDataCommandReportsResultAndFeedbackToAnOperator(GameTestHelper helper) {
    CooperationTestHelper.dataCommandReportsResultAndFeedbackToAnOperator(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testDataCommandIsRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.dataCommandIsRefusedToAGuest(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testOperatorItemsAreRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.operatorItemsAreRefusedToAGuest(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testItemComponentsAreRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.itemComponentsAreRefusedToAGuest(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testGiveIntoASlotReplacesItsStack(GameTestHelper helper) {
    CooperationTestHelper.giveIntoASlotReplacesItsStack(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testInventoryClearEmptiesEverySlot(GameTestHelper helper) {
    CooperationTestHelper.inventoryClearEmptiesEverySlot(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testOnlySpawnedFixturesCanBeRemoved(GameTestHelper helper) {
    CooperationTestHelper.onlySpawnedFixturesCanBeRemoved(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testPlayersAndUnknownEntityTypesAreNotSpawned(GameTestHelper helper) {
    CooperationTestHelper.playersAndUnknownEntityTypesAreNotSpawned(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testEntityNbtAndRotationApplyForAnOperator(GameTestHelper helper) {
    CooperationTestHelper.entityNbtAndRotationApplyForAnOperator(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testEntityNbtIsRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.entityNbtIsRefusedToAGuest(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testRidersUuidAndMalformedEntityNbtAreRefused(GameTestHelper helper) {
    CooperationTestHelper.ridersUuidAndMalformedEntityNbtAreRefused(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testStructureIsPlacedByIdAndUnknownOnesAreRefused(GameTestHelper helper) {
    CooperationTestHelper.structureIsPlacedByIdAndUnknownOnesAreRefused(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testUnloadedAreaIsLoadedUpToTheChunkLimit(GameTestHelper helper) {
    CooperationTestHelper.unloadedAreaIsLoadedUpToTheChunkLimit(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testFillRemovesTheCropsItDropped(GameTestHelper helper) {
    CooperationTestHelper.fillRemovesTheCropsItDropped(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testStructureRemovesLeftoverEntitiesButKeepsFixtures(GameTestHelper helper) {
    CooperationTestHelper.structureRemovesLeftoverEntitiesButKeepsFixtures(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testStructureSaveIsRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.structureSaveIsRefusedToAGuest(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testScoreboardObjectiveIsShownAndScored(GameTestHelper helper) {
    CooperationTestHelper.scoreboardObjectiveIsShownAndScored(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testScoreboardTeamIsJoinedAndLeft(GameTestHelper helper) {
    CooperationTestHelper.scoreboardTeamIsJoinedAndLeft(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testWeatherRequestSetsAndReportsThePreviousWeather(GameTestHelper helper) {
    CooperationTestHelper.weatherRequestSetsAndReportsThePreviousWeather(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testEntityClearRemovesOnlyTheGivenTypeNearby(GameTestHelper helper) {
    CooperationTestHelper.entityClearRemovesOnlyTheGivenTypeNearby(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testEntityClearIsRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.entityClearIsRefusedToAGuest(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testSceneResetClearsTheSceneAndRestoresThePlayer(GameTestHelper helper) {
    CooperationTestHelper.sceneResetClearsTheSceneAndRestoresThePlayer(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testSceneResetIsRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.sceneResetIsRefusedToAGuest(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testCommandRunsSilentlyAndReportsItsResult(GameTestHelper helper) {
    CooperationTestHelper.commandRunsSilentlyAndReportsItsResult(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = 100)
  public void testCommandRunsWithTheGuestsOwnRights(GameTestHelper helper) {
    CooperationTestHelper.commandRunsWithTheGuestsOwnRights(helper);
  }
}
