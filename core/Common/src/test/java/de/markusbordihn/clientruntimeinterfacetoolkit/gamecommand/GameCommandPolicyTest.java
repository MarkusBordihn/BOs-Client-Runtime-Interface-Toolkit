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

package de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gamecommand.GameCommandRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GameCommandPolicyTest {

  private final GameCommandGrants grants = new GameCommandGrants();

  @BeforeEach
  void releaseOneCommand() {
    this.grants.register("msw", "mstructure");
  }

  @Test
  @DisplayName("A released command runs in singleplayer")
  void releasedCommandRunsInSingleplayer() {
    Assertions.assertEquals(
        Optional.empty(), this.refusalFor(ToolkitConfig.DEFAULT, "mstructure list"));
  }

  @Test
  @DisplayName("A command no mod released is refused")
  void commandNoModReleasedIsRefused() {
    this.assertPolicyDenied(ToolkitConfig.DEFAULT, "gamemode creative");
  }

  @Test
  @DisplayName("The default blocklist refuses the administration commands")
  void defaultBlocklistRefusesTheAdministrationCommands() {
    for (String root : ToolkitConfig.DEFAULT_COMMAND_BLOCKLIST) {
      this.assertPolicyDenied(ToolkitConfig.DEFAULT, root + " somebody");
    }
  }

  @Test
  @DisplayName("The blocklist wins over a grant of the same command")
  void blocklistWinsOverAGrant() {
    this.grants.register("msw", "stop");

    this.assertPolicyDenied(ToolkitConfig.DEFAULT, "stop");
  }

  @Test
  @DisplayName("The blocklist wins over the allowlist of the same command")
  void blocklistWinsOverTheAllowlist() {
    ToolkitConfig config = ToolkitConfig.DEFAULT.with(ConfigKey.COMMAND_ALLOWLIST, "stop");

    this.assertPolicyDenied(config, "stop");
  }

  @Test
  @DisplayName("The allowlist releases a command no mod released")
  void allowlistReleasesACommandNoModReleased() {
    ToolkitConfig config =
        ToolkitConfig.DEFAULT.with(ConfigKey.COMMAND_ALLOWLIST, "gamemode, time");

    Assertions.assertEquals(Optional.empty(), this.refusalFor(config, "gamemode creative"));
    Assertions.assertEquals(
        Optional.of(ConfigKey.COMMAND_ALLOWLIST.wireName()),
        this.policy(config).releasedBy(GameCommandRequest.of("time set day")));
  }

  @Test
  @DisplayName("An emptied blocklist runs what it used to refuse")
  void emptiedBlocklistRunsWhatItUsedToRefuse() {
    ToolkitConfig config =
        ToolkitConfig.DEFAULT
            .with(ConfigKey.COMMAND_BLOCKLIST, "")
            .with(ConfigKey.COMMAND_ALLOWLIST, "stop");

    Assertions.assertEquals(Optional.empty(), this.refusalFor(config, "stop"));
  }

  @Test
  @DisplayName("command_run_enabled=false refuses even a released command")
  void switchedOffRefusesEvenAReleasedCommand() {
    ToolkitConfig config = ToolkitConfig.DEFAULT.with(ConfigKey.COMMAND_RUN_ENABLED, false);

    this.assertPolicyDenied(config, "mstructure list");
  }

  @Test
  @DisplayName("A multiplayer server refuses a released command without the explicit opt in")
  void multiplayerRefusesWithoutTheExplicitOptIn() {
    Optional<ApiError> refusal =
        this.policy(ToolkitConfig.DEFAULT)
            .refusalFor(GameCommandRequest.of("mstructure list"), ConnectionMode.MULTIPLAYER);

    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, refusal.map(ApiError::code).orElse(null));
  }

  @Test
  @DisplayName("allow_multiplayer_control runs a released command on a server")
  void multiplayerRunsWithTheExplicitOptIn() {
    ToolkitConfig config = ToolkitConfig.DEFAULT.with(ConfigKey.ALLOW_MULTIPLAYER_CONTROL, true);

    Assertions.assertEquals(
        Optional.empty(),
        this.policy(config)
            .refusalFor(GameCommandRequest.of("mstructure list"), ConnectionMode.MULTIPLAYER));
  }

  @Test
  @DisplayName("A server granting control runs a released command without the opt in")
  void multiplayerRunsWithAServerGrant() {
    GameCommandPolicy policy =
        new GameCommandPolicy(ToolkitConfig.DEFAULT, this.grants, () -> true);

    Assertions.assertEquals(
        Optional.empty(),
        policy.refusalFor(GameCommandRequest.of("mstructure list"), ConnectionMode.MULTIPLAYER));
  }

  @Test
  @DisplayName("A server grant never releases a command the blocklist refuses")
  void serverGrantNeverReleasesABlockedCommand() {
    this.grants.register("msw", "stop");
    GameCommandPolicy policy =
        new GameCommandPolicy(ToolkitConfig.DEFAULT, this.grants, () -> true);

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        policy
            .refusalFor(GameCommandRequest.of("stop"), ConnectionMode.MULTIPLAYER)
            .map(ApiError::code)
            .orElse(null));
  }

  @Test
  @DisplayName("The released commands leave out what the blocklist refuses")
  void releasedCommandsLeaveOutWhatTheBlocklistRefuses() {
    this.grants.register("msw", "stop");
    ToolkitConfig config = ToolkitConfig.DEFAULT.with(ConfigKey.COMMAND_ALLOWLIST, "gamemode");

    Assertions.assertEquals("gamemode, mstructure", this.policy(config).releasedCommands());
  }

  private GameCommandPolicy policy(ToolkitConfig config) {
    return new GameCommandPolicy(config, this.grants, () -> false);
  }

  private Optional<ApiError> refusalFor(ToolkitConfig config, String command) {
    return this.policy(config)
        .refusalFor(GameCommandRequest.of(command), ConnectionMode.SINGLEPLAYER);
  }

  private void assertPolicyDenied(ToolkitConfig config, String command) {
    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        this.refusalFor(config, command).map(ApiError::code).orElse(null),
        command);
  }
}
