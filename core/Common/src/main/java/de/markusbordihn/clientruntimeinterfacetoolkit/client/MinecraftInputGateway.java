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
package de.markusbordihn.clientruntimeinterfacetoolkit.client;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyBindingResolution;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseButton;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PlayerControl;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.ObstacleAhead;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PlayerFooting;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PlayerView;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.InputGateway;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.InputType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.ScrollWheelHandler;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractCommandBlockEditScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.sdl.SDLKeyboard;
public final class MinecraftInputGateway implements InputGateway {
  private static final String KEY_BINDING_NAME_PREFIX = "key.";
  private static final double[] OBSTACLE_DISTANCES = {0.4d, 0.8d};
  private static final double[] OBSTACLE_HEIGHTS = {0.01d, 1.01d};
  private static final double OBSTACLE_SIDE_INSET = 0.01d;
  private static final long DOUBLE_CLICK_MILLIS = 250L;
  // Since 1.21.9 the caller detects a double click, no longer the widget; mirrors MouseHandler.
  private static Screen lastClickScreen;
  private static int lastClickButton;
  private static long lastClickTime;
  private final MouseHandlerPositionWriter mouseHandlerPositionWriter;
  public MinecraftInputGateway(MouseHandlerPositionWriter mouseHandlerPositionWriter) {
    this.mouseHandlerPositionWriter = mouseHandlerPositionWriter;
  }
  private static boolean isPublicTextScreen(Screen screen) {
    return screen instanceof ChatScreen
        || screen instanceof AbstractSignEditScreen
        || screen instanceof BookEditScreen
        || screen instanceof AbstractCommandBlockEditScreen;
  }
  private static boolean onClientThread(Minecraft minecraft) {
    return minecraft != null && minecraft.isSameThread();
  }
  // 26.4 AbstractWidget.isMouseOver needs InputType.MOUSE; mirrors KeyboardHandler.keyPress.
  private static void recordKeyboardInputType(Screen screen, KeyEvent keyEvent) {
    Minecraft minecraft = Minecraft.getInstance();
    if (keyEvent.isCycleFocus()) {
      minecraft.setLastInputType(InputType.KEYBOARD_TAB);
    } else if (!screen.isInputCaptured()) {
      if (keyEvent.isSelection()) {
        minecraft.setLastInputType(InputType.KEYBOARD_SELECTION);
      } else if (keyEvent.isLeft() || keyEvent.isRight() || keyEvent.isUp() || keyEvent.isDown()) {
        minecraft.setLastInputType(InputType.KEYBOARD_ARROW);
      }
    }
  }
  private static void recordMouseInputType() {
    Minecraft.getInstance().setLastInputType(InputType.MOUSE);
  }
  private static boolean deliverToScreen(Screen screen, InputDelivery delivery) {
    if (delivery instanceof InputDelivery.ScreenKey screenKey) {
      KeyEvent keyEvent =
          new KeyEvent(
              screenKey.keyCode(),
              SDLKeyboard.SDL_GetKeyFromScancode(
                  screenKey.keyCode(), (short) screenKey.modifierBits(), false),
              screenKey.modifierBits(),
              false);
      recordKeyboardInputType(screen, keyEvent);
      if (screenKey.pressed()) {
        screen.keyPressed(keyEvent);
      } else {
        screen.keyReleased(keyEvent);
      }
      return true;
    }
    if (delivery instanceof InputDelivery.ScreenCharacter screenCharacter) {
      screen.charTyped(new CharacterEvent(screenCharacter.codePoint()));
      return true;
    }
    if (delivery instanceof InputDelivery.ScreenMouseMove
        || delivery instanceof InputDelivery.ScreenMouseButton
        || delivery instanceof InputDelivery.ScreenMouseDrag
        || delivery instanceof InputDelivery.ScreenMouseScroll) {
      recordMouseInputType();
    }
    if (delivery instanceof InputDelivery.ScreenMouseMove screenMouseMove) {
      screen.mouseMoved(screenMouseMove.guiX(), screenMouseMove.guiY());
      return true;
    }
    if (delivery instanceof InputDelivery.ScreenMouseButton screenMouseButton) {
      MouseButtonEvent mouseButtonEvent =
          new MouseButtonEvent(
              screenMouseButton.guiX(),
              screenMouseButton.guiY(),
              new MouseButtonInfo(screenMouseButton.button(), 0));
      if (screenMouseButton.pressed()) {
        clickScreen(screen, mouseButtonEvent);
      } else {
        screen.mouseReleased(mouseButtonEvent);
      }
      return true;
    }
    if (delivery instanceof InputDelivery.ScreenMouseDrag screenMouseDrag) {
      screen.mouseDragged(
          new MouseButtonEvent(
              screenMouseDrag.guiX(),
              screenMouseDrag.guiY(),
              new MouseButtonInfo(screenMouseDrag.button(), 0)),
          screenMouseDrag.dragX(),
          screenMouseDrag.dragY());
      return true;
    }
    if (delivery instanceof InputDelivery.ScreenMouseScroll screenMouseScroll) {
      screen.mouseScrolled(
          screenMouseScroll.guiX(), screenMouseScroll.guiY(), 0.0, screenMouseScroll.delta());
      return true;
    }
    return false;
  }
  private static void clickScreen(Screen screen, MouseButtonEvent mouseButtonEvent) {
    long now = Util.getMillis();
    boolean doubleClick =
        lastClickScreen == screen
            && lastClickButton == mouseButtonEvent.button()
            && now - lastClickTime < DOUBLE_CLICK_MILLIS;
    if (screen.mouseClicked(mouseButtonEvent, doubleClick)) {
      lastClickScreen = screen;
      lastClickButton = mouseButtonEvent.button();
      lastClickTime = now;
    }
  }
  private static void deliverToContainer(
      Minecraft minecraft, InputDelivery.ContainerSlotClick slotClick) {
    if (!(minecraft.gui.screen() instanceof AbstractContainerScreen<?> containerScreen)
        || minecraft.gameMode == null
        || minecraft.player == null) {
      return;
    }
    minecraft.gameMode.handleContainerInput(
        containerScreen.getMenu().containerId,
        slotClick.slotIndex(),
        slotClick.button(),
        slotClick.quickMove() ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP,
        minecraft.player);
  }
  private static void deliverToPlayer(LocalPlayer player, InputDelivery delivery) {
    if (player == null) {
      return;
    }
    if (delivery instanceof InputDelivery.TurnPlayer turnPlayer) {
      player.turn(turnPlayer.yawTurnUnits(), turnPlayer.pitchTurnUnits());
      return;
    }
    if (delivery instanceof InputDelivery.SwapHotbarPaint swapHotbarPaint) {
      Inventory inventory = player.getInventory();
      inventory.setSelectedSlot(
          ScrollWheelHandler.getNextScrollWheelSelection(
              swapHotbarPaint.delta(), inventory.getSelectedSlot(), Inventory.getSelectionSize()));
      return;
    }
    if (delivery instanceof InputDelivery.SelectHotbarSlot selectHotbarSlot) {
      player.getInventory().setSelectedSlot(selectHotbarSlot.slot());
    }
  }
  private static KeyMapping keyMappingFor(Options options, PlayerControl control) {
    return switch (control) {
      case FORWARD -> options.keyUp;
      case BACK -> options.keyDown;
      case LEFT -> options.keyLeft;
      case RIGHT -> options.keyRight;
      case JUMP -> options.keyJump;
      case SNEAK -> options.keyShift;
      case SPRINT -> options.keySprint;
    };
  }
  private static void pressInWorld(Minecraft minecraft, InputDelivery.BoundKey boundKey) {
    minecraft.keyboardHandler.keyPress(
        minecraft.getWindow().handle(),
        boundKey.pressed() ? InputConstants.PRESS : InputConstants.RELEASE,
        new KeyEvent(boundKey.keyCode(), 0, 0, false));
  }
  private static InputConstants.Key keyboardKey(int keyCode) {
    return InputConstants.Type.KEYBOARD.getOrCreate(keyCode);
  }
  private static InputConstants.Key mouseKey(int button) {
    return InputConstants.Type.MOUSE.getOrCreate(button);
  }
  private static boolean namesBinding(KeyMapping keyMapping, String bindingName) {
    String name = keyMapping.getName();
    return name.equals(bindingName) || name.equals(KEY_BINDING_NAME_PREFIX + bindingName);
  }
  // NeoForge appends the key modifier to KeyMapping.saveString, which InputConstants.getKey rejects.
  private static InputConstants.Key boundKeyOf(KeyMapping keyMapping) {
    return keyMapping.key;
  }
  private static int keyboardCodeOf(InputConstants.Key boundKey) {
    if (boundKey.getType() != InputConstants.Type.KEYBOARD) {
      return KeyNames.UNKNOWN_KEY_CODE;
    }
    return boundKey.getValue();
  }
  private static MouseButton mouseButtonOf(InputConstants.Key boundKey) {
    if (boundKey.getType() != InputConstants.Type.MOUSE) {
      return null;
    }
    for (MouseButton mouseButton : MouseButton.values()) {
      if (mouseButton.code() == boundKey.getValue()) {
        return mouseButton;
      }
    }
    return null;
  }
  private static List<String> bindingsSharing(
      Minecraft minecraft, KeyMapping resolved, InputConstants.Key boundKey) {
    if (boundKey.equals(InputConstants.UNKNOWN)) {
      return List.of();
    }
    List<String> shared = new ArrayList<>();
    for (KeyMapping keyMapping : minecraft.options.keyMappings) {
      if (keyMapping != resolved && boundKeyOf(keyMapping).equals(boundKey)) {
        shared.add(shortBindingName(keyMapping));
      }
    }
    return shared;
  }
  private static String shortBindingName(KeyMapping keyMapping) {
    String name = keyMapping.getName();
    if (name.startsWith(KEY_BINDING_NAME_PREFIX)) {
      return name.substring(KEY_BINDING_NAME_PREFIX.length());
    }
    return name;
  }
  @Override
  public InputEnvironment environment() {
    Minecraft minecraft = Minecraft.getInstance();
    if (!onClientThread(minecraft)) {
      return InputEnvironment.UNAVAILABLE;
    }
    Screen screen = minecraft.gui.screen();
    LocalPlayer player = minecraft.player;
    Window window = minecraft.getWindow();
    double yawDegrees = 0.0d;
    double pitchDegrees = 0.0d;
    PositionSnapshot eyePosition = PositionSnapshot.ZERO;
    if (player != null) {
      yawDegrees = player.getYRot();
      pitchDegrees = player.getXRot();
      eyePosition = new PositionSnapshot(player.getX(), player.getEyeY(), player.getZ());
    }
    Long gameTick = null;
    if (minecraft.level != null) {
      gameTick = minecraft.level.getGameTime();
    }
    return new InputEnvironment(
        ClientConnectionMode.current(),
        screen != null,
        isPublicTextScreen(screen),
        player != null,
        window.getGuiScaledWidth(),
        window.getGuiScaledHeight(),
        minecraft.options.sensitivity().get(),
        yawDegrees,
        pitchDegrees,
        eyePosition,
        ScreenStateCapture.captureCursor(minecraft),
        gameTick);
  }
  @Override
  public KeyBindingResolution resolveKeyBinding(String bindingName) {
    Minecraft minecraft = Minecraft.getInstance();
    if (!onClientThread(minecraft)) {
      return KeyBindingResolution.of(KeyNames.UNKNOWN_KEY_CODE);
    }
    for (KeyMapping keyMapping : minecraft.options.keyMappings) {
      if (namesBinding(keyMapping, bindingName)) {
        InputConstants.Key boundKey = boundKeyOf(keyMapping);
        return new KeyBindingResolution(
            keyboardCodeOf(boundKey),
            mouseButtonOf(boundKey),
            bindingsSharing(minecraft, keyMapping, boundKey));
      }
    }
    return KeyBindingResolution.of(KeyNames.UNKNOWN_KEY_CODE);
  }
  @Override
  public Optional<PlayerView> playerView(float partialTick) {
    Minecraft minecraft = Minecraft.getInstance();
    if (!onClientThread(minecraft) || minecraft.player == null) {
      return Optional.empty();
    }

    LocalPlayer player = minecraft.player;
    return Optional.of(
        new PlayerView(
            positionOf(player.getEyePosition(partialTick)), player.getYRot(), player.getXRot()));
  }

