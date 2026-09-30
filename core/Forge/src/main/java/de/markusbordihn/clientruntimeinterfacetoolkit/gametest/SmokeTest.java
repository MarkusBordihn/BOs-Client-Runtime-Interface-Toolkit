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
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;

@SuppressWarnings("unused")
@GameTestHolder(Constants.MOD_ID)
public class SmokeTest {

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testModRegistered(GameTestHelper helper) {
    GameTestHelpers.assertTrue(
        helper,
        "Mod " + Constants.MOD_ID + " is not available!",
        ModList.get().isLoaded(Constants.MOD_ID));
    helper.succeed();
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testServerLevelAvailable(GameTestHelper helper) {
    SmokeTestHelper.serverLevelAvailable(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testLoaderConstantsResolved(GameTestHelper helper) {
    SmokeTestHelper.loaderConstantsResolved(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testWebSocketCodecAvailable(GameTestHelper helper) {
    SmokeTestHelper.webSocketCodecAvailable(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testMessageCodecRoundTrip(GameTestHelper helper) {
    SmokeTestHelper.messageCodecRoundTrip(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testContractResourceIsReadableFromTheModJar(GameTestHelper helper) {
    ContractTestHelper.contractResourceIsReadableFromTheModJar(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testHotbarReportsTheSeededItems(GameTestHelper helper) {
    LocalStateTestHelper.hotbarReportsTheSeededItems(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testHotbarResponseCarriesTheSeededItems(GameTestHelper helper) {
    LocalStateTestHelper.hotbarResponseCarriesTheSeededItems(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testEveryFormatEncodesInsideTheGameRuntime(GameTestHelper helper) {
    ScreenCaptureTestHelper.everyFormatEncodesInsideTheGameRuntime(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testAutoFollowsTheTransportBudget(GameTestHelper helper) {
    ScreenCaptureTestHelper.autoFollowsTheTransportBudget(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testAutoNeverCostsMoreThanThePng(GameTestHelper helper) {
    ScreenCaptureTestHelper.autoNeverCostsMoreThanThePng(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testUnavailableFormatsStayUnavailable(GameTestHelper helper) {
    ScreenCaptureTestHelper.unavailableFormatsStayUnavailable(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testBinaryFrameCarriesTheEncodedImage(GameTestHelper helper) {
    ScreenCaptureTestHelper.binaryFrameCarriesTheEncodedImage(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testListedPlayerIsGrantedOnThisServer(GameTestHelper helper) {
    CooperationTestHelper.listedPlayerIsGrantedOnThisServer(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testWorldSetupOffOmitsTheSetupCapability(GameTestHelper helper) {
    CooperationTestHelper.worldSetupOffOmitsTheSetupCapability(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testUnlistedPlayerIsGrantedNothing(GameTestHelper helper) {
    CooperationTestHelper.unlistedPlayerIsGrantedNothing(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testRevokedGrantDeniesTheNextRequest(GameTestHelper helper) {
    CooperationTestHelper.revokedGrantDeniesTheNextRequest(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testWorldSetupOffRefusesASetupRequest(GameTestHelper helper) {
    CooperationTestHelper.worldSetupOffRefusesASetupRequest(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testRequestOfAPlayerOffThisServerIsRefused(GameTestHelper helper) {
    CooperationTestHelper.requestOfAPlayerOffThisServerIsRefused(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testTeleportBeyondTheWorldBorderIsRefused(GameTestHelper helper) {
    CooperationTestHelper.teleportBeyondTheWorldBorderIsRefused(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testTimeRequestFromTheNetherSetsTheOverworldTime(GameTestHelper helper) {
    CooperationTestHelper.timeRequestFromTheNetherSetsTheOverworldTime(helper);
  }

  @GameTest(template = Constants.MOD_ID_PREFIX + "gametest.3x3x3")
  public void testOperatorItemsAreRefusedToAGuest(GameTestHelper helper) {
    CooperationTestHelper.operatorItemsAreRefusedToAGuest(helper);
  }
}
