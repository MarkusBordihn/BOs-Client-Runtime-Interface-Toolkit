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

package de.markusbordihn.clientruntimeinterfacetoolkit.verification;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ResponseField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionOutcome;
import java.util.List;

public final class AssertionResponses {

  private AssertionResponses() {}

  public static JsonObject passed(long sequence, List<ConditionOutcome> outcomes) {
    JsonObject result = new JsonObject();
    result.addProperty("passed", true);
    result.addProperty(ResponseField.SEQUENCE.wireName(), sequence);
    result.add("conditions", conditions(outcomes));

    return result;
  }

  public static ApiError failed(
      long sequence, boolean requireAll, List<ConditionOutcome> outcomes) {
    JsonObject data = new JsonObject();
    data.addProperty("passed", false);
    data.addProperty(ResponseField.SEQUENCE.wireName(), sequence);
    data.addProperty("requireAll", requireAll);
    data.add("conditions", conditions(outcomes));

    return ApiError.assertionFailed(summary(outcomes), data);
  }

  private static JsonArray conditions(List<ConditionOutcome> outcomes) {
    JsonArray conditions = new JsonArray();
    for (ConditionOutcome outcome : outcomes) {
      JsonObject entry = new JsonObject();
      entry.addProperty("condition", outcome.condition());
      entry.addProperty("expected", outcome.expected());
      entry.addProperty("actual", outcome.actual());
      entry.addProperty("matched", outcome.matched());
      conditions.add(entry);
    }

    return conditions;
  }

  private static String summary(List<ConditionOutcome> outcomes) {
    StringBuilder summary = new StringBuilder(96).append("Assertion failed: ");
    boolean first = true;
    for (ConditionOutcome outcome : outcomes) {
      if (outcome.matched()) {
        continue;
      }
      if (!first) {
        summary.append("; ");
      }
      summary
          .append(outcome.condition())
          .append(" expected ")
          .append(outcome.expected())
          .append(", actual ")
          .append(outcome.actual());
      first = false;
    }

    return summary.append('.').toString();
  }
}