  @Override
  public Optional<PlayerFooting> playerFooting() {
    Minecraft minecraft = Minecraft.getInstance();
    if (!onClientThread(minecraft) || minecraft.player == null) {
      return Optional.empty();
    }

    LocalPlayer player = minecraft.player;
    return Optional.of(
        new PlayerFooting(
            positionOf(player.position()),
            player.onGround(),
            player.horizontalCollision,
            player.isInWater()));
  }

  @Override
  public Optional<ObstacleAhead> obstacleTowards(PositionSnapshot point) {
    Minecraft minecraft = Minecraft.getInstance();
    if (!onClientThread(minecraft) || minecraft.player == null || minecraft.level == null) {
      return Optional.empty();
    }

    Vec3 feet = minecraft.player.position();
    Vec3 heading = new Vec3(point.x() - feet.x, 0.0d, point.z() - feet.z).normalize();
    Vec3 toLeftSide =
        new Vec3(heading.z, 0.0d, -heading.x)
            .scale(minecraft.player.getBbWidth() / 2.0d - OBSTACLE_SIDE_INSET);
    Optional<String> center = solidBlockAhead(minecraft.level, feet, heading);
    Optional<String> leftSide = solidBlockAhead(minecraft.level, feet.add(toLeftSide), heading);
    Optional<String> rightSide =
        solidBlockAhead(minecraft.level, feet.subtract(toLeftSide), heading);
    return center
        .or(() -> leftSide)
        .or(() -> rightSide)
        .map(block -> new ObstacleAhead(block, leftSide.isPresent(), rightSide.isPresent()));
  }

