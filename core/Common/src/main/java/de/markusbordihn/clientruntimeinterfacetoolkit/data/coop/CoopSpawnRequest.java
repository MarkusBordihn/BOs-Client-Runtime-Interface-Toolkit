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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.coop;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import java.util.Objects;

public record CoopSpawnRequest(
    String entityType,
    double x,
    double y,
    double z,
    float yaw,
    float pitch,
    String nbt,
    boolean noAi)
    implements CoopRequest {

  public static final String FIXTURE_TAG = Constants.MOD_ID + ".fixture";
  public static final int MAX_FIXTURES_PER_LEVEL = 256;
  public static final String NO_NBT = "";

  public CoopSpawnRequest {
    Objects.requireNonNull(entityType, "entityType");
    Objects.requireNonNull(nbt, "nbt");
  }

  public CoopSpawnRequest(String entityType, double x, double y, double z, boolean noAi) {
    this(entityType, x, y, z, 0.0f, 0.0f, NO_NBT, noAi);
  }

  @Override
  public CoopRequestType type() {
    return CoopRequestType.SPAWN;
  }
}
