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

package de.markusbordihn.clientruntimeinterfacetoolkit.input;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CameraTurnSchedule;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.Easing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.TurnOffset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.TurnPath;
import java.util.Objects;
import java.util.SplittableRandom;

public final class CameraTurnCurve {

  public static final double MAX_BEND_DEGREES = 6.0d;
  public static final double MAX_OVERSHOOT_DEGREES = 2.0d;
  public static final double TREMOR_DEGREES = 0.08d;

  private static final double BEND_PER_TURN = 0.08d;
  private static final double MIN_BEND_SCALE = 0.6d;
  private static final double OVERSHOOT_PER_TURN = 0.04d;
  private static final double SETTLE_START = 0.82d;
  private static final double MINOR_AXIS_FINISH = 0.8d;
  private static final double TICKS_PER_SECOND = 20.0d;
  private static final double SLOW_TREMOR_HERTZ = 1.3d;
  private static final double FAST_TREMOR_HERTZ = 3.1d;
  private static final double FAST_TREMOR_SHARE = 0.5d;

  private CameraTurnCurve() {}

  public static TurnOffset offsetAt(CameraTurnSchedule schedule, double linearProgress) {
    if (linearProgress >= 1.0d) {
      return new TurnOffset(schedule.totalYawTurnUnits(), schedule.totalPitchTurnUnits());
    }

    double progress = Math.max(0.0d, linearProgress);
    if (schedule.path() == TurnPath.STRAIGHT) {
      double eased = EasingCurves.eased(schedule.easing(), progress);
      return withinPitchLimits(
          schedule,
          schedule.totalYawTurnUnits() * eased,
          schedule.totalPitchTurnUnits() * eased);
    }

    return naturalOffsetAt(schedule, progress);
  }

  private static TurnOffset naturalOffsetAt(CameraTurnSchedule schedule, double progress) {
    double yaw = schedule.totalYawTurnUnits();
    double pitch = schedule.totalPitchTurnUnits();
    double distance = Math.hypot(yaw, pitch);
    if (distance == 0.0d) {
      return new TurnOffset(0.0d, 0.0d);
    }

    // Seeded from the turn itself, so a scene replays the same curve on every take.
    SplittableRandom random = new SplittableRandom(Objects.hash(yaw, pitch, schedule.ticks()));
    boolean yawLeads = Math.abs(yaw) >= Math.abs(pitch);
    double yawProgress =
        yawLeads
            ? leadingAxisProgress(schedule.easing(), yaw, progress)
            : trailingAxisProgress(schedule.easing(), progress);
    double pitchProgress =
        yawLeads
            ? trailingAxisProgress(schedule.easing(), progress)
            : leadingAxisProgress(schedule.easing(), pitch, progress);

    double side = random.nextBoolean() ? 1.0d : -1.0d;
    double scale = MIN_BEND_SCALE + (1.0d - MIN_BEND_SCALE) * random.nextDouble();
    double bend =
        side
            * scale
            * Math.min(
                distance * BEND_PER_TURN, CameraTurn.turnUnitsForDegrees(MAX_BEND_DEGREES))
            * Math.sin(Math.PI * progress);

    double seconds = progress * schedule.ticks() / TICKS_PER_SECOND;
    double tremorFade = Math.sin(Math.PI * progress);
    double yawTremor = tremor(random, seconds) * tremorFade;
    double pitchTremor = tremor(random, seconds) * tremorFade;

    return withinPitchLimits(
        schedule,
        yaw * yawProgress - pitch / distance * bend + yawTremor,
        pitch * pitchProgress + yaw / distance * bend + pitchTremor);
  }

  private static double leadingAxisProgress(Easing easing, double axisTotal, double progress) {
    double overshoot =
        Math.min(
            OVERSHOOT_PER_TURN,
            CameraTurn.turnUnitsForDegrees(MAX_OVERSHOOT_DEGREES) / Math.abs(axisTotal));
    if (progress < SETTLE_START) {
      return (1.0d + overshoot) * EasingCurves.eased(easing, progress / SETTLE_START);
    }

    double settleProgress = (progress - SETTLE_START) / (1.0d - SETTLE_START);
    return 1.0d + overshoot * (1.0d - EasingCurves.eased(Easing.EASE_IN_OUT, settleProgress));
  }

  private static double trailingAxisProgress(Easing easing, double progress) {
    return EasingCurves.eased(easing, Math.min(1.0d, progress / MINOR_AXIS_FINISH));
  }

  private static double tremor(SplittableRandom random, double seconds) {
    double slowPhase = random.nextDouble() * 2.0d * Math.PI;
    double fastPhase = random.nextDouble() * 2.0d * Math.PI;
    double wave =
        Math.sin(2.0d * Math.PI * SLOW_TREMOR_HERTZ * seconds + slowPhase)
            + FAST_TREMOR_SHARE
                * Math.sin(2.0d * Math.PI * FAST_TREMOR_HERTZ * seconds + fastPhase);
    return CameraTurn.turnUnitsForDegrees(TREMOR_DEGREES) * wave / (1.0d + FAST_TREMOR_SHARE);
  }

  // Entity.turn clamps the pitch, so a curve leaving -90 to 90 would lose the clamped part.
  private static TurnOffset withinPitchLimits(
      CameraTurnSchedule schedule, double yawTurnUnits, double pitchTurnUnits) {
    double pitchDegrees =
        CameraTurn.clampedPitchDegrees(
            schedule.startPitchDegrees()
                + pitchTurnUnits * CameraTurn.VANILLA_DEGREES_PER_TURN_UNIT);
    return new TurnOffset(
        yawTurnUnits,
        CameraTurn.turnUnitsForDegrees(pitchDegrees - schedule.startPitchDegrees()));
  }
}