  private static Optional<String> solidBlockAhead(Level level, Vec3 from, Vec3 heading) {
    for (double distance : OBSTACLE_DISTANCES) {
      for (double height : OBSTACLE_HEIGHTS) {
        BlockPos block =
            BlockPos.containing(from.add(heading.scale(distance)).add(0.0d, height, 0.0d));
        BlockState state = level.getBlockState(block);
        if (!state.getCollisionShape(level, block).isEmpty()) {
          return Optional.of(
              BuiltInRegistries.BLOCK.getKey(state.getBlock())
                  + " is in front at "
                  + block.toShortString());
        }
      }
    }

    return Optional.empty();
  }

  @Override
  public Optional<PositionSnapshot> entityEyePosition(UUID entity, float partialTick) {
    Minecraft minecraft = Minecraft.getInstance();
    if (!onClientThread(minecraft) || minecraft.level == null) {
      return Optional.empty();
    }

    for (Entity candidate : minecraft.level.entitiesForRendering()) {
      if (candidate.getUUID().equals(entity)) {
        return Optional.of(positionOf(candidate.getEyePosition(partialTick)));
      }
    }

    return Optional.empty();
  }

  private static PositionSnapshot positionOf(Vec3 position) {
    return new PositionSnapshot(position.x, position.y, position.z);
  }

