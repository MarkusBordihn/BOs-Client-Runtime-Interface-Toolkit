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

package de.markusbordihn.clientruntimeinterfacetoolkit.coop;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTeleportRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeRequest;

public final class CoopRequestValidator {

  public static final double MAX_HORIZONTAL_DISTANCE = 3.0E7d;
  public static final double MAX_VERTICAL_DISTANCE = 1.0E4d;

  private CoopRequestValidator() {}

  public static String refusalFor(CoopRequest request) {
    if (request instanceof CoopTeleportRequest teleport) {
      return teleportRefusal(teleport);
    }

    if (request instanceof CoopGiveRequest give) {
      return giveRefusal(give);
    }

    if (request instanceof CoopTimeRequest time) {
      return timeRefusal(time);
    }

    return null;
  }

  private static String teleportRefusal(CoopTeleportRequest teleport) {
    if (!withinHorizontal(teleport.x()) || !withinHorizontal(teleport.z())) {
      return "x and z must stay within " + MAX_HORIZONTAL_DISTANCE + " blocks of the origin.";
    }

    if (!Double.isFinite(teleport.y()) || Math.abs(teleport.y()) > MAX_VERTICAL_DISTANCE) {
      return "y must stay within " + MAX_VERTICAL_DISTANCE + " blocks of the origin.";
    }

    return null;
  }

  private static boolean withinHorizontal(double coordinate) {
    return Double.isFinite(coordinate) && Math.abs(coordinate) <= MAX_HORIZONTAL_DISTANCE;
  }

  private static String giveRefusal(CoopGiveRequest give) {
    if (give.itemId().isBlank()) {
      return "itemId must not be blank.";
    }

    if (give.count() < 1 || give.count() > CoopGiveRequest.MAX_COUNT) {
      return "count must be between 1 and " + CoopGiveRequest.MAX_COUNT + ".";
    }

    return null;
  }

  private static String timeRefusal(CoopTimeRequest time) {
    if (time.dayTime() < 0 || time.dayTime() > CoopTimeRequest.MAX_DAY_TIME) {
      return "dayTime must be between 0 and " + CoopTimeRequest.MAX_DAY_TIME + ".";
    }

    return null;
  }
}
