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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import java.util.List;
import java.util.Optional;

public record Entity(
    String uuid,
    String type,
    Optional<String> customName,
    boolean customNameVisible,
    Position position,
    Rotation rotation,
    double headYaw,
    EntityBounds boundingBox,
    double eyeHeight,
    String pose,
    boolean invisible,
    boolean onFire,
    Optional<Double> health,
    Optional<Double> maxHealth,
    Optional<String> vehicle,
    List<String> passengers,
    double distance,
    boolean targeted) {

  public static Entity from(JsonValue value) {
    return new Entity(
        value.string("uuid"),
        value.string("type"),
        value.optionalString("customName"),
        value.flag("customNameVisible"),
        Position.from(value.get("position")),
        Rotation.from(value.get("rotation")),
        value.number("headYaw"),
        EntityBounds.from(value.get("boundingBox")),
        value.number("eyeHeight"),
        value.string("pose"),
        value.flag("invisible"),
        value.flag("onFire"),
        value.find("health").map(JsonValue::asDouble),
        value.find("maxHealth").map(JsonValue::asDouble),
        value.optionalString("vehicle"),
        value.list("passengers").stream().map(JsonValue::asString).toList(),
        value.number("distance"),
        value.flag("targeted"));
  }
}
