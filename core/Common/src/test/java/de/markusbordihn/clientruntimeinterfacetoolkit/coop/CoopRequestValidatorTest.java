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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopPlayerStateRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTeleportRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeRequest;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class CoopRequestValidatorTest {

  private static Stream<CoopRequest> acceptedRequests() {
    return Stream.of(
        CoopPlayerStateRequest.INSTANCE,
        new CoopTeleportRequest(0.0d, 0.0d, 0.0d),
        new CoopTeleportRequest(
            CoopRequestValidator.MAX_HORIZONTAL_DISTANCE,
            CoopRequestValidator.MAX_VERTICAL_DISTANCE,
            -CoopRequestValidator.MAX_HORIZONTAL_DISTANCE),
        new CoopGiveRequest("minecraft:stone", 1),
        new CoopGiveRequest("minecraft:stone", CoopGiveRequest.MAX_COUNT),
        new CoopTimeRequest(0L),
        new CoopTimeRequest(CoopTimeRequest.MAX_DAY_TIME));
  }

  private static Stream<CoopRequest> refusedRequests() {
    return Stream.of(
        new CoopTeleportRequest(CoopRequestValidator.MAX_HORIZONTAL_DISTANCE + 1.0d, 0.0d, 0.0d),
        new CoopTeleportRequest(0.0d, 0.0d, -CoopRequestValidator.MAX_HORIZONTAL_DISTANCE - 1.0d),
        new CoopTeleportRequest(0.0d, CoopRequestValidator.MAX_VERTICAL_DISTANCE + 1.0d, 0.0d),
        new CoopTeleportRequest(Double.NaN, 0.0d, 0.0d),
        new CoopTeleportRequest(0.0d, Double.POSITIVE_INFINITY, 0.0d),
        new CoopTeleportRequest(0.0d, 0.0d, Double.NEGATIVE_INFINITY),
        new CoopGiveRequest("   ", 1),
        new CoopGiveRequest("minecraft:stone", 0),
        new CoopGiveRequest("minecraft:stone", CoopGiveRequest.MAX_COUNT + 1),
        new CoopTimeRequest(-1L),
        new CoopTimeRequest(CoopTimeRequest.MAX_DAY_TIME + 1L));
  }

  @ParameterizedTest
  @MethodSource("acceptedRequests")
  @DisplayName("A request within its bounds is accepted")
  void requestWithinItsBoundsIsAccepted(CoopRequest request) {
    Assertions.assertNull(CoopRequestValidator.refusalFor(request));
  }

  @ParameterizedTest
  @MethodSource("refusedRequests")
  @DisplayName("A request outside its bounds is refused")
  void requestOutsideItsBoundsIsRefused(CoopRequest request) {
    Assertions.assertNotNull(CoopRequestValidator.refusalFor(request));
  }

  @Test
  @DisplayName("A refusal names the field to correct and never the value that was sent")
  void refusalNamesTheField() {
    String refusal = CoopRequestValidator.refusalFor(new CoopGiveRequest("minecraft:stone", 99));

    Assertions.assertTrue(refusal.contains("count"));
    Assertions.assertFalse(refusal.contains("99"));
  }
}
