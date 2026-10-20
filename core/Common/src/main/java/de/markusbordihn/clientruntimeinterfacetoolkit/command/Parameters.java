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

package de.markusbordihn.clientruntimeinterfacetoolkit.command;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.BlockPositionField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.PositionField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameRulesRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Parameters {

  private static final int UUID_LENGTH = 36;

  private Parameters() {}

  public static boolean isAbsent(JsonObject params, String name) {
    JsonElement value = params.get(name);
    return value == null || value.isJsonNull();
  }

  public static String requiredString(JsonObject params, String name) {
    return stringOf(subjectOf(name), required(params, name));
  }

  public static String optionalString(JsonObject params, String name, String fallback) {
    if (isAbsent(params, name)) {
      return fallback;
    }

    return stringOf(subjectOf(name), params.get(name));
  }

  public static String requiredText(JsonObject params, String name, int maximumLength) {
    String text = optionalText(params, name, maximumLength);
    if (text == null) {
      throw new InvalidParameterException(subjectOf(name) + " is required.");
    }

    return text;
  }

  public static String optionalText(JsonObject params, String name, int maximumLength) {
    if (isAbsent(params, name)) {
      return null;
    }

    String text = stringOf(subjectOf(name), params.get(name)).trim();
    if (text.isEmpty()) {
      throw new InvalidParameterException(subjectOf(name) + " must not be empty.");
    }

    if (text.length() > maximumLength) {
      throw new InvalidParameterException(
          subjectOf(name) + " must be at most " + maximumLength + " characters.");
    }

    return text;
  }

  public static UUID requiredUuid(JsonObject params, String name) {
    return uuidOf(subjectOf(name), requiredText(params, name, UUID_LENGTH));
  }

  public static UUID optionalUuid(JsonObject params, String name) {
    String uuid = optionalText(params, name, UUID_LENGTH);
    if (uuid == null) {
      return null;
    }

    return uuidOf(subjectOf(name), uuid);
  }

  public static UUID optionalUuidField(String subject, JsonObject object, String field) {
    String uuid = optionalStringField(subject, object, field);
    if (uuid == null) {
      return null;
    }

    return uuidOf(subject + "." + field, uuid);
  }

  public static boolean optionalFlag(JsonObject params, String name, boolean fallback) {
    if (isAbsent(params, name)) {
      return fallback;
    }

    return flagOf(subjectOf(name), params.get(name));
  }

  public static Boolean boxedFlag(JsonObject params, String name) {
    if (isAbsent(params, name)) {
      return null;
    }

    return flagOf(subjectOf(name), params.get(name));
  }

  public static double requiredNumber(JsonObject params, String name) {
    return numberOf(subjectOf(name), required(params, name));
  }

  public static double optionalNumber(JsonObject params, String name, double fallback) {
    if (isAbsent(params, name)) {
      return fallback;
    }

    return numberOf(subjectOf(name), params.get(name));
  }

  public static Double boxedNumber(JsonObject params, String name) {
    if (isAbsent(params, name)) {
      return null;
    }

    return numberOf(subjectOf(name), params.get(name));
  }

  public static long requiredWholeNumber(JsonObject params, String name) {
    return wholeNumberOf(subjectOf(name), required(params, name));
  }

  public static long optionalWholeNumber(JsonObject params, String name, long fallback) {
    if (isAbsent(params, name)) {
      return fallback;
    }

    return requiredWholeNumber(params, name);
  }

  public static Long boxedWholeNumber(JsonObject params, String name) {
    if (isAbsent(params, name)) {
      return null;
    }

    return requiredWholeNumber(params, name);
  }

  public static int requiredBoundedInt(JsonObject params, String name, int minimum, int maximum) {
    return boundedIntOf(subjectOf(name), required(params, name), minimum, maximum);
  }

  public static int optionalBoundedInt(
      JsonObject params, String name, int fallback, int minimum, int maximum) {
    if (isAbsent(params, name)) {
      return fallback;
    }

    return requiredBoundedInt(params, name, minimum, maximum);
  }

  public static Integer boxedBoundedInt(JsonObject params, String name, int minimum, int maximum) {
    if (isAbsent(params, name)) {
      return null;
    }

    return requiredBoundedInt(params, name, minimum, maximum);
  }

  public static <E extends Enum<E> & WireNamed> E requiredEnum(
      JsonObject params, String name, Class<E> enumType) {
    required(params, name);
    return namedEnum(params, name, enumType);
  }

  public static <E extends Enum<E> & WireNamed> E optionalEnum(
      JsonObject params, String name, E fallback) {
    if (isAbsent(params, name)) {
      return fallback;
    }

    return namedEnum(params, name, fallback.getDeclaringClass());
  }

  public static <E extends Enum<E> & WireNamed> E boxedEnum(
      JsonObject params, String name, Class<E> enumType) {
    if (isAbsent(params, name)) {
      return null;
    }

    return namedEnum(params, name, enumType);
  }

  public static JsonObject optionalObject(JsonObject params, String name) {
    if (isAbsent(params, name)) {
      return null;
    }

    return objectOf(subjectOf(name), params.get(name));
  }

  public static Map<String, String> requiredGameRules(JsonObject params, String name) {
    required(params, name);
    Map<String, String> gameRules = optionalGameRules(params, name);
    if (gameRules.isEmpty()) {
      throw new InvalidParameterException(subjectOf(name) + " must name at least one rule.");
    }

    return gameRules;
  }

  public static Map<String, String> optionalGameRules(JsonObject params, String name) {
    JsonObject gameRules = optionalObject(params, name);
    if (gameRules == null) {
      return Map.of();
    }

    if (gameRules.size() > CoopGameRulesRequest.MAX_GAME_RULES) {
      throw new InvalidParameterException(
          subjectOf(name)
              + " must hold at most "
              + CoopGameRulesRequest.MAX_GAME_RULES
              + " rules.");
    }

    Map<String, String> values = new LinkedHashMap<>();
    for (Map.Entry<String, JsonElement> gameRule : gameRules.entrySet()) {
      if (gameRule.getKey().isBlank()
          || gameRule.getKey().getBytes(StandardCharsets.UTF_8).length
              > CoopGameRulesRequest.MAX_NAME_BYTES) {
        throw new InvalidParameterException(
            subjectOf(name)
                + " must name rules with 1 to "
                + CoopGameRulesRequest.MAX_NAME_BYTES
                + " UTF-8 bytes.");
      }
      values.put(gameRule.getKey(), gameRuleValueOf(name, gameRule.getKey(), gameRule.getValue()));
    }

    return values;
  }

  private static String gameRuleValueOf(String name, String gameRule, JsonElement value) {
    if (value.isJsonPrimitive()) {
      JsonPrimitive primitive = value.getAsJsonPrimitive();
      if (primitive.isBoolean()) {
        return Boolean.toString(primitive.getAsBoolean());
      }

      if (primitive.isNumber()
          && primitive.getAsDouble() == Math.rint(primitive.getAsDouble())
          && Math.abs(primitive.getAsDouble()) <= Integer.MAX_VALUE) {
        return Integer.toString(primitive.getAsInt());
      }
    }

    throw new InvalidParameterException(
        subjectOf(name) + " must map " + gameRule + " to a boolean or a whole number.");
  }

  public static List<String> requiredTexts(
      JsonObject params, String name, int maximumEntries, int maximumLength) {
    required(params, name);
    return optionalTexts(params, name, maximumEntries, maximumLength);
  }

  public static List<String> optionalTexts(
      JsonObject params, String name, int maximumEntries, int maximumLength) {
    if (isAbsent(params, name)) {
      return List.of();
    }

    JsonElement value = params.get(name);
    if (!value.isJsonArray()) {
      throw new InvalidParameterException(subjectOf(name) + " must be an array of strings.");
    }

    JsonArray array = value.getAsJsonArray();
    if (array.size() > maximumEntries) {
      throw new InvalidParameterException(
          subjectOf(name) + " must hold at most " + maximumEntries + " entries.");
    }

    List<String> texts = new ArrayList<>(array.size());
    for (JsonElement entry : array) {
      if (!entry.isJsonPrimitive() || !entry.getAsJsonPrimitive().isString()) {
        throw new InvalidParameterException(subjectOf(name) + " must be an array of strings.");
      }

      String text = entry.getAsString().trim();
      if (text.isEmpty()) {
        throw new InvalidParameterException(subjectOf(name) + " must not hold an empty entry.");
      }

      if (text.length() > maximumLength) {
        throw new InvalidParameterException(
            subjectOf(name) + " must hold entries of at most " + maximumLength + " characters.");
      }
      texts.add(text);
    }

    return List.copyOf(texts);
  }

  public static String stringOf(String subject, JsonElement value) {
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
      throw new InvalidParameterException(subject + " must be a string.");
    }

    return value.getAsString();
  }

  public static boolean flagOf(String subject, JsonElement value) {
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
      throw new InvalidParameterException(subject + " must be a boolean.");
    }

    return value.getAsBoolean();
  }

  public static double numberOf(String subject, JsonElement value) {
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new InvalidParameterException(subject + " must be a number.");
    }

    double number = value.getAsDouble();
    if (!Double.isFinite(number)) {
      throw new InvalidParameterException(subject + " must be a finite number.");
    }

    return number;
  }

  public static long wholeNumberOf(String subject, JsonElement value) {
    double number = numberOf(subject, value);
    long whole = (long) number;
    if (whole != number) {
      throw new InvalidParameterException(subject + " must be a whole number.");
    }

    return whole;
  }

  public static JsonObject objectOf(String subject, JsonElement value) {
    if (!value.isJsonObject()) {
      throw new InvalidParameterException(subject + " must be an object.");
    }

    return value.getAsJsonObject();
  }

  public static double requiredNumberField(String subject, JsonObject object, String field) {
    return numberOf(subject + "." + field, requiredField(subject, object, field));
  }

  public static long requiredWholeNumberField(String subject, JsonObject object, String field) {
    return wholeNumberOf(subject + "." + field, requiredField(subject, object, field));
  }

  public static int requiredBoundedIntField(
      String subject, JsonObject object, String field, int minimum, int maximum) {
    return boundedIntOf(
        subject + "." + field, requiredField(subject, object, field), minimum, maximum);
  }

  public static int optionalBoundedIntField(
      String subject, JsonObject object, String field, int fallback, int minimum, int maximum) {
    if (isAbsent(object, field)) {
      return fallback;
    }

    return requiredBoundedIntField(subject, object, field, minimum, maximum);
  }

  public static String optionalStringField(String subject, JsonObject object, String field) {
    if (isAbsent(object, field)) {
      return null;
    }

    return stringOf(subject + "." + field, object.get(field));
  }

  public static PositionSnapshot positionOf(String subject, JsonElement value) {
    JsonObject position = objectOf(subject, value);
    return new PositionSnapshot(
        requiredNumberField(subject, position, PositionField.X.wireName()),
        requiredNumberField(subject, position, PositionField.Y.wireName()),
        requiredNumberField(subject, position, PositionField.Z.wireName()));
  }

  public static BlockPositionSnapshot requiredBlockPosition(JsonObject params, String name) {
    return blockPositionOf(subjectOf(name), required(params, name));
  }

  public static BlockPositionSnapshot blockPositionOf(String subject, JsonElement value) {
    JsonObject position = objectOf(subject, value);
    return new BlockPositionSnapshot(
        blockCoordinate(subject, position, BlockPositionField.X),
        blockCoordinate(subject, position, BlockPositionField.Y),
        blockCoordinate(subject, position, BlockPositionField.Z));
  }

  private static int blockCoordinate(
      String subject, JsonObject position, BlockPositionField field) {
    String name = field.wireName();
    return boundedIntOf(
        subject + "." + name,
        requiredField(subject, position, name),
        Integer.MIN_VALUE,
        Integer.MAX_VALUE);
  }

  private static String subjectOf(String name) {
    return "Parameter " + name;
  }

  private static JsonElement required(JsonObject params, String name) {
    if (isAbsent(params, name)) {
      throw new InvalidParameterException(subjectOf(name) + " is required.");
    }

    return params.get(name);
  }

  public static JsonElement requiredField(String subject, JsonObject object, String field) {
    if (isAbsent(object, field)) {
      throw new InvalidParameterException(subject + " needs the field " + field + ".");
    }

    return object.get(field);
  }

  private static UUID uuidOf(String subject, String uuid) {
    try {
      return UUID.fromString(uuid);
    } catch (IllegalArgumentException e) {
      throw new InvalidParameterException(subject + " must be a UUID.");
    }
  }

  private static int boundedIntOf(String subject, JsonElement value, int minimum, int maximum) {
    long number = wholeNumberOf(subject, value);
    if (number < minimum || number > maximum) {
      throw new InvalidParameterException(
          subject + " must be between " + minimum + " and " + maximum + " but was " + number + ".");
    }

    return (int) number;
  }

  private static <E extends Enum<E> & WireNamed> E namedEnum(
      JsonObject params, String name, Class<E> enumType) {
    String wireName = stringOf(subjectOf(name), params.get(name));
    E value = WireNamed.fromWireName(enumType, wireName);
    if (value == null) {
      throw new InvalidParameterException(
          subjectOf(name)
              + " must be one of "
              + WireNamed.wireNames(enumType)
              + " but was "
              + wireName
              + ".");
    }

    return value;
  }
}
