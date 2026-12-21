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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient;
import java.util.Set;

public final class Api {

  public static final Set<String> COMMANDS =
      Set.of(
          "assert.state",
          "browser.pair",
          "browser.revoke",
          "camera.look",
          "camera.track",
          "capture.compare",
          "capture.item",
          "capture.screenshot",
          "chat.clear",
          "client.quit",
          "command.run",
          "companion.subscribe",
          "companion.unsubscribe",
          "contract.get",
          "control.command.run",
          "control.entity.clear",
          "control.entity.remove",
          "control.entity.spawn",
          "control.hotbar.select",
          "control.inventory.clear",
          "control.inventory.give",
          "control.player.gameMode",
          "control.player.move",
          "control.player.teleport",
          "control.player.walk",
          "control.releaseAll",
          "control.scoreboard.display",
          "control.scoreboard.objective",
          "control.scoreboard.score",
          "control.scoreboard.team",
          "control.world.data",
          "control.world.difficulty",
          "control.world.fill",
          "control.world.gameRules",
          "control.world.reset",
          "control.world.structure.place",
          "control.world.structure.save",
          "control.world.time",
          "control.world.weather",
          "diagnostics.get",
          "events.subscribe",
          "events.unsubscribe",
          "gui.click",
          "gui.close",
          "gui.drag",
          "gui.hover",
          "gui.type",
          "input.key",
          "input.mouse.button",
          "input.mouse.move",
          "input.mouse.scroll",
          "input.text",
          "recording.marker",
          "recording.providers",
          "recording.select",
          "recording.start",
          "recording.stop",
          "render.profile",
          "render.settings.get",
          "render.settings.reset",
          "render.settings.set",
          "resources.packs.get",
          "resources.packs.select",
          "resources.reload",
          "run.begin",
          "run.checkpoint",
          "run.end",
          "session.label",
          "session.rotate",
          "state.block.get",
          "state.entities.get",
          "state.get",
          "state.gui.get",
          "state.hotbar.get",
          "state.inventory.get",
          "state.itemModel.get",
          "state.player.get",
          "state.profile.get",
          "state.screen.get",
          "state.server.player.canBreak",
          "state.server.player.get",
          "state.target.get",
          "state.world.get",
          "status.get",
          "wait.cancel",
          "wait.until",
          "window.reset",
          "window.set",
          "world.create",
          "world.join",
          "world.leave",
          "world.list",
          "world.open");

  private final AssertApi assertions;
  private final BrowserApi browser;
  private final CameraApi camera;
  private final CaptureApi capture;
  private final ChatApi chat;
  private final ClientApi client;
  private final CommandApi command;
  private final CompanionApi companion;
  private final ContractApi contract;
  private final ControlApi control;
  private final DiagnosticsApi diagnostics;
  private final EventsApi events;
  private final GuiApi gui;
  private final InputApi input;
  private final RecordingApi recording;
  private final RenderApi render;
  private final ResourcesApi resources;
  private final RunApi run;
  private final SessionApi session;
  private final StateApi state;
  private final StatusApi status;
  private final WaitApi waits;
  private final WindowApi window;
  private final WorldApi world;

  public Api(GameClient gameClient) {
    this.assertions = new AssertApi(gameClient);
    this.browser = new BrowserApi(gameClient);
    this.camera = new CameraApi(gameClient);
    this.capture = new CaptureApi(gameClient);
    this.chat = new ChatApi(gameClient);
    this.client = new ClientApi(gameClient);
    this.command = new CommandApi(gameClient);
    this.companion = new CompanionApi(gameClient);
    this.contract = new ContractApi(gameClient);
    this.control = new ControlApi(gameClient);
    this.diagnostics = new DiagnosticsApi(gameClient);
    this.events = new EventsApi(gameClient);
    this.gui = new GuiApi(gameClient);
    this.input = new InputApi(gameClient);
    this.recording = new RecordingApi(gameClient);
    this.render = new RenderApi(gameClient);
    this.resources = new ResourcesApi(gameClient);
    this.run = new RunApi(gameClient);
    this.session = new SessionApi(gameClient);
    this.state = new StateApi(gameClient);
    this.status = new StatusApi(gameClient);
    this.waits = new WaitApi(gameClient);
    this.window = new WindowApi(gameClient);
    this.world = new WorldApi(gameClient);
  }

  public AssertApi assertions() {
    return this.assertions;
  }

  public BrowserApi browser() {
    return this.browser;
  }

  public CameraApi camera() {
    return this.camera;
  }

  public CaptureApi capture() {
    return this.capture;
  }

  public ChatApi chat() {
    return this.chat;
  }

  public ClientApi client() {
    return this.client;
  }

  public CommandApi command() {
    return this.command;
  }

  public CompanionApi companion() {
    return this.companion;
  }

  public ContractApi contract() {
    return this.contract;
  }

  public ControlApi control() {
    return this.control;
  }

  public DiagnosticsApi diagnostics() {
    return this.diagnostics;
  }

  public EventsApi events() {
    return this.events;
  }

  public GuiApi gui() {
    return this.gui;
  }

  public InputApi input() {
    return this.input;
  }

  public RecordingApi recording() {
    return this.recording;
  }

  public RenderApi render() {
    return this.render;
  }

  public ResourcesApi resources() {
    return this.resources;
  }

  public RunApi run() {
    return this.run;
  }

  public SessionApi session() {
    return this.session;
  }

  public StateApi state() {
    return this.state;
  }

  public StatusApi status() {
    return this.status;
  }

  public WaitApi waits() {
    return this.waits;
  }

  public WindowApi window() {
    return this.window;
  }

  public WorldApi world() {
    return this.world;
  }
}
