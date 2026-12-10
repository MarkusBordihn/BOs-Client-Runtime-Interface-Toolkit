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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.contract;

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.of;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.BOOLEAN;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.INTEGER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.STRING;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.lifecycle.SavedWorldAvailability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.GameMode;

public enum SavedWorldField implements ShapeField {
  LEVEL_ID(of(STRING).noting("The save folder, unique among the saved worlds.")),
  LEVEL_NAME(of(STRING).noting("The name shown in the world list; two worlds may share it.")),
  LAST_PLAYED_EPOCH_MILLIS(of(INTEGER)),
  GAME_MODE(of(STRING).allowing(GameMode.class)),
  HARDCORE(of(BOOLEAN)),
  CHEATS(of(BOOLEAN)),
  EXPERIMENTAL(
      of(BOOLEAN)
          .noting(
              "Opening it asks to confirm the experimental settings, which the toolkit answers"
                  + " only with confirm_experimental_world_warning=true.")),
  VERSION_NAME(of(STRING).noting("The game version that saved the world last.")),
  AVAILABILITY(
      of(STRING)
          .allowing(SavedWorldAvailability.class)
          .noting("world.open refuses every value except openable."));

  public static final ObjectShape SHAPE = ObjectShape.of(ShapeName.SAVED_WORLD, values());

  private final FieldContract contract;

  SavedWorldField(FieldContract field) {
    this.contract = field.named(WireNamed.camelCaseOf(this.name()));
  }

  @Override
  public FieldContract contract() {
    return this.contract;
  }
}
