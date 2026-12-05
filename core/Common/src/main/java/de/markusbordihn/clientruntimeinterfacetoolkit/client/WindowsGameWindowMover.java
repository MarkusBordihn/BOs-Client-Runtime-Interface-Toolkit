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

import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Advapi32Util;
import com.sun.jna.platform.win32.COM.COMUtils;
import com.sun.jna.platform.win32.COM.Unknown;
import com.sun.jna.platform.win32.Guid;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.Ole32;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WTypes;
import com.sun.jna.platform.win32.WinDef.DWORD;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.platform.win32.WinReg;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

final class WindowsGameWindowMover {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static final Guid.GUID VIRTUAL_DESKTOP_MANAGER_CLASS =
      new Guid.GUID("{aa509086-5ca9-4c25-8f95-589d3c07b48a}");
  private static final Guid.GUID VIRTUAL_DESKTOP_MANAGER_INTERFACE =
      new Guid.GUID("{a5cd92ff-29be-454c-8d04-d82879fb3f1b}");
  private static final String VIRTUAL_DESKTOPS_REGISTRY_KEY =
      "Software\\Microsoft\\Windows\\CurrentVersion\\Explorer\\VirtualDesktops";
  private static final String VIRTUAL_DESKTOP_IDS_REGISTRY_VALUE = "VirtualDesktopIDs";

  private static final String GLFW_WINDOW_CLASS_PREFIX = "GLFW";
  private static final int WINDOW_CLASS_NAME_LENGTH = 64;
  private static final int TOOL_WINDOW_EXTENDED_STYLE = 0x00000080;
  private static final Duration WINDOW_POLL_INTERVAL = Duration.ofMillis(50);
  private static final Duration WINDOW_TIMEOUT = Duration.ofMinutes(2);
  private static final Duration WINDOW_DESKTOP_TIMEOUT = Duration.ofSeconds(10);

  private WindowsGameWindowMover() {}

  static void moveGameWindowToOtherDesktop() throws InterruptedException {
    Optional<HWND> gameWindow = awaitGameWindow();
    if (gameWindow.isEmpty()) {
      log.warn(
          "The game window did not appear within {} s, it stays on the current virtual desktop.",
          WINDOW_TIMEOUT.toSeconds());
      return;
    }

    Ole32.INSTANCE.CoInitializeEx(null, Ole32.COINIT_APARTMENTTHREADED);
    try {
      moveWithVirtualDesktopManager(gameWindow.get());
    } finally {
      Ole32.INSTANCE.CoUninitialize();
    }
  }

  private static void moveWithVirtualDesktopManager(HWND gameWindow) throws InterruptedException {
    PointerByReference managerPointer = new PointerByReference();
    int created =
        Ole32.INSTANCE
            .CoCreateInstance(
                VIRTUAL_DESKTOP_MANAGER_CLASS,
                null,
                WTypes.CLSCTX_ALL,
                VIRTUAL_DESKTOP_MANAGER_INTERFACE,
                managerPointer)
            .intValue();
    if (COMUtils.FAILED(created)) {
      log.warn(
          "Windows offers no virtual desktop manager (0x{}), the game window stays here.",
          Integer.toHexString(created));
      return;
    }

    VirtualDesktopManager manager = new VirtualDesktopManager(managerPointer.getValue());
    try {
      moveToOtherDesktop(manager, gameWindow);
    } finally {
      manager.Release();
    }
  }

  private static void moveToOtherDesktop(VirtualDesktopManager manager, HWND gameWindow)
      throws InterruptedException {
    WindowDesktopLookup windowDesktop = awaitWindowDesktop(manager, gameWindow);
    if (!windowDesktop.found()) {
      log.warn(
          "Unable to read the virtual desktop of the game window within {} s ({}), it stays on"
              + " the current one.",
          WINDOW_DESKTOP_TIMEOUT.toSeconds(),
          windowDesktop.failureReason());
      return;
    }

    List<UUID> desktops = virtualDesktops();
    Optional<UUID> otherDesktop = VirtualDesktopIds.otherDesktop(windowDesktop.desktop(), desktops);
    if (otherDesktop.isEmpty()) {
      log.info(
          "No other virtual desktop found, Windows lists {} desktop(s) and the game window is on"
              + " {}. Add a desktop with Win+Ctrl+D to keep client tests off the desktop you work"
              + " on.",
          desktops.size(),
          windowDesktop.desktop());
      return;
    }

    int moved = manager.move(gameWindow, otherDesktop.get());
    if (COMUtils.FAILED(moved)) {
      log.warn(
          "Windows refused to move the game window to another virtual desktop (0x{}).",
          Integer.toHexString(moved));
      return;
    }

    log.info(
        "Moved the game window to virtual desktop {} of {}.",
        desktops.indexOf(otherDesktop.get()) + 1,
        desktops.size());
    // User32.SetForegroundWindow only succeeds while this process still owns the foreground.
    if (isForeground(gameWindow)) {
      previouslyActiveWindow(manager, gameWindow)
          .filter(User32.INSTANCE::SetForegroundWindow)
          .ifPresent(window -> log.info("Handed the focus back to the previously active window."));
    }
  }

  // IVirtualDesktopManager.GetWindowDesktopId fails until the shell registers a newly shown window.
  private static WindowDesktopLookup awaitWindowDesktop(
      VirtualDesktopManager manager, HWND gameWindow) throws InterruptedException {
    long deadline = System.nanoTime() + WINDOW_DESKTOP_TIMEOUT.toNanos();
    WindowDesktopLookup windowDesktop = manager.desktopOf(gameWindow);
    while (!windowDesktop.found() && System.nanoTime() < deadline) {
      Thread.sleep(WINDOW_POLL_INTERVAL.toMillis());
      windowDesktop = manager.desktopOf(gameWindow);
    }
    return windowDesktop;
  }

