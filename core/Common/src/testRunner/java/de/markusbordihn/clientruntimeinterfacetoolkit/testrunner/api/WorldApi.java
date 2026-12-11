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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.WorldCreateResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.WorldJoinResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.WorldLeaveResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.WorldListResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.WorldOpenResult;

public final class WorldApi {

  public static final String COMMAND_CREATE = "world.create";
  public static final String COMMAND_JOIN = "world.join";
  public static final String COMMAND_LEAVE = "world.leave";
  public static final String COMMAND_LIST = "world.list";
  public static final String COMMAND_OPEN = "world.open";

  private final GameClient client;

  WorldApi(GameClient client) {
    this.client = client;
  }

  public WorldCreateResult create(Parameters parameters) {
    return WorldCreateResult.from(this.client.run(COMMAND_CREATE, parameters));
  }

  public WorldCreateResult create() {
    return this.create(Parameters.of());
  }

  public WorldJoinResult join(Parameters parameters) {
    return WorldJoinResult.from(this.client.run(COMMAND_JOIN, parameters));
  }

  public WorldLeaveResult leave(Parameters parameters) {
    return WorldLeaveResult.from(this.client.run(COMMAND_LEAVE, parameters));
  }

  public WorldLeaveResult leave() {
    return this.leave(Parameters.of());
  }

  public WorldListResult list(Parameters parameters) {
    return WorldListResult.from(this.client.run(COMMAND_LIST, parameters));
  }

  public WorldListResult list() {
    return this.list(Parameters.of());
  }

  public WorldOpenResult open(Parameters parameters) {
    return WorldOpenResult.from(this.client.run(COMMAND_OPEN, parameters));
  }

  public WorldOpenResult open() {
    return this.open(Parameters.of());
  }
}
