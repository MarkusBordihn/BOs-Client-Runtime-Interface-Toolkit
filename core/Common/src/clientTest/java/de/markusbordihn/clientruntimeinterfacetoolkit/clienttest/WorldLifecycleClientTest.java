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

package de.markusbordihn.clientruntimeinterfacetoolkit.clienttest;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.WorldSetup;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.WorldType;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.SavedWorld;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.World;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.WorldCreateResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.parallel.ResourceLock;

@ResourceLock(GameClientExtension.RESOURCE_KEY)
@EnabledInScenario(ScenarioRequirement.NONE)
class WorldLifecycleClientTest {

  @RegisterExtension static final GameClientExtension CLIENT = GameClientExtension.shared();

  private static final String LEVEL_NAME = "Client Test World";
  private static final Duration WORLD_TIMEOUT = Duration.ofMinutes(3);

  @Test
  @DisplayName("A created world is left back to the title screen, and leaving again finds none")
  void createdWorldIsLeftBackToTheTitleScreen() {
    CLIENT.await(WORLD_TIMEOUT, Until.resourcesLoaded());

    WorldCreateResult created =
        CLIENT.world().create(Parameters.of("name", LEVEL_NAME).with("type", "void"));
    Assertions.assertTrue(created.creating(), created.toString());
    CLIENT.await(WORLD_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));

    Assertions.assertTrue(CLIENT.world().leave().left());
    CLIENT.await(WORLD_TIMEOUT, Until.worldLoaded(false), Until.screen(GameClient.TITLE_SCREEN_ID));

    Assertions.assertFalse(CLIENT.world().leave().left());
  }

  @Test
  @DisplayName("A world created by the test runner without game rules loads")
  void worldCreatedByTheTestRunnerWithoutGameRulesLoads() {
    CLIENT.recreateWorld(WorldSetup.creative().withType(WorldType.VOID));
    Assertions.assertTrue(CLIENT.checkState(Until.playerAvailable(true)).passed());

    CLIENT.leaveWorld();
    CLIENT.await(WORLD_TIMEOUT, Until.screen(GameClient.TITLE_SCREEN_ID));
  }

  @Test
  @DisplayName("A left world is listed, then opened again by name and reopened by level id")
  void leftWorldIsOpenedAgain() {
    String levelName = "Client Test Reopen " + UUID.randomUUID().toString().substring(0, 8);
    WorldCreateResult created =
        CLIENT.world().create(Parameters.of("name", levelName).with("type", "void"));
    CLIENT.await(WORLD_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
    CLIENT.leaveWorld();

    SavedWorld savedWorld =
        CLIENT.savedWorlds().stream()
            .filter(listedWorld -> listedWorld.levelId().equals(created.levelId()))
            .findFirst()
            .orElseThrow();
    Assertions.assertEquals(levelName, savedWorld.levelName());
    Assertions.assertEquals("openable", savedWorld.availability());
    Assertions.assertEquals("creative", savedWorld.gameMode());

    CLIENT.openWorld(levelName);
    Assertions.assertEquals(Optional.of(created.levelId()), loadedLevelId());

    CLIENT.reopenWorld();
    Assertions.assertEquals(Optional.of(created.levelId()), loadedLevelId());
    CLIENT.leaveWorld();
  }

  @Test
  @DisplayName("Opening an unknown world is refused and the client stays at the title screen")
  void unknownWorldIsRefused() {
    CLIENT.leaveWorld();
    Parameters unknownWorld = Parameters.of("levelId", "No Such World " + UUID.randomUUID());

    CommandFailedException refused =
        Assertions.assertThrows(
            CommandFailedException.class, () -> CLIENT.world().open(unknownWorld));

    Assertions.assertEquals(Optional.of(ApiErrorCode.INVALID_PARAMS), refused.errorCode());
    CLIENT.await(Until.screen(GameClient.TITLE_SCREEN_ID));
  }

  private static Optional<String> loadedLevelId() {
    return CLIENT.state().worldGet().world().flatMap(World::levelId);
  }
}
