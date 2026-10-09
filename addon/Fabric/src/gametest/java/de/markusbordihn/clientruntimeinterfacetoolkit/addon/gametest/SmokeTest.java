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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.gametest;

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.gametest.GameTestHelpers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTestHelper;

@SuppressWarnings("unused")
public class SmokeTest {

  private static final String TEMPLATE = Constants.MOD_ID + ":gametest.3x3x3";
  private static final int MAX_TICKS = 100;

  @GameTest(structure = TEMPLATE, maxTicks = MAX_TICKS)
  public void testModRegistered(GameTestHelper helper) {
    GameTestHelpers.assertTrue(
        helper,
        "Mod " + Constants.MOD_ID + " is not available!",
        FabricLoader.getInstance().isModLoaded(Constants.MOD_ID));
    helper.succeed();
  }

  @GameTest(structure = TEMPLATE, maxTicks = MAX_TICKS)
  public void testExtensionInstallsEveryCommandAndCapability(GameTestHelper helper) {
    ExtensionTestHelper.extensionInstallsEveryCommandAndCapability(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = ObsConnectionTestHelper.TIMEOUT_TICKS)
  public void testObsRequestBeforeIdentifyIsAnsweredOnceReady(GameTestHelper helper) {
    ObsConnectionTestHelper.requestBeforeIdentifyIsAnsweredOnceReady(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = ObsConnectionTestHelper.TIMEOUT_TICKS)
  public void testObsPasswordAnswersTheChallenge(GameTestHelper helper) {
    ObsConnectionTestHelper.passwordAnswersTheChallenge(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = ObsConnectionTestHelper.TIMEOUT_TICKS)
  public void testObsWrongPasswordIsRefused(GameTestHelper helper) {
    ObsConnectionTestHelper.wrongPasswordIsRefused(helper);
  }

  @GameTest(structure = TEMPLATE, maxTicks = ObsConnectionTestHelper.TIMEOUT_TICKS)
  public void testObsMissingPasswordIsRefused(GameTestHelper helper) {
    ObsConnectionTestHelper.missingPasswordIsRefused(helper);
  }
}
