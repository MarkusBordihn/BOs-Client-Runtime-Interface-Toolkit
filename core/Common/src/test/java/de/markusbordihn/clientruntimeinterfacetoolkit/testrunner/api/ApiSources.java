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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

public final class ApiSources {

  public static final String SOURCE_ROOT = "src/testRunner/java";
  public static final String LICENSE_SOURCE =
      SOURCE_ROOT + "/de/markusbordihn/clientruntimeinterfacetoolkit/testrunner/GameClient.java";

  private static final String ROOT_PACKAGE =
      "de.markusbordihn.clientruntimeinterfacetoolkit.testrunner";
  private static final String API_PACKAGE = ROOT_PACKAGE + ".api";
  private static final String DATA_PACKAGE = ROOT_PACKAGE + ".data.api";
  private static final String JSON_VALUE_IMPORT = ROOT_PACKAGE + ".data.JsonValue";
  private static final String PARAMETERS_IMPORT = ROOT_PACKAGE + ".data.Parameters";
  private static final String GAME_CLIENT_IMPORT = ROOT_PACKAGE + ".GameClient";
  private static final String JSON_VALUE = "JsonValue";
  private static final String RESULT_SUFFIX = "Result";
  private static final String FACADE_SUFFIX = "Api";
  private static final String READER_PARAMETER = "value";
  private static final String LICENSE_END = "*/";
  private static final int MAXIMUM_WIDTH = 100;

  private static final Map<String, String> ACCESSOR_NAMES_FOR_RESERVED_GROUPS =
      Map.of("assert", "assertions", "wait", "waits");

  private static final Set<String> RESERVED_NAMES =
      Set.of(
          "abstract",
          "assert",
          "boolean",
          "break",
          "byte",
          "case",
          "catch",
          "char",
          "class",
          "clone",
          "const",
          "continue",
          "default",
          "do",
          "double",
          "else",
          "enum",
          "equals",
          "extends",
          "final",
          "finalize",
          "finally",
          "float",
          "for",
          "getClass",
          "goto",
          "hashCode",
          "if",
          "implements",
          "import",
          "instanceof",
          "int",
          "interface",
          "long",
          "native",
          "new",
          "notify",
          "notifyAll",
          "package",
          "private",
          "protected",
          "public",
          "return",
          "short",
          "static",
          "strictfp",
          "super",
          "switch",
          "synchronized",
          "this",
          "throw",
          "throws",
          "toString",
          "transient",
          "try",
          "void",
          "volatile",
          "wait",
          "while");

  private ApiSources() {}

  public static String licenseFrom(Path javaFile) throws IOException {
    StringBuilder license = new StringBuilder();
    for (String line : Files.readAllLines(javaFile, StandardCharsets.UTF_8)) {
      license.append(line).append('\n');
      if (LICENSE_END.equals(line.trim())) {
        return license.toString();
      }
    }

    throw new IOException("No license header in " + javaFile);
  }

  public static Map<String, String> sources(JsonObject document, String license) {
    Map<String, String> sources = new TreeMap<>();
    for (Map.Entry<String, JsonElement> shape : document.getAsJsonObject("shapes").entrySet()) {
      putRecord(sources, license, pascalCase(shape.getKey()), fields(shape.getValue()));
    }

    Map<String, List<JsonObject>> groups = new LinkedHashMap<>();
    for (JsonElement element : document.getAsJsonArray("commands")) {
      JsonObject command = element.getAsJsonObject();
      groups.computeIfAbsent(group(command), name -> new ArrayList<>()).add(command);
      List<JsonObject> result = fields(command.get("result"));
      if (!result.isEmpty()) {
        putRecord(sources, license, resultName(command), result);
      }
    }

    groups.forEach((group, commands) -> putFacade(sources, license, group, commands));
    putHolder(sources, license, groups);
    putEnum(sources, license, "ApiErrorCode", constants(document.getAsJsonArray("errors"), "code"));
    putEnum(sources, license, "ApiEvent", constants(document.getAsJsonArray("events"), "name"));

    return sources;
  }

  private static Map<String, String> constants(Iterable<JsonElement> entries, String field) {
    Map<String, String> constants = new LinkedHashMap<>();
    for (JsonElement entry : entries) {
      String value = entry.getAsJsonObject().get(field).getAsString();
      constants.put(constantName(value), value);
    }

    return constants;
  }

