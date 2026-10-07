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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Position;
import java.util.Objects;
import java.util.Optional;

public record EntitySpawn(
    String type, Position position, float yaw, float pitch, Optional<String> nbt, boolean noAi) {

  public static final float MAXIMUM_PITCH = 90.0f;

  public EntitySpawn {
    Objects.requireNonNull(type, "type");
    Objects.requireNonNull(position, "position");
    Objects.requireNonNull(nbt, "nbt");
    if (type.isBlank()) {
      throw new IllegalArgumentException("An entity spawn needs an entity type.");
    }
    if (!Float.isFinite(yaw) || !Float.isFinite(pitch) || Math.abs(pitch) > MAXIMUM_PITCH) {
      throw new IllegalArgumentException(
          "A yaw must be finite and a pitch within -90 and 90 degrees, not "
              + yaw
              + " and "
              + pitch
              + ".");
    }
    if (nbt.isPresent() && nbt.get().isBlank()) {
      throw new IllegalArgumentException("Entity NBT must not be blank.");
    }
  }

  public static EntitySpawn of(String type, double x, double y, double z) {
    return of(type, new Position(x, y, z));
  }

  public static EntitySpawn of(String type, Position position) {
    return new EntitySpawn(type, position, 0.0f, 0.0f, Optional.empty(), false);
  }

  public EntitySpawn withRotation(float yaw, float pitch) {
    return new EntitySpawn(this.type, this.position, yaw, pitch, this.nbt, this.noAi);
  }

  public EntitySpawn withNbt(String nbt) {
    return new EntitySpawn(
        this.type, this.position, this.yaw, this.pitch, Optional.of(nbt), this.noAi);
  }

  public EntitySpawn withNoAi(boolean noAi) {
    return new EntitySpawn(this.type, this.position, this.yaw, this.pitch, this.nbt, noAi);
  }
}
