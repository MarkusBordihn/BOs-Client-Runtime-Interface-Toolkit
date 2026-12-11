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

package de.markusbordihn.clientruntimeinterfacetoolkit.runtime;

import de.markusbordihn.clientruntimeinterfacetoolkit.capture.FrameSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ItemFrameSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandSender;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.ScreenInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.InputGateway;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.ClientShutdown;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.ServerJoiner;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldCreator;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldLeaver;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldOpener;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingDisplayController;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderSettingsController;
import de.markusbordihn.clientruntimeinterfacetoolkit.resources.ResourcePackController;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BlockInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.EntityInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ItemModelInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.window.GameWindowController;
import java.util.function.Function;

public record PlatformBindings(
    FrameSource frameSource,
    ItemFrameSource itemFrameSource,
    ScreenInspector screenInspector,
    BlockInspector blockInspector,
    EntityInspector entityInspector,
    ItemModelInspector itemModelInspector,
    Function<ToolkitConfig, InputGateway> inputGatewayFactory,
    GameCommandSender gameCommandSender,
    ClientShutdown clientShutdown,
    WorldCreator worldCreator,
    WorldLeaver worldLeaver,
    WorldOpener worldOpener,
    ServerJoiner serverJoiner,
    RenderSettingsController renderSettingsController,
    ResourcePackController resourcePackController,
    RecordingDisplayController recordingDisplayController,
    GameWindowController gameWindowController) {

  public static PlatformBindings framesOnly(FrameSource frameSource) {
    return new PlatformBindings(
        frameSource,
        null,
        null,
        null,
        null,
        null,
        toolkitConfig -> null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null);
  }

  public PlatformBindings withClientShutdown(ClientShutdown clientShutdown) {
    return new PlatformBindings(
        this.frameSource,
        this.itemFrameSource,
        this.screenInspector,
        this.blockInspector,
        this.entityInspector,
        this.itemModelInspector,
        this.inputGatewayFactory,
        this.gameCommandSender,
        clientShutdown,
        this.worldCreator,
        this.worldLeaver,
        this.worldOpener,
        this.serverJoiner,
        this.renderSettingsController,
        this.resourcePackController,
        this.recordingDisplayController,
        this.gameWindowController);
  }
}
