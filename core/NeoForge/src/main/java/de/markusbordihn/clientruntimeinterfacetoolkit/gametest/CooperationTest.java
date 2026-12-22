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
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@SuppressWarnings("unused")
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class CooperationTest {

  private static final String TEMPLATE = "gametest.3x3x3";

  @GameTest(template = TEMPLATE)
  public void testListedPlayerIsGrantedOnThisServer(GameTestHelper helper) {
    CooperationTestHelper.listedPlayerIsGrantedOnThisServer(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testWorldSetupOffOmitsTheSetupCapability(GameTestHelper helper) {
    CooperationTestHelper.worldSetupOffOmitsTheSetupCapability(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testUnlistedPlayerIsGrantedNothing(GameTestHelper helper) {
    CooperationTestHelper.unlistedPlayerIsGrantedNothing(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testRevokedGrantDeniesTheNextRequest(GameTestHelper helper) {
    CooperationTestHelper.revokedGrantDeniesTheNextRequest(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testWorldSetupOffRefusesASetupRequest(GameTestHelper helper) {
    CooperationTestHelper.worldSetupOffRefusesASetupRequest(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testRequestOfAPlayerOffThisServerIsRefused(GameTestHelper helper) {
    CooperationTestHelper.requestOfAPlayerOffThisServerIsRefused(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testTeleportBeyondTheWorldBorderIsRefused(GameTestHelper helper) {
    CooperationTestHelper.teleportBeyondTheWorldBorderIsRefused(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testTeleportInsideTheWorldBorderMovesThePlayer(GameTestHelper helper) {
    CooperationTestHelper.teleportInsideTheWorldBorderMovesThePlayer(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testPlayerStateReportsWhatTheServerKnows(GameTestHelper helper) {
    CooperationTestHelper.playerStateReportsWhatTheServerKnows(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testBlockBreakCheckNamesWhatKeepsABlock(GameTestHelper helper) {
    CooperationTestHelper.blockBreakCheckNamesWhatKeepsABlock(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testUnknownItemIsRefused(GameTestHelper helper) {
    CooperationTestHelper.unknownItemIsRefused(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testTimeRequestFromTheNetherSetsTheOverworldTime(GameTestHelper helper) {
    CooperationTestHelper.timeRequestFromTheNetherSetsTheOverworldTime(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testTimeRequestBeyondADayKeepsTheDayCount(GameTestHelper helper) {
    CooperationTestHelper.timeRequestBeyondADayKeepsTheDayCount(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testGameRulesApplyAndReportThePreviousValues(GameTestHelper helper) {
    CooperationTestHelper.gameRulesApplyAndReportThePreviousValues(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testInvalidGameRuleRefusesTheWholeRequest(GameTestHelper helper) {
    CooperationTestHelper.invalidGameRuleRefusesTheWholeRequest(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testGameModeRequestSwitchesThePlayer(GameTestHelper helper) {
    CooperationTestHelper.gameModeRequestSwitchesThePlayer(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testDifficultyRequestSetsTheServerDifficulty(GameTestHelper helper) {
    CooperationTestHelper.difficultyRequestSetsTheServerDifficulty(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testDataCommandReportsResultAndFeedbackToAnOperator(GameTestHelper helper) {
    CooperationTestHelper.dataCommandReportsResultAndFeedbackToAnOperator(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testDataCommandIsRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.dataCommandIsRefusedToAGuest(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testOperatorItemsAreRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.operatorItemsAreRefusedToAGuest(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testItemComponentsAreRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.itemComponentsAreRefusedToAGuest(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testGiveIntoASlotReplacesItsStack(GameTestHelper helper) {
    CooperationTestHelper.giveIntoASlotReplacesItsStack(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testInventoryClearEmptiesEverySlot(GameTestHelper helper) {
    CooperationTestHelper.inventoryClearEmptiesEverySlot(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testOnlySpawnedFixturesCanBeRemoved(GameTestHelper helper) {
    CooperationTestHelper.onlySpawnedFixturesCanBeRemoved(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testPlayersAndUnknownEntityTypesAreNotSpawned(GameTestHelper helper) {
    CooperationTestHelper.playersAndUnknownEntityTypesAreNotSpawned(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testEntityNbtAndRotationApplyForAnOperator(GameTestHelper helper) {
    CooperationTestHelper.entityNbtAndRotationApplyForAnOperator(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testEntityNbtIsRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.entityNbtIsRefusedToAGuest(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testRidersUuidAndMalformedEntityNbtAreRefused(GameTestHelper helper) {
    CooperationTestHelper.ridersUuidAndMalformedEntityNbtAreRefused(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testStructureIsPlacedByIdAndUnknownOnesAreRefused(GameTestHelper helper) {
    CooperationTestHelper.structureIsPlacedByIdAndUnknownOnesAreRefused(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testUnloadedAreaIsLoadedUpToTheChunkLimit(GameTestHelper helper) {
    CooperationTestHelper.unloadedAreaIsLoadedUpToTheChunkLimit(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testFillRemovesTheCropsItDropped(GameTestHelper helper) {
    CooperationTestHelper.fillRemovesTheCropsItDropped(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testStructureRemovesLeftoverEntitiesButKeepsFixtures(GameTestHelper helper) {
    CooperationTestHelper.structureRemovesLeftoverEntitiesButKeepsFixtures(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testStructureSaveIsRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.structureSaveIsRefusedToAGuest(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testScoreboardObjectiveIsShownAndScored(GameTestHelper helper) {
    CooperationTestHelper.scoreboardObjectiveIsShownAndScored(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testScoreboardTeamIsJoinedAndLeft(GameTestHelper helper) {
    CooperationTestHelper.scoreboardTeamIsJoinedAndLeft(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testWeatherRequestSetsAndReportsThePreviousWeather(GameTestHelper helper) {
    CooperationTestHelper.weatherRequestSetsAndReportsThePreviousWeather(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testEntityClearRemovesOnlyTheGivenTypeNearby(GameTestHelper helper) {
    CooperationTestHelper.entityClearRemovesOnlyTheGivenTypeNearby(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testEntityClearIsRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.entityClearIsRefusedToAGuest(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testSceneResetClearsTheSceneAndRestoresThePlayer(GameTestHelper helper) {
    CooperationTestHelper.sceneResetClearsTheSceneAndRestoresThePlayer(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testSceneResetIsRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.sceneResetIsRefusedToAGuest(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testCommandRunsSilentlyAndReportsItsResult(GameTestHelper helper) {
    CooperationTestHelper.commandRunsSilentlyAndReportsItsResult(helper);
  }

  @GameTest(template = TEMPLATE)
  public void testCommandRunsWithTheGuestsOwnRights(GameTestHelper helper) {
    CooperationTestHelper.commandRunsWithTheGuestsOwnRights(helper);
  }
}