  private static void putRecord(
      Map<String, String> sources, String license, String name, List<JsonObject> fields) {
    List<String> components = new ArrayList<>();
    List<String> readers = new ArrayList<>();
    for (JsonObject field : fields) {
      components.add(typeOf(field) + " " + componentName(field));
      readers.add(readerOf(field));
    }

    StringBuilder text = new StringBuilder(license);
    text.append('\n').append("package ").append(DATA_PACKAGE).append(";\n\n");
    appendImports(text, importsOf(fields));
    appendParts(text, "public record " + name + "(", components, ") {", "");
    text.append("\n\n  public static ")
        .append(name)
        .append(" from(")
        .append(JSON_VALUE)
        .append(' ')
        .append(READER_PARAMETER)
        .append(") {\n");
    appendParts(text, "return new " + name + "(", readers, ");", "    ");
    text.append("\n  }\n}\n");

    sources.put(pathOf(DATA_PACKAGE, name), text.toString());
  }

  private static void putFacade(
      Map<String, String> sources, String license, String group, List<JsonObject> commands) {
    Set<String> imports = new TreeSet<>();
    imports.add(GAME_CLIENT_IMPORT);
    imports.add(PARAMETERS_IMPORT);
    StringBuilder constants = new StringBuilder();
    StringBuilder methods = new StringBuilder();
    for (JsonObject command : commands) {
      String method = methodName(command);
      String constant = "COMMAND_" + constantName(method);
      constants
          .append("  public static final String ")
          .append(constant)
          .append(" = \"")
          .append(command.get("command").getAsString())
          .append("\";\n");
      appendCommand(methods, imports, command, method, constant);
    }

    String name = pascalCase(group) + FACADE_SUFFIX;
    StringBuilder text = new StringBuilder(license);
    text.append('\n').append("package ").append(API_PACKAGE).append(";\n\n");
    appendImports(text, imports);
    text.append("public final class ")
        .append(name)
        .append(" {\n\n")
        .append(constants)
        .append("\n  private final GameClient client;\n\n  ")
        .append(name)
        .append("(GameClient client) {\n    this.client = client;\n  }\n")
        .append(methods)
        .append("}\n");

    sources.put(pathOf(API_PACKAGE, name), text.toString());
  }

  private static void appendCommand(
      StringBuilder methods,
      Set<String> imports,
      JsonObject command,
      String method,
      String constant) {
    List<JsonObject> result = fields(command.get("result"));
    String returnType = JSON_VALUE;
    String call = "this.client.run(" + constant + ", parameters)";
    if (result.isEmpty()) {
      imports.add(JSON_VALUE_IMPORT);
    } else {
      returnType = resultName(command);
      imports.add(DATA_PACKAGE + "." + returnType);
      call = returnType + ".from(" + call + ")";
    }

    methods
        .append("\n  public ")
        .append(returnType)
        .append(' ')
        .append(method)
        .append("(Parameters parameters) {\n    return ")
        .append(call)
        .append(";\n  }\n");
    if (fields(command.get("params")).stream().noneMatch(ApiSources::isRequired)) {
      methods
          .append("\n  public ")
          .append(returnType)
          .append(' ')
          .append(method)
          .append("() {\n    return this.")
          .append(method)
          .append("(Parameters.of());\n  }\n");
    }
  }

  private static void putHolder(
      Map<String, String> sources, String license, Map<String, List<JsonObject>> commandGroups) {
    Set<String> groups = commandGroups.keySet();
    StringBuilder text = new StringBuilder(license);
    text.append('\n')
        .append("package ")
        .append(API_PACKAGE)
        .append(";\n\nimport ")
        .append(GAME_CLIENT_IMPORT)
        .append(";\nimport java.util.Set;\n\npublic final class Api {\n\n")
        .append("  public static final Set<String> COMMANDS =\n      Set.of(");
    String separator = "\n          ";
    for (List<JsonObject> commands : commandGroups.values()) {
      for (JsonObject command : commands) {
        text.append(separator).append('"').append(command.get("command").getAsString()).append('"');
        separator = ",\n          ";
      }
    }
    text.append(");\n\n");
    for (String group : groups) {
      text.append("  private final ")
          .append(facadeName(group))
          .append(' ')
          .append(accessorName(group))
          .append(";\n");
    }

    text.append("\n  public Api(GameClient gameClient) {\n");
    for (String group : groups) {
      text.append("    this.")
          .append(accessorName(group))
          .append(" = new ")
          .append(facadeName(group))
          .append("(gameClient);\n");
    }
    text.append("  }\n");

    for (String group : groups) {
      text.append("\n  public ")
          .append(facadeName(group))
          .append(' ')
          .append(accessorName(group))
          .append("() {\n    return this.")
          .append(accessorName(group))
          .append(";\n  }\n");
    }

    sources.put(pathOf(API_PACKAGE, "Api"), text.append("}\n").toString());
  }

