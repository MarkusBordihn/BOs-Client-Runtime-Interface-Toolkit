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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import java.util.Optional;

public class CommandFailedException extends RuntimeException {

  private final String command;
  private final String code;
  private final JsonValue data;

  public CommandFailedException(String command, String code, String message, JsonValue data) {
    super(command + " failed with " + code + ": " + message);
    this.command = command;
    this.code = code;
    this.data = data;
  }

  private CommandFailedException(CommandFailedException original, String hint) {
    super(original.getMessage() + " " + hint, original);
    this.command = original.command;
    this.code = original.code;
    this.data = original.data;
  }

  public CommandFailedException withHint(String hint) {
    return new CommandFailedException(this, hint);
  }

  public String command() {
    return this.command;
  }

  public String code() {
    return this.code;
  }

  // docs/COMPATIBILITY.md allows api/v1 to add error codes, so a newer code stays empty here.
  public Optional<ApiErrorCode> errorCode() {
    return ApiErrorCode.from(this.code);
  }

  public boolean hasErrorCode(ApiErrorCode expected) {
    return this.errorCode().filter(expected::equals).isPresent();
  }

  public JsonValue data() {
    return this.data;
  }
}
