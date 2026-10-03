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
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@SuppressWarnings("unused")
@PrefixGameTestTemplate(value = false)
@GameTestHolder(Constants.MOD_ID)
public class SmokeTest {

  private static final String TEMPLATE = "gametest.3x3x3";

  @GameTest(template = TEMPLATE)
  public void testModRegistered(GameTestHelper helper) {
    GameTestHelpers.assertTrue(
        helper,
        "Mod " + Constants.MOD_ID + " is not available!",
        ModList.get().isLoaded(Constants.MOD_ID));
    helper.succeed();
  }

  @GameTest(template = TEMPLATE)
  public void testExtensionInstallsEveryCommandAndCapability(GameTestHelper helper) {
    ExtensionTestHelper.extensionInstallsEveryCommandAndCapability(helper);
  }

  @GameTest(template = TEMPLATE, timeoutTicks = ObsConnectionTestHelper.TIMEOUT_TICKS)
  public void testObsRequestBeforeIdentifyIsAnsweredOnceReady(GameTestHelper helper) {
    ObsConnectionTestHelper.requestBeforeIdentifyIsAnsweredOnceReady(helper);
  }

  @GameTest(template = TEMPLATE, timeoutTicks = ObsConnectionTestHelper.TIMEOUT_TICKS)
  public void testObsPasswordAnswersTheChallenge(GameTestHelper helper) {
    ObsConnectionTestHelper.passwordAnswersTheChallenge(helper);
  }

  @GameTest(template = TEMPLATE, timeoutTicks = ObsConnectionTestHelper.TIMEOUT_TICKS)
  public void testObsWrongPasswordIsRefused(GameTestHelper helper) {
    ObsConnectionTestHelper.wrongPasswordIsRefused(helper);
  }

  @GameTest(template = TEMPLATE, timeoutTicks = ObsConnectionTestHelper.TIMEOUT_TICKS)
  public void testObsMissingPasswordIsRefused(GameTestHelper helper) {
    ObsConnectionTestHelper.missingPasswordIsRefused(helper);
  }
}
