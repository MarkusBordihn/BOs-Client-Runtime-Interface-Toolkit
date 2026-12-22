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

import de.markusbordihn.clientruntimeinterfacetoolkit.gametest.CooperationTestHelper;
import net.minecraft.gametest.framework.GameTestHelper;

@SuppressWarnings("unused")
public class CooperationTest {

  public void testListedPlayerIsGrantedOnThisServer(GameTestHelper helper) {
    CooperationTestHelper.listedPlayerIsGrantedOnThisServer(helper);
  }

  public void testWorldSetupOffOmitsTheSetupCapability(GameTestHelper helper) {
    CooperationTestHelper.worldSetupOffOmitsTheSetupCapability(helper);
  }

  public void testUnlistedPlayerIsGrantedNothing(GameTestHelper helper) {
    CooperationTestHelper.unlistedPlayerIsGrantedNothing(helper);
  }

  public void testRevokedGrantDeniesTheNextRequest(GameTestHelper helper) {
    CooperationTestHelper.revokedGrantDeniesTheNextRequest(helper);
  }

  public void testWorldSetupOffRefusesASetupRequest(GameTestHelper helper) {
    CooperationTestHelper.worldSetupOffRefusesASetupRequest(helper);
  }

  public void testRequestOfAPlayerOffThisServerIsRefused(GameTestHelper helper) {
    CooperationTestHelper.requestOfAPlayerOffThisServerIsRefused(helper);
  }

  public void testTeleportBeyondTheWorldBorderIsRefused(GameTestHelper helper) {
    CooperationTestHelper.teleportBeyondTheWorldBorderIsRefused(helper);
  }

  public void testTeleportInsideTheWorldBorderMovesThePlayer(GameTestHelper helper) {
    CooperationTestHelper.teleportInsideTheWorldBorderMovesThePlayer(helper);
  }

  public void testPlayerStateReportsWhatTheServerKnows(GameTestHelper helper) {
    CooperationTestHelper.playerStateReportsWhatTheServerKnows(helper);
  }

  public void testBlockBreakCheckNamesWhatKeepsABlock(GameTestHelper helper) {
    CooperationTestHelper.blockBreakCheckNamesWhatKeepsABlock(helper);
  }

  public void testUnknownItemIsRefused(GameTestHelper helper) {
    CooperationTestHelper.unknownItemIsRefused(helper);
  }

  public void testTimeRequestFromTheNetherSetsTheOverworldTime(GameTestHelper helper) {
    CooperationTestHelper.timeRequestFromTheNetherSetsTheOverworldTime(helper);
  }

  public void testTimeRequestBeyondADayKeepsTheDayCount(GameTestHelper helper) {
    CooperationTestHelper.timeRequestBeyondADayKeepsTheDayCount(helper);
  }

  public void testGameRulesApplyAndReportThePreviousValues(GameTestHelper helper) {
    CooperationTestHelper.gameRulesApplyAndReportThePreviousValues(helper);
  }

  public void testInvalidGameRuleRefusesTheWholeRequest(GameTestHelper helper) {
    CooperationTestHelper.invalidGameRuleRefusesTheWholeRequest(helper);
  }

  public void testGameModeRequestSwitchesThePlayer(GameTestHelper helper) {
    CooperationTestHelper.gameModeRequestSwitchesThePlayer(helper);
  }

  public void testDifficultyRequestSetsTheServerDifficulty(GameTestHelper helper) {
    CooperationTestHelper.difficultyRequestSetsTheServerDifficulty(helper);
  }

  public void testDataCommandReportsResultAndFeedbackToAnOperator(GameTestHelper helper) {
    CooperationTestHelper.dataCommandReportsResultAndFeedbackToAnOperator(helper);
  }

  public void testDataCommandIsRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.dataCommandIsRefusedToAGuest(helper);
  }

  public void testOperatorItemsAreRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.operatorItemsAreRefusedToAGuest(helper);
  }

  public void testItemComponentsAreRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.itemComponentsAreRefusedToAGuest(helper);
  }

  public void testGiveIntoASlotReplacesItsStack(GameTestHelper helper) {
    CooperationTestHelper.giveIntoASlotReplacesItsStack(helper);
  }

  public void testInventoryClearEmptiesEverySlot(GameTestHelper helper) {
    CooperationTestHelper.inventoryClearEmptiesEverySlot(helper);
  }

  public void testOnlySpawnedFixturesCanBeRemoved(GameTestHelper helper) {
    CooperationTestHelper.onlySpawnedFixturesCanBeRemoved(helper);
  }

  public void testPlayersAndUnknownEntityTypesAreNotSpawned(GameTestHelper helper) {
    CooperationTestHelper.playersAndUnknownEntityTypesAreNotSpawned(helper);
  }

  public void testEntityNbtAndRotationApplyForAnOperator(GameTestHelper helper) {
    CooperationTestHelper.entityNbtAndRotationApplyForAnOperator(helper);
  }

  public void testEntityNbtIsRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.entityNbtIsRefusedToAGuest(helper);
  }

  public void testRidersUuidAndMalformedEntityNbtAreRefused(GameTestHelper helper) {
    CooperationTestHelper.ridersUuidAndMalformedEntityNbtAreRefused(helper);
  }

  public void testStructureIsPlacedByIdAndUnknownOnesAreRefused(GameTestHelper helper) {
    CooperationTestHelper.structureIsPlacedByIdAndUnknownOnesAreRefused(helper);
  }

  public void testUnloadedAreaIsLoadedUpToTheChunkLimit(GameTestHelper helper) {
    CooperationTestHelper.unloadedAreaIsLoadedUpToTheChunkLimit(helper);
  }

  public void testFillRemovesTheCropsItDropped(GameTestHelper helper) {
    CooperationTestHelper.fillRemovesTheCropsItDropped(helper);
  }

  public void testStructureRemovesLeftoverEntitiesButKeepsFixtures(GameTestHelper helper) {
    CooperationTestHelper.structureRemovesLeftoverEntitiesButKeepsFixtures(helper);
  }

  public void testStructureSaveIsRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.structureSaveIsRefusedToAGuest(helper);
  }

  public void testScoreboardObjectiveIsShownAndScored(GameTestHelper helper) {
    CooperationTestHelper.scoreboardObjectiveIsShownAndScored(helper);
  }

  public void testScoreboardTeamIsJoinedAndLeft(GameTestHelper helper) {
    CooperationTestHelper.scoreboardTeamIsJoinedAndLeft(helper);
  }

  public void testWeatherRequestSetsAndReportsThePreviousWeather(GameTestHelper helper) {
    CooperationTestHelper.weatherRequestSetsAndReportsThePreviousWeather(helper);
  }

  public void testEntityClearRemovesOnlyTheGivenTypeNearby(GameTestHelper helper) {
    CooperationTestHelper.entityClearRemovesOnlyTheGivenTypeNearby(helper);
  }

  public void testEntityClearIsRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.entityClearIsRefusedToAGuest(helper);
  }

  public void testSceneResetClearsTheSceneAndRestoresThePlayer(GameTestHelper helper) {
    CooperationTestHelper.sceneResetClearsTheSceneAndRestoresThePlayer(helper);
  }

  public void testSceneResetIsRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.sceneResetIsRefusedToAGuest(helper);
  }

  public void testCommandRunsSilentlyAndReportsItsResult(GameTestHelper helper) {
    CooperationTestHelper.commandRunsSilentlyAndReportsItsResult(helper);
  }

  public void testCommandRunsWithTheGuestsOwnRights(GameTestHelper helper) {
    CooperationTestHelper.commandRunsWithTheGuestsOwnRights(helper);
  }
}
