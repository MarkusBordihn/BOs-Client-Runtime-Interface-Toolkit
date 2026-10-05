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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures.params;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ParametersTest {

  @Test
  @DisplayName("Refuses a fractional integer instead of truncating it")
  void refusesAFractionalInteger() {
    InvalidParameterException exception =
        Assertions.assertThrows(
            InvalidParameterException.class,
            () -> Parameters.requiredBoundedInt(params("{\"slot\":-3.7}"), "slot", -10, 10));
    Assertions.assertEquals("Parameter slot must be a whole number.", exception.getMessage());
  }

  @Test
  @DisplayName("Accepts a whole number written with a fraction of zero")
  void acceptsAWholeNumberWithZeroFraction() {
    Assertions.assertEquals(
        3, Parameters.requiredBoundedInt(params("{\"slot\":3.0}"), "slot", 0, 10));
  }

  @Test
  @DisplayName("Refuses an integer beyond the int range instead of wrapping it")
  void refusesAnIntegerBeyondTheIntRange() {
    Assertions.assertThrows(
        InvalidParameterException.class,
        () ->
            Parameters.optionalBoundedInt(
                params("{\"ticks\":4294967297}"), "ticks", 1, 1, Integer.MAX_VALUE));
  }

  @Test
  @DisplayName("Refuses a fractional whole number")
  void refusesAFractionalWholeNumber() {
    Assertions.assertThrows(
        InvalidParameterException.class,
        () -> Parameters.requiredWholeNumber(params("{\"dayTime\":0.5}"), "dayTime"));
  }

  @Test
  @DisplayName("Names both bounds and the value of an integer out of range")
  void namesTheBoundsOfAnIntegerOutOfRange() {
    InvalidParameterException exception =
        Assertions.assertThrows(
            InvalidParameterException.class,
            () ->
                Parameters.optionalBoundedInt(
                    params("{\"ticks\":0}"), "ticks", 1, 1, Integer.MAX_VALUE));
    Assertions.assertEquals(
        "Parameter ticks must be between 1 and 2147483647 but was 0.", exception.getMessage());
  }

  @Test
  @DisplayName("Falls back only for an absent or null integer")
  void fallsBackOnlyForAnAbsentOrNullInteger() {
    Assertions.assertEquals(
        7, Parameters.optionalBoundedInt(params("{}"), "ticks", 7, 1, Integer.MAX_VALUE));
    Assertions.assertEquals(
        7,
        Parameters.optionalBoundedInt(
            params("{\"ticks\":null}"), "ticks", 7, 1, Integer.MAX_VALUE));
    Assertions.assertNull(Parameters.boxedBoundedInt(params("{}"), "ticks", 1, Integer.MAX_VALUE));
  }

  @Test
  @DisplayName("Resolves an enum value in any case and with surrounding spaces")
  void resolvesAnEnumValueInAnyCase() {
    Assertions.assertEquals(
        ImageFormat.JPEG,
        Parameters.optionalEnum(params("format", " Jpeg "), "format", ImageFormat.PNG));
    Assertions.assertEquals(
        ImageFormat.PNG, Parameters.optionalEnum(params("{}"), "format", ImageFormat.PNG));
    Assertions.assertNull(Parameters.boxedEnum(params("{}"), "format", ImageFormat.class));
  }

  @Test
  @DisplayName("Lists the allowed values of an unknown enum value")
  void listsTheAllowedValuesOfAnUnknownEnumValue() {
    InvalidParameterException exception =
        Assertions.assertThrows(
            InvalidParameterException.class,
            () -> Parameters.boxedEnum(params("format", "gif"), "format", ImageFormat.class));
    Assertions.assertEquals(
        "Parameter format must be one of png, jpeg, webp, auto but was gif.",
        exception.getMessage());
  }

  @Test
  @DisplayName("Reads a block position and names a missing coordinate with its subject")
  void readsABlockPositionAndNamesAMissingCoordinate() {
    Assertions.assertEquals(
        new BlockPositionSnapshot(-4, 64, 7),
        Parameters.blockPositionOf("Parameter position", params("{\"x\":-4,\"y\":64,\"z\":7}")));

    InvalidParameterException exception =
        Assertions.assertThrows(
            InvalidParameterException.class,
            () -> Parameters.blockPositionOf("Parameter position", params("{\"x\":-4,\"y\":64}")));
    Assertions.assertEquals("Parameter position needs the field z.", exception.getMessage());
  }

  @Test
  @DisplayName("Refuses a fractional block coordinate with the coordinate in the message")
  void refusesAFractionalBlockCoordinate() {
    InvalidParameterException exception =
        Assertions.assertThrows(
            InvalidParameterException.class,
            () ->
                Parameters.blockPositionOf(
                    "Parameter position", params("{\"x\":-4.5,\"y\":64,\"z\":7}")));
    Assertions.assertEquals("Parameter position.x must be a whole number.", exception.getMessage());
  }

  @Test
  @DisplayName("Reads a fractional position with every coordinate")
  void readsAFractionalPosition() {
    Assertions.assertEquals(
        new PositionSnapshot(1.5, 2, -3.25),
        Parameters.positionOf("Parameter position", params("{\"x\":1.5,\"y\":2,\"z\":-3.25}")));
  }
}
