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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures.params;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.CameraLookAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ClientAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiClickAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiDragAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiHoverAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiTypeAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.HotbarSelectAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.KeyInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseButtonAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseScrollAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ReleaseAllAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.TextInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetRole;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorDefaults;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorMotion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.Easing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyModifier;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseButton;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ActionParserTest {

  private static final double TOLERANCE = 1.0e-9d;
  private static final CursorDefaults GLIDING_DEFAULTS =
      new CursorDefaults(8, CursorPath.NATURAL);
  private static final CursorMotion UNREQUESTED_JUMP =
      new CursorMotion(0, Easing.LINEAR, CursorPath.STRAIGHT, false);

  private static ClientAction mouseMove(JsonObject params) {
    return ActionParser.mouseMove(params, CursorDefaults.NONE);
  }

  private static ClientAction guiClick(JsonObject params) {
    return ActionParser.guiClick(params, CursorDefaults.NONE);
  }

  private static ClientAction guiDrag(JsonObject params) {
    return ActionParser.guiDrag(params, CursorDefaults.NONE);
  }

  private static ClientAction guiHover(JsonObject params) {
    return ActionParser.guiHover(params, CursorDefaults.NONE);
  }

  @Test
  @DisplayName("Reads a key name, lowercases it and resolves its code")
  void readsAKeyName() {
    KeyInputAction action = (KeyInputAction) ActionParser.keyInput(params("{\"key\":\"E\"}"));

    Assertions.assertEquals("e", action.keyName());
    Assertions.assertEquals(KeyNames.glfwCodeOf("e"), action.keyCode());
    Assertions.assertEquals(KeyAction.TAP, action.keyAction());
    Assertions.assertEquals(List.of(), action.modifiers());
    Assertions.assertEquals(0, action.holdTicks());
  }

  @Test
  @DisplayName("Keeps an unknown key name so the router can name it in the refusal")
  void keepsAnUnknownKeyName() {
    KeyInputAction action =
        (KeyInputAction) ActionParser.keyInput(params("{\"key\":\"nonexistent\"}"));

    Assertions.assertEquals(KeyNames.UNKNOWN_GLFW_KEY_CODE, action.keyCode());
  }

  @Test
  @DisplayName("Reads a key binding name unchanged and leaves its code unresolved")
  void readsAKeyBindingName() {
    KeyInputAction action =
        (KeyInputAction) ActionParser.keyInput(params("{\"binding\":\"key.chat\"}"));

    Assertions.assertEquals("key.chat", action.keyName());
    Assertions.assertEquals(KeySource.BINDING, action.keySource());
    Assertions.assertEquals(KeyNames.UNKNOWN_GLFW_KEY_CODE, action.keyCode());
  }

  @Test
  @DisplayName("Keeps the case of a key binding name")
  void keepsTheCaseOfAKeyBindingName() {
    KeyInputAction action =
        (KeyInputAction) ActionParser.keyInput(params("{\"binding\":\"key.hotbar.Add\"}"));

    Assertions.assertEquals("key.hotbar.Add", action.keyName());
  }

  @Test
  @DisplayName("Refuses a key and a binding together")
  void refusesAKeyAndABindingTogether() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> ActionParser.keyInput(params("{\"key\":\"t\",\"binding\":\"key.chat\"}")));
  }

  @Test
  @DisplayName("Marks a physical key as such")
  void marksAPhysicalKeyAsSuch() {
    KeyInputAction action = (KeyInputAction) ActionParser.keyInput(params("{\"key\":\"e\"}"));

    Assertions.assertEquals(KeySource.PHYSICAL, action.keySource());
  }

  @Test
  @DisplayName("Reads the modifiers of a key input")
  void readsTheModifiersOfAKeyInput() {
    KeyInputAction action =
        (KeyInputAction)
            ActionParser.keyInput(params("{\"key\":\"e\",\"modifiers\":[\"shift\",\"CTRL\"]}"));

    Assertions.assertEquals(List.of(KeyModifier.SHIFT, KeyModifier.CONTROL), action.modifiers());
  }

  @Test
  @DisplayName("Refuses an unknown modifier")
  void refusesAnUnknownModifier() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> ActionParser.keyInput(params("{\"key\":\"e\",\"modifiers\":[\"meta\"]}")));
  }

  @Test
  @DisplayName("Refuses a key input without a key and without a binding")
  void refusesAMissingKey() {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> ActionParser.keyInput(params("{}")));
  }

  @Test
  @DisplayName("Refuses a key action that is not press, release or tap")
  void refusesAnUnknownKeyAction() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> ActionParser.keyInput(params("{\"key\":\"e\",\"action\":\"hold\"}")));
  }

  @Test
  @DisplayName("Accepts hold ticks together with a press")
  void acceptsHoldTicksWithAPress() {
    KeyInputAction action =
        (KeyInputAction)
            ActionParser.keyInput(params("{\"key\":\"e\",\"action\":\"press\",\"holdTicks\":20}"));

    Assertions.assertEquals(20, action.holdTicks());
    Assertions.assertFalse(action.batchable());
  }

  @Test
  @DisplayName("Refuses hold ticks without a press")
  void refusesHoldTicksWithoutAPress() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> ActionParser.keyInput(params("{\"key\":\"e\",\"holdTicks\":20}")));
  }

  @Test
  @DisplayName("Refuses hold ticks beyond the maximum")
  void refusesTooManyHoldTicks() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () ->
            ActionParser.keyInput(
                params(
                    "{\"key\":\"e\",\"action\":\"press\",\"holdTicks\":"
                        + (ActionParser.MAX_HOLD_TICKS + 1)
                        + "}")));
  }

  @Test
  @DisplayName("Strips control characters from typed text")
  void stripsControlCharactersFromText() {
    TextInputAction action =
        (TextInputAction) ActionParser.textInput(params("{\"text\":\"ab\\nc\\u0007\"}"));

    Assertions.assertEquals("abc", action.text());
  }

  @Test
  @DisplayName("Refuses text beyond the maximum length")
  void refusesTooLongText() {
    String text = "x".repeat(TextInputAction.MAX_CODE_POINTS + 1);

    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> ActionParser.textInput(params("{\"text\":\"" + text + "\"}")));
  }

  @Test
  @DisplayName("Reads an absolute mouse move by default")
  void readsAnAbsoluteMouseMove() {
    MouseMoveAction action =
        (MouseMoveAction) mouseMove(params("{\"x\":12.5,\"y\":34}"));

    Assertions.assertEquals(MoveMode.ABSOLUTE, action.mode());
    Assertions.assertEquals(12.5d, action.x(), TOLERANCE);
    Assertions.assertEquals(34.0d, action.y(), TOLERANCE);
  }

  @Test
  @DisplayName("Accepts dx and dy as well as x and y for a relative mouse move")
  void acceptsBothAxisNamesForARelativeMove() {
    MouseMoveAction withDeltaNames =
        (MouseMoveAction)
            mouseMove(params("{\"mode\":\"relative\",\"dx\":3,\"dy\":-4}"));
    MouseMoveAction withAxisNames =
        (MouseMoveAction)
            mouseMove(params("{\"mode\":\"relative\",\"x\":3,\"y\":-4}"));

    Assertions.assertEquals(withDeltaNames, withAxisNames);
  }

  @Test
  @DisplayName("Jumps unless a mouse move asks to glide")
  void jumpsUnlessAMouseMoveGlides() {
    MouseMoveAction jump = (MouseMoveAction) mouseMove(params("{\"x\":1,\"y\":2}"));
    MouseMoveAction glide =
        (MouseMoveAction)
            mouseMove(
                params("{\"x\":1,\"y\":2,\"durationTicks\":12,\"easing\":\"ease_in_out\"}"));

    Assertions.assertEquals(UNREQUESTED_JUMP, jump.motion());
    Assertions.assertEquals(new CursorMotion(12, Easing.EASE_IN_OUT), glide.motion());
    Assertions.assertFalse(glide.batchable());
  }

  @Test
  @DisplayName("Glides by the profile defaults when a move gives no duration")
  void glidesByTheProfileDefaults() {
    MouseMoveAction action =
        (MouseMoveAction) ActionParser.mouseMove(params("{\"x\":1,\"y\":2}"), GLIDING_DEFAULTS);

    Assertions.assertEquals(
        new CursorMotion(8, Easing.EASE_IN_OUT, CursorPath.NATURAL, false), action.motion());
  }

  @Test
  @DisplayName("Keeps an explicit duration of 0 as a jump under a gliding profile")
  void keepsAnExplicitJump() {
    GuiClickAction action =
        (GuiClickAction)
            ActionParser.guiClick(params("{\"id\":\"w:1\",\"durationTicks\":0}"), GLIDING_DEFAULTS);

    Assertions.assertFalse(action.motion().glides());
    Assertions.assertTrue(action.motion().durationRequested());
  }

  @Test
  @DisplayName("Prefers a given path and easing over the profile defaults")
  void prefersAGivenPathAndEasing() {
    GuiHoverAction action =
        (GuiHoverAction)
            ActionParser.guiHover(
                params("{\"id\":\"w:1\",\"path\":\"straight\",\"easing\":\"linear\"}"),
                GLIDING_DEFAULTS);

    Assertions.assertEquals(
        new CursorMotion(8, Easing.LINEAR, CursorPath.STRAIGHT, false), action.motion());
  }

  @Test
  @DisplayName("Eases a natural path in and out unless an easing is given")
  void easesANaturalPath() {
    MouseMoveAction action =
        (MouseMoveAction)
            mouseMove(params("{\"x\":1,\"y\":2,\"durationTicks\":6,\"path\":\"natural\"}"));

    Assertions.assertEquals(
        new CursorMotion(6, Easing.EASE_IN_OUT, CursorPath.NATURAL, true), action.motion());
  }

  @Test
  @DisplayName("Reads a drag from a widget to a free position")
  void readsADragToAPosition() {
    GuiDragAction action =
        (GuiDragAction)
            guiDrag(
                params(
                    "{\"from\":{\"id\":\"slider\"},\"to\":{\"x\":40,\"y\":12},"
                        + "\"button\":\"right\"}"));

    Assertions.assertEquals(new WidgetTarget.ById("slider"), action.from());
    Assertions.assertEquals(new WidgetTarget.ByPosition(40.0d, 12.0d), action.to());
    Assertions.assertEquals(MouseButton.RIGHT, action.button());
    Assertions.assertEquals(UNREQUESTED_JUMP, action.motion());
  }

  @Test
  @DisplayName("Refuses a drag without a destination")
  void refusesADragWithoutADestination() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> guiDrag(params("{\"from\":{\"id\":\"slider\"}}")));
  }

  @Test
  @DisplayName("Refuses a glide longer than its limit")
  void refusesAGlideLongerThanItsLimit() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () ->
            mouseMove(
                params(
                    "{\"x\":1,\"y\":2,\"durationTicks\":"
                        + (CursorMotion.MAX_DURATION_TICKS + 1)
                        + "}")));
  }

  @Test
  @DisplayName("Refuses a mouse move without coordinates")
  void refusesAMouseMoveWithoutCoordinates() {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> mouseMove(params("{\"x\":1}")));
  }

  @Test
  @DisplayName("Refuses a coordinate that is not a finite number")
  void refusesANonFiniteCoordinate() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> mouseMove(params("{\"x\":\"left\",\"y\":2}")));
  }

  @Test
  @DisplayName("Defaults a mouse button to a left click at the current cursor")
  void defaultsAMouseButtonToALeftClick() {
    MouseButtonAction action = (MouseButtonAction) ActionParser.mouseButton(params("{}"));

    Assertions.assertEquals(MouseButton.LEFT, action.button());
    Assertions.assertEquals(MouseAction.CLICK, action.mouseAction());
    Assertions.assertFalse(action.hasPosition());
  }

  @Test
  @DisplayName("Refuses a mouse button position with only one coordinate")
  void refusesAHalfMouseButtonPosition() {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> ActionParser.mouseButton(params("{\"x\":10}")));
  }

  @Test
  @DisplayName("Reads a mouse button, its action and its position")
  void readsAMouseButton() {
    MouseButtonAction action =
        (MouseButtonAction)
            ActionParser.mouseButton(
                params("{\"button\":\"RIGHT\",\"action\":\"press\",\"x\":10,\"y\":20}"));

    Assertions.assertEquals(MouseButton.RIGHT, action.button());
    Assertions.assertEquals(MouseAction.PRESS, action.mouseAction());
    Assertions.assertTrue(action.hasPosition());
    Assertions.assertEquals(10.0d, action.x(), TOLERANCE);
    Assertions.assertEquals(20.0d, action.y(), TOLERANCE);
  }

  @Test
  @DisplayName("Reads a scroll delta")
  void readsAScrollDelta() {
    MouseScrollAction action =
        (MouseScrollAction) ActionParser.mouseScroll(params("{\"delta\":-2}"));

    Assertions.assertEquals(-2.0d, action.delta(), TOLERANCE);
  }

  @Test
  @DisplayName("Refuses a scroll without a delta")
  void refusesAScrollWithoutADelta() {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> ActionParser.mouseScroll(params("{}")));
  }

  @Test
  @DisplayName("Defaults a camera look to a relative turn without pitch")
  void defaultsACameraLookToARelativeTurn() {
    CameraLookAction action = (CameraLookAction) ActionParser.cameraLook(params("{\"yaw\":30}"));

    Assertions.assertEquals(MoveMode.RELATIVE, action.mode());
    Assertions.assertEquals(30.0d, action.yawDegrees(), TOLERANCE);
    Assertions.assertEquals(0.0d, action.pitchDegrees(), TOLERANCE);
    Assertions.assertFalse(action.looksAtPoint());
    Assertions.assertEquals(1, action.ticks());
  }

  @Test
  @DisplayName("Reads the tick count a camera look spreads its turn over")
  void readsTheTickCountOfACameraLook() {
    CameraLookAction action =
        (CameraLookAction)
            ActionParser.cameraLook(
                params("{\"lookAt\":{\"x\":10,\"y\":64,\"z\":-3},\"ticks\":20}"));

    Assertions.assertTrue(action.looksAtPoint());
    Assertions.assertEquals(20, action.ticks());
  }

  @Test
  @DisplayName("Refuses more ticks than a camera look allows")
  void refusesTooManyCameraLookTicks() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () ->
            ActionParser.cameraLook(
                params("{\"yaw\":30,\"ticks\":" + (CameraLookAction.MAX_TICKS + 1) + "}")));
  }

  @Test
  @DisplayName("Aims a camera look at the center of the block")
  void aimsACameraLookAtTheBlockCenter() {
    CameraLookAction action =
        (CameraLookAction)
            ActionParser.cameraLook(params("{\"lookAt\":{\"x\":10,\"y\":64,\"z\":-3}}"));

    Assertions.assertTrue(action.looksAtPoint());
    Assertions.assertEquals(new PositionSnapshot(10.5d, 64.5d, -2.5d), action.lookAt());
  }

  @Test
  @DisplayName("Aims a camera look at the center of a block face")
  void aimsACameraLookAtABlockFace() {
    CameraLookAction action =
        (CameraLookAction)
            ActionParser.cameraLook(
                params("{\"lookAt\":{\"x\":10,\"y\":64,\"z\":-3},\"face\":\"up\"}"));

    Assertions.assertEquals(new PositionSnapshot(10.5d, 65.0d, -2.5d), action.lookAt());
  }

  @Test
  @DisplayName("Keeps the fractions of a camera look point")
  void keepsTheFractionsOfACameraLookPoint() {
    CameraLookAction action =
        (CameraLookAction)
            ActionParser.cameraLook(params("{\"lookAtPoint\":{\"x\":-3.7,\"y\":64.25,\"z\":0.5}}"));

    Assertions.assertEquals(new PositionSnapshot(-3.7d, 64.25d, 0.5d), action.lookAt());
  }

  @Test
  @DisplayName("Refuses a fractional block position instead of truncating it")
  void refusesAFractionalBlockPosition() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> ActionParser.cameraLook(params("{\"lookAt\":{\"x\":-3.7,\"y\":64,\"z\":0}}")));
  }

  @Test
  @DisplayName("Refuses a face without a block position")
  void refusesAFaceWithoutABlockPosition() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> ActionParser.cameraLook(params("{\"yaw\":30,\"face\":\"up\"}")));
  }

  @Test
  @DisplayName("Refuses a block position combined with a point")
  void refusesABlockPositionCombinedWithAPoint() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () ->
            ActionParser.cameraLook(
                params(
                    "{\"lookAt\":{\"x\":1,\"y\":2,\"z\":3},"
                        + "\"lookAtPoint\":{\"x\":1,\"y\":2,\"z\":3}}")));
  }

  @Test
  @DisplayName("Refuses a block position without all three coordinates")
  void refusesAnIncompleteBlockPosition() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> ActionParser.cameraLook(params("{\"lookAt\":{\"x\":10,\"y\":64}}")));
  }

  @Test
  @DisplayName("Refuses a block position combined with an angle")
  void refusesABlockPositionCombinedWithAnAngle() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () ->
            ActionParser.cameraLook(
                params("{\"yaw\":30,\"lookAt\":{\"x\":10,\"y\":64,\"z\":-3}}")));
  }

  @Test
  @DisplayName("Refuses a move mode that is neither absolute nor relative")
  void refusesAnUnknownMoveMode() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> ActionParser.cameraLook(params("{\"mode\":\"orbit\",\"yaw\":30}")));
  }

  @Test
  @DisplayName("Defaults a player move to standing still for one tick")
  void defaultsAPlayerMoveToStandingStill() {
    PlayerMoveAction action = (PlayerMoveAction) ActionParser.playerMove(params("{}"));

    Assertions.assertEquals(0, action.forward());
    Assertions.assertEquals(0, action.strafe());
    Assertions.assertFalse(action.jump());
    Assertions.assertFalse(action.sneak());
    Assertions.assertFalse(action.sprint());
    Assertions.assertEquals(1, action.ticks());
  }

  @Test
  @DisplayName("Reads the directions and the flags of a player move")
  void readsAPlayerMove() {
    PlayerMoveAction action =
        (PlayerMoveAction)
            ActionParser.playerMove(
                params("{\"forward\":1,\"strafe\":-1,\"sprint\":true,\"ticks\":20}"));

    Assertions.assertEquals(1, action.forward());
    Assertions.assertEquals(-1, action.strafe());
    Assertions.assertTrue(action.sprint());
    Assertions.assertEquals(20, action.ticks());
  }

  @Test
  @DisplayName("Refuses a direction outside minus one to one")
  void refusesADirectionOutsideTheRange() {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> ActionParser.playerMove(params("{\"forward\":2}")));
  }

  @Test
  @DisplayName("Refuses more ticks than a player move may last")
  void refusesTooManyMoveTicks() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () ->
            ActionParser.playerMove(
                params("{\"ticks\":" + (PlayerMoveAction.MAX_TICKS + 1) + "}")));
  }

  @Test
  @DisplayName("Refuses a flag that is not a boolean")
  void refusesANonBooleanFlag() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> ActionParser.playerMove(params("{\"jump\":\"yes\"}")));
  }

  @Test
  @DisplayName("Reads a hotbar slot")
  void readsAHotbarSlot() {
    HotbarSelectAction action =
        (HotbarSelectAction) ActionParser.hotbarSelect(params("{\"slot\":8}"));

    Assertions.assertEquals(8, action.slot());
  }

  @Test
  @DisplayName("Refuses a hotbar slot outside the nine slots")
  void refusesAHotbarSlotOutsideTheRange() {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> ActionParser.hotbarSelect(params("{\"slot\":9}")));
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> ActionParser.hotbarSelect(params("{}")));
  }

  @Test
  @DisplayName("Ignores every parameter of a release")
  void ignoresEveryParameterOfARelease() {
    Assertions.assertSame(
        ReleaseAllAction.INSTANCE, ActionParser.releaseAll(params("{\"key\":\"e\"}")));
  }

  @Test
  @DisplayName("Treats a null parameter as an absent one")
  void treatsNullAsAbsent() {
    KeyInputAction action =
        (KeyInputAction) ActionParser.keyInput(params("{\"key\":\"e\",\"modifiers\":null}"));

    Assertions.assertEquals(List.of(), action.modifiers());
  }

  @Test
  @DisplayName("Reads a click target from a nested target object")
  void readsANestedClickTarget() {
    GuiClickAction action =
        (GuiClickAction) guiClick(params("{\"target\":{\"text\":\"Done\"}}"));

    Assertions.assertEquals(
        new WidgetTarget.ByText("Done", WidgetTarget.NO_INDEX), action.target());
  }

  @Test
  @DisplayName("Reads the index picking one of several widgets with the same label")
  void readsTheIndexOfAClickTarget() {
    GuiClickAction action =
        (GuiClickAction) guiClick(params("{\"text\":\"Reset\",\"index\":1}"));

    Assertions.assertEquals(new WidgetTarget.ByText("Reset", 1), action.target());
  }

  @Test
  @DisplayName("Reads a role target with an index and refuses an unknown role")
  void readsARoleTarget() {
    GuiClickAction action =
        (GuiClickAction) guiClick(params("{\"role\":\"checkbox\",\"index\":1}"));

    Assertions.assertEquals(new WidgetTarget.ByRole(WidgetRole.CHECKBOX, 1), action.target());
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> guiClick(params("{\"role\":\"toggle\"}")));
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> guiClick(params("{\"role\":\"button\",\"text\":\"Done\"}")));
  }

  @Test
  @DisplayName("Refuses an index next to an identifier")
  void refusesAnIndexNextToAnIdentifier() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> guiClick(params("{\"id\":\"w:1\",\"index\":1}")));
  }

  @Test
  @DisplayName("Refuses a negative index")
  void refusesANegativeIndex() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> guiClick(params("{\"text\":\"Reset\",\"index\":-1}")));
  }

  @Test
  @DisplayName("A click without expectScreen expects no screen at all")
  void readsAClickWithoutAnExpectedScreen() {
    GuiClickAction action = (GuiClickAction) guiClick(params("{\"id\":\"w:1\"}"));

    Assertions.assertFalse(action.expectsScreen());
    Assertions.assertEquals(GuiClickAction.NO_EXPECTED_SCREEN, action.expectedScreen());
  }

  @Test
  @DisplayName("Reads the screen a click has to lead to")
  void readsTheExpectedScreenOfAClick() {
    GuiClickAction action =
        (GuiClickAction)
            guiClick(params("{\"id\":\"w:1\",\"expectScreen\":\"minecraft:pause\"}"));

    Assertions.assertTrue(action.expectsScreen());
    Assertions.assertEquals("minecraft:pause", action.expectedScreen());
  }

  @Test
  @DisplayName("Rejects an expectScreen without a screen name")
  void rejectsABlankExpectedScreen() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> guiClick(params("{\"id\":\"w:1\",\"expectScreen\":\"  \"}")));
  }

  @Test
  @DisplayName("A gui action without onScreen runs on any screen")
  void readsAGuiActionWithoutARequiredScreen() {
    Assertions.assertEquals(
        GuiAction.ANY_SCREEN,
        ((GuiAction) guiHover(params("{\"id\":\"w:1\"}"))).requiredScreen());
  }

  @Test
  @DisplayName("Reads the screen click, hover and type require before any input")
  void readsTheRequiredScreenOfEveryGuiAction() {
    JsonObject request = params("{\"id\":\"w:1\",\"onScreen\":\"minecraft:pause\"}");
    JsonObject typeRequest =
        params("{\"id\":\"w:1\",\"text\":\"a\",\"onScreen\":\"minecraft:pause\"}");

    Assertions.assertEquals(
        "minecraft:pause", ((GuiAction) guiClick(request)).requiredScreen());
    Assertions.assertEquals(
        "minecraft:pause", ((GuiAction) guiHover(request)).requiredScreen());
    Assertions.assertEquals(
        "minecraft:pause", ((GuiAction) ActionParser.guiType(typeRequest)).requiredScreen());
  }

  @Test
  @DisplayName("Rejects an onScreen without a screen name")
  void rejectsABlankRequiredScreen() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> guiHover(params("{\"id\":\"w:1\",\"onScreen\":\" \"}")));
  }

  @Test
  @DisplayName("Keeps text as the payload when a nested target names the edit box")
  void keepsTextAsThePayloadOfATypeWithANestedTarget() {
    GuiTypeAction action =
        (GuiTypeAction)
            ActionParser.guiType(
                params("{\"target\":{\"text\":\"World Name\"},\"text\":\"my world\"}"));

    Assertions.assertEquals(
        new WidgetTarget.ByText("World Name", WidgetTarget.NO_INDEX), action.target());
    Assertions.assertEquals("my world", action.text());
  }

  @Test
  @DisplayName("Still reads a flat edit box target next to the typed text")
  void readsAFlatTypeTarget() {
    GuiTypeAction action =
        (GuiTypeAction) ActionParser.guiType(params("{\"id\":\"w:2\",\"text\":\"abc\"}"));

    Assertions.assertEquals(new WidgetTarget.ById("w:2"), action.target());
    Assertions.assertEquals("abc", action.text());
  }

  @Test
  @DisplayName("Types into the focused widget when no target is named")
  void typesIntoTheFocusedWidget() {
    GuiTypeAction action = (GuiTypeAction) ActionParser.guiType(params("{\"text\":\"abc\"}"));

    Assertions.assertNull(action.target());
  }

  @Test
  @DisplayName("Refuses a nested target next to a flat one")
  void refusesANestedTargetNextToAFlatOne() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> guiClick(params("{\"id\":\"w:0\",\"target\":{\"text\":\"Done\"}}")));
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () ->
            ActionParser.guiType(
                params("{\"id\":\"w:2\",\"target\":{\"text\":\"Name\"},\"text\":\"abc\"}")));
  }

  @Test
  @DisplayName("Refuses a nested target that is not an object")
  void refusesANestedTargetThatIsNotAnObject() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> guiClick(params("{\"target\":\"w:0\"}")));
  }

  @Test
  @DisplayName("Refuses a nested target that names more than one widget")
  void refusesAnAmbiguousNestedTarget() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () ->
            guiClick(
                params("{\"target\":{\"id\":\"w:0\",\"translationKey\":\"gui.done\"}}")));
  }
}
