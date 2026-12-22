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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateBlockGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateEntitiesGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateGuiGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateHotbarGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateInventoryGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateItemModelGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StatePlayerGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateProfileGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateScreenGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateServerPlayerCanBreakResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateServerPlayerGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateTargetGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateWorldGetResult;

public final class StateApi {

  public static final String COMMAND_BLOCK_GET = "state.block.get";
  public static final String COMMAND_ENTITIES_GET = "state.entities.get";
  public static final String COMMAND_GET = "state.get";
  public static final String COMMAND_GUI_GET = "state.gui.get";
  public static final String COMMAND_HOTBAR_GET = "state.hotbar.get";
  public static final String COMMAND_INVENTORY_GET = "state.inventory.get";
  public static final String COMMAND_ITEM_MODEL_GET = "state.itemModel.get";
  public static final String COMMAND_PLAYER_GET = "state.player.get";
  public static final String COMMAND_PROFILE_GET = "state.profile.get";
  public static final String COMMAND_SCREEN_GET = "state.screen.get";
  public static final String COMMAND_SERVER_PLAYER_CAN_BREAK = "state.server.player.canBreak";
  public static final String COMMAND_SERVER_PLAYER_GET = "state.server.player.get";
  public static final String COMMAND_TARGET_GET = "state.target.get";
  public static final String COMMAND_WORLD_GET = "state.world.get";

  private final GameClient client;

  StateApi(GameClient client) {
    this.client = client;
  }

  public StateBlockGetResult blockGet(Parameters parameters) {
    return StateBlockGetResult.from(this.client.run(COMMAND_BLOCK_GET, parameters));
  }

  public StateEntitiesGetResult entitiesGet(Parameters parameters) {
    return StateEntitiesGetResult.from(this.client.run(COMMAND_ENTITIES_GET, parameters));
  }

  public StateEntitiesGetResult entitiesGet() {
    return this.entitiesGet(Parameters.of());
  }

  public StateGetResult get(Parameters parameters) {
    return StateGetResult.from(this.client.run(COMMAND_GET, parameters));
  }

  public StateGuiGetResult guiGet(Parameters parameters) {
    return StateGuiGetResult.from(this.client.run(COMMAND_GUI_GET, parameters));
  }

  public StateGuiGetResult guiGet() {
    return this.guiGet(Parameters.of());
  }

  public StateHotbarGetResult hotbarGet(Parameters parameters) {
    return StateHotbarGetResult.from(this.client.run(COMMAND_HOTBAR_GET, parameters));
  }

  public StateHotbarGetResult hotbarGet() {
    return this.hotbarGet(Parameters.of());
  }

  public StateInventoryGetResult inventoryGet(Parameters parameters) {
    return StateInventoryGetResult.from(this.client.run(COMMAND_INVENTORY_GET, parameters));
  }

  public StateInventoryGetResult inventoryGet() {
    return this.inventoryGet(Parameters.of());
  }

  public StateItemModelGetResult itemModelGet(Parameters parameters) {
    return StateItemModelGetResult.from(this.client.run(COMMAND_ITEM_MODEL_GET, parameters));
  }

  public StatePlayerGetResult playerGet(Parameters parameters) {
    return StatePlayerGetResult.from(this.client.run(COMMAND_PLAYER_GET, parameters));
  }

  public StatePlayerGetResult playerGet() {
    return this.playerGet(Parameters.of());
  }

  public StateProfileGetResult profileGet(Parameters parameters) {
    return StateProfileGetResult.from(this.client.run(COMMAND_PROFILE_GET, parameters));
  }

  public StateProfileGetResult profileGet() {
    return this.profileGet(Parameters.of());
  }

  public StateScreenGetResult screenGet(Parameters parameters) {
    return StateScreenGetResult.from(this.client.run(COMMAND_SCREEN_GET, parameters));
  }

  public StateScreenGetResult screenGet() {
    return this.screenGet(Parameters.of());
  }

  public StateServerPlayerCanBreakResult serverPlayerCanBreak(Parameters parameters) {
    return StateServerPlayerCanBreakResult.from(this.client.run(COMMAND_SERVER_PLAYER_CAN_BREAK, parameters));
  }

  public StateServerPlayerGetResult serverPlayerGet(Parameters parameters) {
    return StateServerPlayerGetResult.from(this.client.run(COMMAND_SERVER_PLAYER_GET, parameters));
  }

  public StateServerPlayerGetResult serverPlayerGet() {
    return this.serverPlayerGet(Parameters.of());
  }

  public StateTargetGetResult targetGet(Parameters parameters) {
    return StateTargetGetResult.from(this.client.run(COMMAND_TARGET_GET, parameters));
  }

  public StateTargetGetResult targetGet() {
    return this.targetGet(Parameters.of());
  }

  public StateWorldGetResult worldGet(Parameters parameters) {
    return StateWorldGetResult.from(this.client.run(COMMAND_WORLD_GET, parameters));
  }

  public StateWorldGetResult worldGet() {
    return this.worldGet(Parameters.of());
  }
}
