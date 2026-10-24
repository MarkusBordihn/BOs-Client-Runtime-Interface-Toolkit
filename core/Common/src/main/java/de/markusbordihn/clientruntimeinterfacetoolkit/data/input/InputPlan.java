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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.input;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import java.util.List;

public record InputPlan(
    List<InputDelivery> deliveries,
    List<HeldInput> holds,
    CursorSnapshot cursor,
    GuiTarget target,
    CameraTurnSchedule turn,
    CameraAim aim,
    CursorGlide glide,
    ApiError refusal) {

  public static final InputPlan EMPTY =
      new InputPlan(List.of(), List.of(), null, null, null, null, null, null);

  public InputPlan {
    deliveries = List.copyOf(deliveries);
    holds = List.copyOf(holds);
  }

  public static InputPlan of(InputDelivery... deliveries) {
    return of(List.of(deliveries));
  }

  public static InputPlan of(List<InputDelivery> deliveries) {
    return new InputPlan(deliveries, List.of(), null, null, null, null, null, null);
  }

  public static InputPlan refusedWith(ApiError refusal) {
    return new InputPlan(List.of(), List.of(), null, null, null, null, null, refusal);
  }

  public boolean isRefused() {
    return this.refusal != null;
  }

  public InputPlan withHolds(List<HeldInput> holds) {
    return new InputPlan(
        this.deliveries,
        holds,
        this.cursor,
        this.target,
        this.turn,
        this.aim,
        this.glide,
        this.refusal);
  }

  public InputPlan withCursor(CursorSnapshot cursor) {
    return new InputPlan(
        this.deliveries,
        this.holds,
        cursor,
        this.target,
        this.turn,
        this.aim,
        this.glide,
        this.refusal);
  }

  public InputPlan withTarget(GuiTarget target) {
    return new InputPlan(
        this.deliveries,
        this.holds,
        this.cursor,
        target,
        this.turn,
        this.aim,
        this.glide,
        this.refusal);
  }

  public InputPlan withAim(CameraAim aim) {
    return new InputPlan(
        this.deliveries,
        this.holds,
        this.cursor,
        this.target,
        this.turn,
        aim,
        this.glide,
        this.refusal);
  }

  public InputPlan withTurn(CameraTurnSchedule turn) {
    return new InputPlan(
        this.deliveries,
        this.holds,
        this.cursor,
        this.target,
        turn,
        this.aim,
        this.glide,
        this.refusal);
  }

  public InputPlan withGlide(CursorGlide glide) {
    return new InputPlan(
        this.deliveries,
        this.holds,
        this.cursor,
        this.target,
        this.turn,
        this.aim,
        glide,
        this.refusal);
  }
}
