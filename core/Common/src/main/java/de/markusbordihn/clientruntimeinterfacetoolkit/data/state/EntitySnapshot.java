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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.state;

import java.util.List;
import java.util.Objects;

public record EntitySnapshot(
    String uuid,
    String type,
    String customName,
    boolean customNameVisible,
    PositionSnapshot position,
    RotationSnapshot rotation,
    float headYaw,
    EntityBoundsSnapshot boundingBox,
    double eyeHeight,
    String pose,
    boolean invisible,
    boolean onFire,
    Float health,
    Float maxHealth,
    String vehicle,
    List<String> passengers,
    double distance,
    boolean targeted) {

  public EntitySnapshot {
    Objects.requireNonNull(uuid, "uuid");
    Objects.requireNonNull(type, "type");
    Objects.requireNonNull(position, "position");
    Objects.requireNonNull(rotation, "rotation");
    Objects.requireNonNull(boundingBox, "boundingBox");
    Objects.requireNonNull(pose, "pose");
    passengers = List.copyOf(passengers);
  }
}
