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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.command;

import com.google.gson.JsonElement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import java.util.concurrent.CompletableFuture;

public sealed interface CommandResult {

  static CommandResult ok(JsonElement result) {
    return new Ok(result);
  }

  static CommandResult okWithBinaryFrame(JsonElement result, byte[] binaryFrame) {
    return new OkWithBinaryFrame(result, binaryFrame);
  }

  static CommandResult failed(ApiError error) {
    return new Failed(error);
  }

  static CommandResult deferred(CompletableFuture<CommandResult> future) {
    return new Deferred(future);
  }

  record Ok(JsonElement result) implements CommandResult {}

  record OkWithBinaryFrame(JsonElement result, byte[] binaryFrame) implements CommandResult {}

  record Failed(ApiError error) implements CommandResult {}

  record Deferred(CompletableFuture<CommandResult> future) implements CommandResult {}
}
