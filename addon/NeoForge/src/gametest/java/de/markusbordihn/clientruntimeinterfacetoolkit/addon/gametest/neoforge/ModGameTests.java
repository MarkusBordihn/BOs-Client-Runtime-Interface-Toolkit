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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.gametest.neoforge;

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.gametest.ObsConnectionTestHelper;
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

// A separate test mod, so consumers of the published jar do not run the add-on's own game tests;
// its own package, as JPMS refuses a package split between two mods.
@Mod(Constants.MOD_ID + "_gametest")
@EventBusSubscriber
public final class ModGameTests {

  private static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
      DeferredRegister.create(BuiltInRegistries.TEST_FUNCTION, Constants.MOD_ID);
  private static final List<RegisteredTestFunction> REGISTERED_TEST_FUNCTIONS = new ArrayList<>();
  private static final int MAX_TICKS = 100;
  private static final Identifier STRUCTURE_3X3X3 =
      Identifier.fromNamespaceAndPath(Constants.MOD_ID, "gametest.3x3x3");

  private static final SmokeTest SMOKE_TESTS = new SmokeTest();

  static {
    register("mod_registered", MAX_TICKS, SMOKE_TESTS::testModRegistered);
    register(
        "extension_installs_every_command_and_capability",
        MAX_TICKS,
        SMOKE_TESTS::testExtensionInstallsEveryCommandAndCapability);
    register(
        "obs_request_before_identify_is_answered_once_ready",
        ObsConnectionTestHelper.TIMEOUT_TICKS,
        SMOKE_TESTS::testObsRequestBeforeIdentifyIsAnsweredOnceReady);
    register(
        "obs_password_answers_the_challenge",
        ObsConnectionTestHelper.TIMEOUT_TICKS,
        SMOKE_TESTS::testObsPasswordAnswersTheChallenge);
    register(
        "obs_wrong_password_is_refused",
        ObsConnectionTestHelper.TIMEOUT_TICKS,
        SMOKE_TESTS::testObsWrongPasswordIsRefused);
    register(
        "obs_missing_password_is_refused",
        ObsConnectionTestHelper.TIMEOUT_TICKS,
        SMOKE_TESTS::testObsMissingPasswordIsRefused);
  }

  public ModGameTests(IEventBus modEventBus) {
    TEST_FUNCTIONS.register(modEventBus);
  }

  private static void register(String name, int maxTicks, Consumer<GameTestHelper> testFunction) {
    REGISTERED_TEST_FUNCTIONS.add(
        new RegisteredTestFunction(TEST_FUNCTIONS.register(name, () -> testFunction), maxTicks));
  }

  @SubscribeEvent
  public static void registerGameTests(RegisterGameTestsEvent event) {
    Holder<TestEnvironmentDefinition<?>> environment =
        event.registerEnvironment(
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "default"),
            new TestEnvironmentDefinition.AllOf(List.of()));

    for (RegisteredTestFunction testFunction : REGISTERED_TEST_FUNCTIONS) {
      event.registerTest(
          testFunction.holder().getId(),
          new FunctionGameTestInstance(
              testFunction.holder().getKey(),
              new TestData<>(environment, STRUCTURE_3X3X3, testFunction.maxTicks(), 0, true)));
    }
  }

  private record RegisteredTestFunction(
      DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> holder, int maxTicks) {}
}