  @Override
  public void deliver(InputDelivery delivery) {
    Minecraft minecraft = Minecraft.getInstance();
    if (!onClientThread(minecraft)) {
      return;
    }
    if (delivery instanceof InputDelivery.ContainerSlotClick containerSlotClick) {
      deliverToContainer(minecraft, containerSlotClick);
      return;
    }
    Screen screen = minecraft.gui.screen();
    if (screen != null && delivery instanceof InputDelivery.ScreenPointer screenPointer) {
      this.moveMouseHandlerTo(minecraft, screenPointer);
    }
    if (screen != null && deliverToScreen(screen, delivery)) {
      return;
    }
    if (delivery instanceof InputDelivery.BoundKey boundKey) {
      if (screen == null) {
        pressInWorld(minecraft, boundKey);
      } else {
        KeyMapping.set(keyboardKey(boundKey.keyCode()), boundKey.pressed());
      }
      return;
    }
    if (delivery instanceof InputDelivery.BoundKeyClick boundKeyClick) {
      // In a world, KeyboardHandler.keyPress already counted this click for the BoundKey press.
      if (screen != null) {
        KeyMapping.click(keyboardKey(boundKeyClick.keyCode()));
      }
      return;
    }
    if (delivery instanceof InputDelivery.BoundMouseButton boundMouseButton) {
      KeyMapping.set(mouseKey(boundMouseButton.button()), boundMouseButton.pressed());
      return;
    }
    if (delivery instanceof InputDelivery.BoundMouseButtonClick boundMouseButtonClick) {
      KeyMapping.click(mouseKey(boundMouseButtonClick.button()));
      return;
    }
    if (delivery instanceof InputDelivery.PlayerControlState playerControlState) {
      keyMappingFor(minecraft.options, playerControlState.control())
          .setDown(playerControlState.pressed());
      return;
    }
    if (delivery instanceof InputDelivery.ReleaseAllBindings) {
      KeyMapping.releaseAll();
      return;
    }
    if (delivery instanceof InputDelivery.PauseGame) {
      minecraft.pauseGame(false);
      return;
    }
    deliverToPlayer(minecraft.player, delivery);
  }
  // Gui hands MouseHandler.getScaledXPos/YPos to the screen extraction, deciding hover and tooltips.
  private void moveMouseHandlerTo(Minecraft minecraft, InputDelivery.ScreenPointer screenPointer) {
    Window window = minecraft.getWindow();
    if (window.getGuiScaledWidth() < 1 || window.getGuiScaledHeight() < 1) {
      return;
    }
    this.mouseHandlerPositionWriter.write(
        minecraft.mouseHandler,
        screenPointer.guiX() * window.getScreenWidth() / window.getGuiScaledWidth(),
        screenPointer.guiY() * window.getScreenHeight() / window.getGuiScaledHeight());
  }
}
