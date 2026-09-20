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
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

public final class CameraTurnTracker {

  private final Map<String, TurnInProgress> turnsBySession = new LinkedHashMap<>();

  public void schedule(String sessionId, CameraTurnSchedule turn, Consumer<InputDelivery> deliver) {
    TurnInProgress started = new TurnInProgress(turn);
    this.turnsBySession.put(sessionId, started);
    deliver.accept(started.nextStep());
    if (started.finished()) {
      this.turnsBySession.remove(sessionId);
    }
  }

  public void advance(Consumer<InputDelivery> deliver) {
    Iterator<TurnInProgress> turns = this.turnsBySession.values().iterator();
    while (turns.hasNext()) {
      TurnInProgress turn = turns.next();
      deliver.accept(turn.nextStep());
      if (turn.finished()) {
        turns.remove();
      }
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
    private int deliveredSteps;
    private double deliveredYawTurnUnits;
    private double deliveredPitchTurnUnits;

    private TurnInProgress(CameraTurnSchedule schedule) {
      this.schedule = schedule;
    }

    private InputDelivery nextStep() {
      this.deliveredSteps++;
      double yawTarget =
          this.schedule.totalYawTurnUnits() * this.deliveredSteps / this.schedule.ticks();
      double pitchTarget =
          this.schedule.totalPitchTurnUnits() * this.deliveredSteps / this.schedule.ticks();
      InputDelivery step =
          new InputDelivery.TurnPlayer(
              yawTarget - this.deliveredYawTurnUnits, pitchTarget - this.deliveredPitchTurnUnits);
      this.deliveredYawTurnUnits = yawTarget;
      this.deliveredPitchTurnUnits = pitchTarget;
      return step;
    }

    private boolean finished() {
      return this.deliveredSteps >= this.schedule.ticks();
    }
  }
}
