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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.CommandRunner;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

final class FakeCommandRunner implements CommandRunner {

  private final List<Call> calls = new ArrayList<>();
  private final Map<String, Supplier<CommandResult>> answers = new HashMap<>();
  private long tick;

  void answer(String command, Supplier<CommandResult> answer) {
    this.answers.put(command, answer);
  }

  void setTick(long tick) {
    this.tick = tick;
  }

  List<Call> calls() {
    return List.copyOf(this.calls);
  }

  List<String> commands() {
    return this.calls.stream().map(Call::command).toList();
  }

  Call callOf(String command) {
    return this.calls.stream()
        .filter(call -> call.command().equals(command))
        .findFirst()
        .orElseThrow(() -> new AssertionError(command + " was never sent."));
  }

  @Override
  public CommandResult run(CommandContext context, String command, JsonObject params) {
    this.calls.add(new Call(this.tick, command, params.deepCopy()));
    Supplier<CommandResult> answer = this.answers.get(command);
    if (answer == null) {
      return CommandResult.ok(new JsonObject());
    }

    return answer.get();
  }

  record Call(long tick, String command, JsonObject params) {}
}
