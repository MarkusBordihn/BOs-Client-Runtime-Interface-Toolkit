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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public sealed interface By {

  int NO_INDEX = -1;

  String FIELD_ID = "id";
  String FIELD_TEXT = "text";
  String FIELD_TRANSLATION_KEY = "translationKey";
  String FIELD_SLOT = "slot";
  String FIELD_INDEX = "index";
  String FIELD_X = "x";
  String FIELD_Y = "y";
  String FIELD_CLASS_NAME = "className";
  String FIELD_BOUNDS = "bounds";
  String FIELD_WIDTH = "width";
  String FIELD_HEIGHT = "height";

  static By id(String id) {
    return new ById(id);
  }

  static By text(String text) {
    return new ByText(text, NO_INDEX);
  }

  static By text(String text, int index) {
    return new ByText(text, index);
  }

  static By translationKey(String translationKey) {
    return new ByTranslationKey(translationKey, NO_INDEX);
  }

  static By translationKey(String translationKey, int index) {
    return new ByTranslationKey(translationKey, index);
  }

  static By slot(int slot) {
    return new BySlot(slot);
  }

  static By position(double x, double y) {
    return new ByPosition(x, y);
  }

  static By fromPackage(String packageName) {
    return new ByPackage(packageName);
  }

  static By className(String className) {
    return new ByClassName(className);
  }

  private static boolean fieldEquals(JsonValue candidate, String field, String expected) {
    return candidate.optionalString(field).filter(expected::equals).isPresent();
  }

  private static Parameters centerOf(JsonValue widget) {
    JsonValue bounds = widget.get(FIELD_BOUNDS);

    return Parameters.of()
        .with(FIELD_X, bounds.number(FIELD_X) + bounds.number(FIELD_WIDTH) / 2)
        .with(FIELD_Y, bounds.number(FIELD_Y) + bounds.number(FIELD_HEIGHT) / 2);
  }

  private static UnsupportedOperationException clientSideOnly(By locator) {
    return new UnsupportedOperationException(
        locator
            + " matches in the test only and has no target the client understands, wait for it"
            + " with GameClient.widget(By) instead.");
  }

  Parameters asTarget();

  boolean matches(JsonValue candidate);

  default Parameters targetOf(JsonValue widget) {
    return this.asTarget();
  }

  default By and(By other) {
    return new ByAll(this, other);
  }

  default int index() {
    return NO_INDEX;
  }

  default boolean acceptsSeveralMatches() {
    return this.index() != NO_INDEX;
  }

  default Optional<JsonValue> selectFrom(List<JsonValue> candidates) {
    List<JsonValue> matches = candidates.stream().filter(this::matches).toList();
    int index = this.index() == NO_INDEX ? 0 : this.index();
    if (index >= matches.size()) {
      return Optional.empty();
    }

    return Optional.of(matches.get(index));
  }

  record ById(String id) implements By {

    public ById {
      Objects.requireNonNull(id, "id");
    }

    @Override
    public Parameters asTarget() {
      return Parameters.of(FIELD_ID, this.id);
    }

    @Override
    public boolean matches(JsonValue candidate) {
      return fieldEquals(candidate, FIELD_ID, this.id);
    }
  }

  record ByText(String text, int index) implements By {

    public ByText {
      Objects.requireNonNull(text, "text");
    }

    @Override
    public Parameters asTarget() {
      Parameters target = Parameters.of(FIELD_TEXT, this.text);

      return this.index == NO_INDEX ? target : target.with(FIELD_INDEX, this.index);
    }

    @Override
    public boolean matches(JsonValue candidate) {
      return fieldEquals(candidate, FIELD_TEXT, this.text);
    }
  }

  record ByTranslationKey(String translationKey, int index) implements By {

    public ByTranslationKey {
      Objects.requireNonNull(translationKey, "translationKey");
    }

    @Override
    public Parameters asTarget() {
      Parameters target = Parameters.of(FIELD_TRANSLATION_KEY, this.translationKey);

      return this.index == NO_INDEX ? target : target.with(FIELD_INDEX, this.index);
    }

    @Override
    public boolean matches(JsonValue candidate) {
      return fieldEquals(candidate, FIELD_TRANSLATION_KEY, this.translationKey);
    }
  }

  record BySlot(int slot) implements By {

    @Override
    public Parameters asTarget() {
      return Parameters.of().with(FIELD_SLOT, this.slot);
    }

    @Override
    public boolean matches(JsonValue candidate) {
      return candidate.find(FIELD_INDEX).map(JsonValue::asInteger).filter(this::isSlot).isPresent();
    }

    private boolean isSlot(int slotIndex) {
      return slotIndex == this.slot;
    }
  }

  record ByPosition(double x, double y) implements By {

    @Override
    public Parameters asTarget() {
      return Parameters.of().with(FIELD_X, this.x).with(FIELD_Y, this.y);
    }

    @Override
    public boolean acceptsSeveralMatches() {
      return true;
    }

    @Override
    public boolean matches(JsonValue candidate) {
      return candidate.find(FIELD_BOUNDS).filter(this::contains).isPresent();
    }

    private boolean contains(JsonValue bounds) {
      double left = bounds.number(FIELD_X);
      double top = bounds.number(FIELD_Y);

      return this.x >= left
          && this.y >= top
          && this.x < left + bounds.number(FIELD_WIDTH)
          && this.y < top + bounds.number(FIELD_HEIGHT);
    }
  }

  record ByPackage(String packageName) implements By {

    public ByPackage {
      Objects.requireNonNull(packageName, "packageName");
    }

    @Override
    public Parameters asTarget() {
      throw clientSideOnly(this);
    }

    @Override
    public Parameters targetOf(JsonValue widget) {
      return centerOf(widget);
    }

    @Override
    public boolean matches(JsonValue candidate) {
      return candidate
          .optionalString(FIELD_CLASS_NAME)
          .filter(className -> className.startsWith(this.packageName + "."))
          .isPresent();
    }
  }

  record ByClassName(String className) implements By {

    public ByClassName {
      Objects.requireNonNull(className, "className");
    }

    @Override
    public Parameters asTarget() {
      throw clientSideOnly(this);
    }

    @Override
    public Parameters targetOf(JsonValue widget) {
      return centerOf(widget);
    }

    @Override
    public boolean matches(JsonValue candidate) {
      return fieldEquals(candidate, FIELD_CLASS_NAME, this.className);
    }
  }

  record ByAll(By first, By second) implements By {

    public ByAll {
      Objects.requireNonNull(first, "first");
      Objects.requireNonNull(second, "second");
    }

    @Override
    public Parameters asTarget() {
      throw clientSideOnly(this);
    }

    @Override
    public Parameters targetOf(JsonValue widget) {
      return centerOf(widget);
    }

    @Override
    public boolean matches(JsonValue candidate) {
      return this.first.matches(candidate) && this.second.matches(candidate);
    }
  }
}
