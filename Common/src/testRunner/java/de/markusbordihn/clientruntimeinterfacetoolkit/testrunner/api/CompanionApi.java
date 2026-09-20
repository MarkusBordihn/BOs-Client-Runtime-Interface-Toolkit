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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CompanionSubscribeResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CompanionUnsubscribeResult;

public final class CompanionApi {

  public static final String COMMAND_SUBSCRIBE = "companion.subscribe";
  public static final String COMMAND_UNSUBSCRIBE = "companion.unsubscribe";

  private final GameClient client;

  CompanionApi(GameClient client) {
    this.client = client;
  }

  public CompanionSubscribeResult subscribe(Parameters parameters) {
    return CompanionSubscribeResult.from(this.client.run(COMMAND_SUBSCRIBE, parameters));
  }

  public CompanionSubscribeResult subscribe() {
    return this.subscribe(Parameters.of());
  }

  public CompanionUnsubscribeResult unsubscribe(Parameters parameters) {
    return CompanionUnsubscribeResult.from(this.client.run(COMMAND_UNSUBSCRIBE, parameters));
  }

  public CompanionUnsubscribeResult unsubscribe() {
    return this.unsubscribe(Parameters.of());
  }
}