  private static void putEnum(
      Map<String, String> sources, String license, String name, Map<String, String> constants) {
    boolean named =
        constants.entrySet().stream().anyMatch(entry -> !entry.getKey().equals(entry.getValue()));
    StringBuilder text = new StringBuilder(license);
    text.append('\n')
        .append("package ")
        .append(DATA_PACKAGE)
        .append(";\n\nimport java.util.Optional;\n\npublic enum ")
        .append(name)
        .append(" {\n");
    String separator = "";
    for (Map.Entry<String, String> constant : constants.entrySet()) {
      text.append(separator).append("  ").append(constant.getKey());
      if (named) {
        text.append("(\"").append(constant.getValue()).append("\")");
      }
      separator = ",\n";
    }

    text.append(";\n\n");
    if (named) {
      text.append("  private final String wireName;\n\n  ")
          .append(name)
          .append("(String wireName) {\n    this.wireName = wireName;\n  }\n\n");
    }

    text.append("  public static Optional<")
        .append(name)
        .append("> from(String wireName) {\n    for (")
        .append(name)
        .append(" value : values()) {\n      if (value.")
        .append(named ? "wireName" : "name()")
        .append(".equals(wireName)) {\n")
        .append("        return Optional.of(value);\n      }\n    }\n\n")
        .append("    return Optional.empty();\n  }\n");
    if (named) {
      text.append("\n  public String wireName() {\n    return this.wireName;\n  }\n\n")
          .append("  @Override\n  public String toString() {\n    return this.wireName;\n  }\n");
    }

    sources.put(pathOf(DATA_PACKAGE, name), text.append("}\n").toString());
  }

  private static void appendImports(StringBuilder text, Set<String> imports) {
    imports.forEach(name -> text.append("import ").append(name).append(";\n"));
    if (!imports.isEmpty()) {
      text.append('\n');
    }
  }

  private static void appendParts(
      StringBuilder text, String open, List<String> parts, String close, String indent) {
    String singleLine = indent + open + String.join(", ", parts) + close;
    if (singleLine.length() <= MAXIMUM_WIDTH) {
      text.append(singleLine);
      return;
    }

    String continuationLine = indent + "    " + String.join(", ", parts) + close;
    if (continuationLine.length() <= MAXIMUM_WIDTH) {
      text.append(indent).append(open).append('\n').append(continuationLine);
      return;
    }

    text.append(indent).append(open).append('\n');
    for (int index = 0; index < parts.size(); index++) {
      boolean last = index + 1 == parts.size();
      text.append(indent).append("    ").append(parts.get(index)).append(last ? close : ",\n");
    }
  }

  private static Set<String> importsOf(List<JsonObject> fields) {
    Set<String> imports = new TreeSet<>();
    imports.add(JSON_VALUE_IMPORT);
    for (JsonObject field : fields) {
      if (isArray(field)) {
        imports.add("java.util.List");
      } else if (isOptional(field)) {
        imports.add("java.util.Optional");
      }
    }

    return imports;
  }

  private static String typeOf(JsonObject field) {
    boolean optional = isOptional(field);
    switch (typeName(field)) {
      case "array":
        return "List<" + itemTypeOf(field) + ">";
      case "string":
        return optional ? "Optional<String>" : "String";
      case "integer":
        return optional ? "Optional<Long>" : "long";
      case "number":
        return optional ? "Optional<Double>" : "double";
      case "boolean":
        return optional ? "Optional<Boolean>" : "boolean";
      case "object":
        return optional ? "Optional<" + objectTypeOf(field) + ">" : objectTypeOf(field);
      default:
        return optional ? "Optional<" + JSON_VALUE + ">" : JSON_VALUE;
    }
  }

  private static String objectTypeOf(JsonObject field) {
    return field.has("shape") ? shapeOf(field) : JSON_VALUE;
  }

  private static String readerOf(JsonObject field) {
    String name = '"' + field.get("name").getAsString() + '"';
    String found = READER_PARAMETER + ".find(" + name + ")";
    boolean optional = isOptional(field);
    switch (typeName(field)) {
      case "array":
        return listReaderOf(field, name);
      case "string":
        return optional
            ? READER_PARAMETER + ".optionalString(" + name + ")"
            : READER_PARAMETER + ".string(" + name + ")";
      case "integer":
        return optional
            ? found + ".map(JsonValue::asLong)"
            : READER_PARAMETER + ".integer(" + name + ")";
      case "number":
        return optional
            ? found + ".map(JsonValue::asDouble)"
            : READER_PARAMETER + ".number(" + name + ")";
      case "boolean":
        return optional
            ? found + ".map(JsonValue::asBoolean)"
            : READER_PARAMETER + ".flag(" + name + ")";
      case "object":
        if (!field.has("shape")) {
          return optional ? found : READER_PARAMETER + ".get(" + name + ")";
        }

        return optional
            ? found + ".map(" + shapeOf(field) + "::from)"
            : shapeOf(field) + ".from(" + READER_PARAMETER + ".get(" + name + "))";
      default:
        return optional ? found : READER_PARAMETER + ".get(" + name + ")";
    }
  }

