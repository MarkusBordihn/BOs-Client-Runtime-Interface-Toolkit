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

package de.markusbordihn.clientruntimeinterfacetoolkit.action;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CameraTurnSchedule;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.TurnOffset;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.CameraTurnCurve;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

public final class CameraTurnTracker {

  private final Map<String, TurnInProgress> turnsBySession = new LinkedHashMap<>();

  public void schedule(String sessionId, CameraTurnSchedule turn) {
    this.turnsBySession.put(sessionId, new TurnInProgress(turn));
  }

  public void advance(Consumer<InputDelivery> deliver) {
    Iterator<TurnInProgress> turns = this.turnsBySession.values().iterator();
    while (turns.hasNext()) {
      TurnInProgress turn = turns.next();
      turn.elapsedTicks++;
      turn.stepTo(turn.elapsedTicks, deliver);
      if (turn.finished()) {
        turns.remove();
      }
    }
  }

  public void frame(float partialTick, Consumer<InputDelivery> deliver) {
    for (TurnInProgress turn : this.turnsBySession.values()) {
      turn.stepTo(turn.elapsedTicks + (double) partialTick, deliver);
    }
  }

  public void cancelSession(String sessionId) {
    this.turnsBySession.remove(sessionId);
  }

  public void cancelAll() {
    this.turnsBySession.clear();
  }

  private static final class TurnInProgress {

    private final CameraTurnSchedule schedule;
    private int elapsedTicks;
    private double reachedTicks;
    private double deliveredYawTurnUnits;
    private double deliveredPitchTurnUnits;

    private TurnInProgress(CameraTurnSchedule schedule) {
      this.schedule = schedule;
    }

    private void stepTo(double ticks, Consumer<InputDelivery> deliver) {
      if (ticks <= this.reachedTicks) {
        return;
      }

      this.reachedTicks = ticks;
      TurnOffset offset =
          CameraTurnCurve.offsetAt(this.schedule, Math.min(1.0d, ticks / this.schedule.ticks()));
      double yawStep = offset.yawTurnUnits() - this.deliveredYawTurnUnits;
      double pitchStep = offset.pitchTurnUnits() - this.deliveredPitchTurnUnits;
      this.deliveredYawTurnUnits = offset.yawTurnUnits();
      this.deliveredPitchTurnUnits = offset.pitchTurnUnits();
      if (yawStep != 0.0d || pitchStep != 0.0d) {
        deliver.accept(new InputDelivery.TurnPlayer(yawStep, pitchStep));
      }
    }

    private boolean finished() {
      return this.elapsedTicks >= this.schedule.ticks();
    }
  }
}
