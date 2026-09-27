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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import java.util.Optional;

public record StateBundle(
    Optional<Player> player,
    Optional<Hotbar> hotbar,
    Optional<Inventory> inventory,
    Optional<Target> target,
    Optional<World> world,
    Optional<Screen> screen,
    Optional<Window> window,
    Optional<Cursor> cursor,
    Optional<Presentation> presentation,
    Optional<Profile> profile) {

  public static StateBundle from(JsonValue value) {
    return new StateBundle(
        value.find("player").map(Player::from),
        value.find("hotbar").map(Hotbar::from),
        value.find("inventory").map(Inventory::from),
        value.find("target").map(Target::from),
        value.find("world").map(World::from),
        value.find("screen").map(Screen::from),
        value.find("window").map(Window::from),
        value.find("cursor").map(Cursor::from),
        value.find("presentation").map(Presentation::from),
        value.find("profile").map(Profile::from));
  }
}