  private static String listReaderOf(JsonObject field, String name) {
    String list = READER_PARAMETER + ".list(" + name + ")";
    String mapper = itemMapperOf(field);
    if (mapper.isEmpty()) {
      return list;
    }

    return list + ".stream().map(" + mapper + ").toList()";
  }

  private static String itemMapperOf(JsonObject field) {
    switch (itemTypeName(field)) {
      case "string":
        return "JsonValue::asString";
      case "integer":
        return "JsonValue::asLong";
      case "number":
        return "JsonValue::asDouble";
      case "boolean":
        return "JsonValue::asBoolean";
      case "object":
        return field.has("shape") ? shapeOf(field) + "::from" : "";
      default:
        return "";
    }
  }

  private static String itemTypeOf(JsonObject field) {
    switch (itemTypeName(field)) {
      case "string":
        return "String";
      case "integer":
        return "Long";
      case "number":
        return "Double";
      case "boolean":
        return "Boolean";
      case "object":
        return objectTypeOf(field);
      default:
        return JSON_VALUE;
    }
  }

  private static List<JsonObject> fields(JsonElement element) {
    List<JsonObject> fields = new ArrayList<>();
    if (element == null || !element.isJsonArray()) {
      return fields;
    }

    element.getAsJsonArray().forEach(entry -> fields.add(entry.getAsJsonObject()));

    return fields;
  }

  private static String typeName(JsonObject field) {
    return field.get("type").getAsString();
  }

  private static String itemTypeName(JsonObject field) {
    return field.has("itemType") ? field.get("itemType").getAsString() : "any";
  }

  private static String shapeOf(JsonObject field) {
    return pascalCase(field.get("shape").getAsString());
  }

  private static boolean isArray(JsonObject field) {
    return "array".equals(typeName(field));
  }

  private static boolean isRequired(JsonObject field) {
    return !field.has("optional") || !field.get("optional").getAsBoolean();
  }

  private static boolean isOptional(JsonObject field) {
    return !isRequired(field) || (field.has("nullable") && field.get("nullable").getAsBoolean());
  }

  private static String componentName(JsonObject field) {
    return safeName(field.get("name").getAsString());
  }

  private static String group(JsonObject command) {
    return command.get("command").getAsString().split("\\.")[0];
  }

  private static String facadeName(String group) {
    return pascalCase(group) + FACADE_SUFFIX;
  }

  private static String accessorName(String group) {
    String reservedGroupName = ACCESSOR_NAMES_FOR_RESERVED_GROUPS.get(group);
    if (reservedGroupName != null) {
      return reservedGroupName;
    }

    return safeName(group);
  }

  private static String methodName(JsonObject command) {
    String[] segments = command.get("command").getAsString().split("\\.");
    StringBuilder name = new StringBuilder(segments[1]);
    for (int index = 2; index < segments.length; index++) {
      name.append(pascalCase(segments[index]));
    }

    return safeName(name.toString());
  }

  private static String resultName(JsonObject command) {
    StringBuilder name = new StringBuilder();
    for (String segment : command.get("command").getAsString().split("\\.")) {
      name.append(pascalCase(segment));
    }

    return name.append(RESULT_SUFFIX).toString();
  }

  private static String constantName(String name) {
    StringBuilder constant = new StringBuilder();
    for (int index = 0; index < name.length(); index++) {
      char character = name.charAt(index);
      if (character == '.') {
        constant.append('_');
        continue;
      }

      if (Character.isUpperCase(character)
          && index > 0
          && Character.isLowerCase(name.charAt(index - 1))) {
        constant.append('_');
      }

      constant.append(Character.toUpperCase(character));
    }

    return constant.toString();
  }

  private static String pascalCase(String name) {
    return name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
  }

  private static String safeName(String name) {
    if (RESERVED_NAMES.contains(name)) {
      throw new IllegalStateException(
          "The contract name " + name + " is a Java name this generator cannot emit.");
    }

    return name;
  }

  private static String pathOf(String packageName, String name) {
    return SOURCE_ROOT + "/" + packageName.replace('.', '/') + "/" + name + ".java";
  }
}
