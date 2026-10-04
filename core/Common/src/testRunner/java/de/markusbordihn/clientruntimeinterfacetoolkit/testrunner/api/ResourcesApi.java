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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ResourcesPacksGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ResourcesPacksSelectResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ResourcesReloadResult;

public final class ResourcesApi {

  public static final String COMMAND_PACKS_GET = "resources.packs.get";
  public static final String COMMAND_PACKS_SELECT = "resources.packs.select";
  public static final String COMMAND_RELOAD = "resources.reload";

  private final GameClient client;

  ResourcesApi(GameClient client) {
    this.client = client;
  }

  public ResourcesPacksGetResult packsGet(Parameters parameters) {
    return ResourcesPacksGetResult.from(this.client.run(COMMAND_PACKS_GET, parameters));
  }

  public ResourcesPacksGetResult packsGet() {
    return this.packsGet(Parameters.of());
  }

  public ResourcesPacksSelectResult packsSelect(Parameters parameters) {
    return ResourcesPacksSelectResult.from(this.client.run(COMMAND_PACKS_SELECT, parameters));
  }

  public ResourcesReloadResult reload(Parameters parameters) {
    return ResourcesReloadResult.from(this.client.run(COMMAND_RELOAD, parameters));
  }

  public ResourcesReloadResult reload() {
    return this.reload(Parameters.of());
  }
}
