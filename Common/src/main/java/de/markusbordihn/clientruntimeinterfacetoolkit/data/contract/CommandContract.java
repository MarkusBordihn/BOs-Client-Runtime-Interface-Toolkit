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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.contract;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import java.util.List;
import java.util.Objects;

public record CommandContract(
    String command,
    String summary,
    List<FieldContract> params,
    List<FieldContract> result,
    List<ApiErrorCode> errors,
    List<CommandAvailability> availability) {

  public CommandContract {
    Objects.requireNonNull(command, "command");
    Objects.requireNonNull(summary, "summary");
    params = List.copyOf(params);
    result = List.copyOf(result);
    errors = List.copyOf(errors);
    availability = List.copyOf(availability);
  }

  public static CommandContract of(String command, String summary) {
    return new CommandContract(
        command, summary, List.of(), List.of(), List.of(), List.of(CommandAvailability.ANY));
  }

  public CommandContract withParams(FieldContract... params) {
    return new CommandContract(
        this.command, this.summary, List.of(params), this.result, this.errors, this.availability);
  }

  public CommandContract withResult(FieldContract... result) {
    return new CommandContract(
        this.command, this.summary, this.params, List.of(result), this.errors, this.availability);
  }

  public CommandContract withErrors(ApiErrorCode... errors) {
    return new CommandContract(
        this.command, this.summary, this.params, this.result, List.of(errors), this.availability);
  }

  public CommandContract withAvailability(CommandAvailability... availability) {
    return new CommandContract(
        this.command, this.summary, this.params, this.result, this.errors, List.of(availability));
  }
}
