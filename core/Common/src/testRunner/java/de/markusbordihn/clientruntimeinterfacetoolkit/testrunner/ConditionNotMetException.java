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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.AssertOutcome;
import java.time.Duration;
import java.util.List;

public class ConditionNotMetException extends RuntimeException {

  private static final String RESULT_UNAVAILABLE = "unavailable";

  private final String mode;
  private final transient List<Until> conditions;
  private final Duration timeout;
  private final transient JsonValue result;

  public ConditionNotMetException(
      String mode, List<Until> conditions, Duration timeout, JsonValue result) {
    this(mode, conditions, timeout, result, null);
  }

  public ConditionNotMetException(
      String mode, List<Until> conditions, Duration timeout, JsonValue result, Throwable cause) {
    super(describe(mode, conditions, timeout, result, cause), cause);
    this.mode = mode;
    this.conditions = List.copyOf(conditions);
    this.timeout = timeout;
    this.result = result;
  }

  private ConditionNotMetException(ConditionNotMetException original, String addition) {
    super(original.getMessage() + addition, original.getCause());
    this.mode = original.mode;
    this.conditions = original.conditions;
    this.timeout = original.timeout;
    this.result = original.result;
    this.setStackTrace(original.getStackTrace());
  }

  private static String observation(List<AssertOutcome> outcomes, String screenId) {
    StringBuilder observation = new StringBuilder();
    for (AssertOutcome outcome : outcomes) {
      observation
          .append(System.lineSeparator())
          .append(outcome.matched() ? "  held:     " : "  not held: ")
          .append(outcome.condition())
          .append(", expected ")
          .append(outcome.expected())
          .append(", actual ")
          .append(outcome.actual());
    }

    return observation
        .append(System.lineSeparator())
        .append("  open screen: ")
        .append(screenId)
        .toString();
  }

  private static String describe(
      String mode, List<Until> conditions, Duration timeout, JsonValue result, Throwable cause) {
    StringBuilder message = new StringBuilder();
    message
        .append("Waiting for ")
        .append(mode)
        .append(" of ")
        .append(conditions.stream().map(Until::name).toList())
        .append(" timed out after ")
        .append(timeout.toMillis())
        .append(" ms");
    List<String> unavailable = unavailable(result);
    if (!unavailable.isEmpty()) {
      message.append(", unreadable state: ").append(unavailable);
    }

    if (cause == null) {
      return message.append('.').toString();
    }

    return message.append(", ").append(cause.getMessage()).toString();
  }

  private static List<String> unavailable(JsonValue result) {
    return result.find(RESULT_UNAVAILABLE).map(JsonValue::asStringList).orElseGet(List::of);
  }

  public ConditionNotMetException withObservation(List<AssertOutcome> outcomes, String screenId) {
    return new ConditionNotMetException(this, observation(outcomes, screenId));
  }

  public ConditionNotMetException withNote(String note) {
    return new ConditionNotMetException(this, System.lineSeparator() + "  note: " + note);
  }

  public String mode() {
    return this.mode;
  }

  public List<Until> conditions() {
    return this.conditions;
  }

  public Duration timeout() {
    return this.timeout;
  }

  public JsonValue result() {
    return this.result;
  }
}
