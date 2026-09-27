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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

public record FieldContract(
    String name,
    ValueType type,
    ValueType itemType,
    ShapeName shape,
    boolean required,
    boolean nullable,
    List<String> allowedValues,
    String notes) {

  public FieldContract {
    Objects.requireNonNull(type, "type");
    allowedValues = allowedValues == null ? List.of() : List.copyOf(allowedValues);
  }

  public static FieldContract of(ValueType type) {
    return new FieldContract(null, type, null, null, true, false, List.of(), null);
  }

  public static FieldContract of(String name, ValueType type) {
    return of(type).named(name);
  }

  public static FieldContract of(WireNamed name, ValueType type) {
    return of(type).named(name.wireName());
  }

  public static FieldContract object(ShapeName shape) {
    return new FieldContract(
        null,
        ValueType.OBJECT,
        null,
        Objects.requireNonNull(shape, "shape"),
        true,
        false,
        List.of(),
        null);
  }

  public static FieldContract object(String name, ShapeName shape) {
    return object(shape).named(name);
  }

  public static FieldContract object(WireNamed name, ShapeName shape) {
    return object(shape).named(name.wireName());
  }

  public static FieldContract array(ValueType itemType) {
    return new FieldContract(
        null,
        ValueType.ARRAY,
        Objects.requireNonNull(itemType, "itemType"),
        null,
        true,
        false,
        List.of(),
        null);
  }

  public static FieldContract array(String name, ValueType itemType) {
    return array(itemType).named(name);
  }

  public static FieldContract array(WireNamed name, ValueType itemType) {
    return array(itemType).named(name.wireName());
  }

  public static FieldContract arrayOf(ShapeName shape) {
    return new FieldContract(
        null,
        ValueType.ARRAY,
        ValueType.OBJECT,
        Objects.requireNonNull(shape, "shape"),
        true,
        false,
        List.of(),
        null);
  }

  public static FieldContract arrayOf(String name, ShapeName shape) {
    return arrayOf(shape).named(name);
  }

  public FieldContract named(String name) {
    return new FieldContract(
        Objects.requireNonNull(name, "name"),
        this.type,
        this.itemType,
        this.shape,
        this.required,
        this.nullable,
        this.allowedValues,
        this.notes);
  }

  public FieldContract optional() {
    return new FieldContract(
        this.name,
        this.type,
        this.itemType,
        this.shape,
        false,
        this.nullable,
        this.allowedValues,
        this.notes);
  }

  public FieldContract orNull() {
    return new FieldContract(
        this.name,
        this.type,
        this.itemType,
        this.shape,
        this.required,
        true,
        this.allowedValues,
        this.notes);
  }

  public FieldContract noting(String notes) {
    return new FieldContract(
        this.name,
        this.type,
        this.itemType,
        this.shape,
        this.required,
        this.nullable,
        this.allowedValues,
        Objects.requireNonNull(notes, "notes"));
  }

  public FieldContract allowing(String... values) {
    return new FieldContract(
        this.name,
        this.type,
        this.itemType,
        this.shape,
        this.required,
        this.nullable,
        List.of(values),
        this.notes);
  }

  public <E extends Enum<E> & WireNamed> FieldContract allowing(Class<E> enumType) {
    return this.allowing(
        Arrays.stream(enumType.getEnumConstants()).map(WireNamed::wireName).toArray(String[]::new));
  }

  public FieldContract allowing(Collection<? extends WireNamed> values) {
    return this.allowing(values.stream().map(WireNamed::wireName).toArray(String[]::new));
  }
}
