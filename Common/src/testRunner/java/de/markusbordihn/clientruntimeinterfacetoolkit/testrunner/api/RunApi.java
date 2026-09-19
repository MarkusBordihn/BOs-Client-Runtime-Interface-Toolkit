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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RunBeginResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RunCheckpointResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RunEndResult;

public final class RunApi {

  public static final String COMMAND_BEGIN = "run.begin";
  public static final String COMMAND_CHECKPOINT = "run.checkpoint";
  public static final String COMMAND_END = "run.end";

  private final GameClient client;

  RunApi(GameClient client) {
    this.client = client;
  }

  public RunBeginResult begin(Parameters parameters) {
    return RunBeginResult.from(this.client.run(COMMAND_BEGIN, parameters));
  }

  public RunCheckpointResult checkpoint(Parameters parameters) {
    return RunCheckpointResult.from(this.client.run(COMMAND_CHECKPOINT, parameters));
  }

  public RunEndResult end(Parameters parameters) {
    return RunEndResult.from(this.client.run(COMMAND_END, parameters));
  }

  public RunEndResult end() {
    return this.end(Parameters.of());
  }
}