  private static Optional<HWND> awaitGameWindow() throws InterruptedException {
    long deadline = System.nanoTime() + WINDOW_TIMEOUT.toNanos();
    while (System.nanoTime() < deadline) {
      Optional<HWND> gameWindow = findGameWindow();
      if (gameWindow.isPresent()) {
        return gameWindow;
      }

      Thread.sleep(WINDOW_POLL_INTERVAL.toMillis());
    }
    return Optional.empty();
  }

  private static Optional<HWND> findGameWindow() {
    int processId = Kernel32.INSTANCE.GetCurrentProcessId();
    HWND[] gameWindow = new HWND[1];
    User32.INSTANCE.EnumWindows(
        (candidate, unused) -> {
          if (ownerProcessId(candidate) != processId
              || !User32.INSTANCE.IsWindowVisible(candidate)) {
            return true;
          }

          char[] className = new char[WINDOW_CLASS_NAME_LENGTH];
          User32.INSTANCE.GetClassName(candidate, className, className.length);
          if (new String(className).trim().startsWith(GLFW_WINDOW_CLASS_PREFIX)) {
            gameWindow[0] = candidate;
            return false;
          }

          return true;
        },
        null);
    return Optional.ofNullable(gameWindow[0]);
  }

  private static Optional<HWND> previouslyActiveWindow(
      VirtualDesktopManager manager, HWND gameWindow) {
    int processId = ownerProcessId(gameWindow);
    HWND candidate = nextWindowInZOrder(gameWindow);
    while (candidate != null) {
      if (ownerProcessId(candidate) != processId
          && User32.INSTANCE.IsWindowVisible(candidate)
          && User32.INSTANCE.GetWindowTextLength(candidate) > 0
          && (User32.INSTANCE.GetWindowLong(candidate, User32.GWL_EXSTYLE)
                  & TOOL_WINDOW_EXTENDED_STYLE)
              == 0
          && manager.isOnCurrentDesktop(candidate)) {
        return Optional.of(candidate);
      }

      candidate = nextWindowInZOrder(candidate);
    }
    return Optional.empty();
  }

  private static HWND nextWindowInZOrder(HWND window) {
    return User32.INSTANCE.GetWindow(window, new DWORD(User32.GW_HWNDNEXT));
  }

  private static int ownerProcessId(HWND window) {
    IntByReference processId = new IntByReference();
    User32.INSTANCE.GetWindowThreadProcessId(window, processId);
    return processId.getValue();
  }

  private static boolean isForeground(HWND window) {
    HWND foreground = User32.INSTANCE.GetForegroundWindow();
    return foreground != null && foreground.getPointer().equals(window.getPointer());
  }

  private static List<UUID> virtualDesktops() {
    if (!Advapi32Util.registryValueExists(
        WinReg.HKEY_CURRENT_USER,
        VIRTUAL_DESKTOPS_REGISTRY_KEY,
        VIRTUAL_DESKTOP_IDS_REGISTRY_VALUE)) {
      return List.of();
    }

    return VirtualDesktopIds.fromGuidStructBytes(
        Advapi32Util.registryGetBinaryValue(
            WinReg.HKEY_CURRENT_USER,
            VIRTUAL_DESKTOPS_REGISTRY_KEY,
            VIRTUAL_DESKTOP_IDS_REGISTRY_VALUE));
  }

  private record WindowDesktopLookup(int result, UUID desktop) {

    private boolean found() {
      return COMUtils.SUCCEEDED(this.result) && !VirtualDesktopIds.NO_DESKTOP.equals(this.desktop);
    }

    private String failureReason() {
      if (COMUtils.FAILED(this.result)) {
        return "0x" + Integer.toHexString(this.result);
      }

      return "no desktop assigned";
    }
  }

  private static final class VirtualDesktopManager extends Unknown {

    private static final int IS_WINDOW_ON_CURRENT_VIRTUAL_DESKTOP = 3;
    private static final int GET_WINDOW_DESKTOP_ID = 4;
    private static final int MOVE_WINDOW_TO_DESKTOP = 5;

    private VirtualDesktopManager(Pointer pointer) {
      super(pointer);
    }

    private boolean isOnCurrentDesktop(HWND window) {
      IntByReference onCurrentDesktop = new IntByReference();
      int result =
          this._invokeNativeInt(
              IS_WINDOW_ON_CURRENT_VIRTUAL_DESKTOP,
              new Object[] {this.getPointer(), window, onCurrentDesktop});
      return COMUtils.SUCCEEDED(result) && onCurrentDesktop.getValue() != 0;
    }

    private WindowDesktopLookup desktopOf(HWND window) {
      Guid.GUID.ByReference desktop = new Guid.GUID.ByReference();
      int result =
          this._invokeNativeInt(
              GET_WINDOW_DESKTOP_ID, new Object[] {this.getPointer(), window, desktop});
      if (COMUtils.FAILED(result)) {
        return new WindowDesktopLookup(result, VirtualDesktopIds.NO_DESKTOP);
      }

      desktop.read();
      return new WindowDesktopLookup(
          result, VirtualDesktopIds.fromGuidString(desktop.toGuidString()));
    }

    private int move(HWND window, UUID desktop) {
      return this._invokeNativeInt(
          MOVE_WINDOW_TO_DESKTOP,
          new Object[] {
            this.getPointer(), window, new Guid.GUID.ByReference(new Guid.GUID(desktop.toString()))
          });
    }
  }
}
