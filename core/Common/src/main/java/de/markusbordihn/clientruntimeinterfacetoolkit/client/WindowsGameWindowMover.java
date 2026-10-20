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

import com.sun.jna.Memory;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
  private static final int GUID_BYTES = 16;

  private static final String GLFW_WINDOW_CLASS_PREFIX = "GLFW";
  private static final int WINDOW_CLASS_NAME_LENGTH = 64;
  private static final int TOOL_WINDOW_EXTENDED_STYLE = 0x00000080;
  private static final Duration WINDOW_POLL_INTERVAL = Duration.ofMillis(50);
  private static final Duration WINDOW_TIMEOUT = Duration.ofMinutes(2);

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

  private static void moveWithVirtualDesktopManager(HWND gameWindow) {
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

  private static void moveToOtherDesktop(VirtualDesktopManager manager, HWND gameWindow) {
    Optional<String> windowDesktop = manager.desktopOf(gameWindow);
    Optional<Guid.GUID> otherDesktop =
        windowDesktop.flatMap(
            desktop ->
                virtualDesktops().stream()
                    .filter(candidate -> !candidate.toGuidString().equals(desktop))
                    .findFirst());
    if (otherDesktop.isEmpty()) {
      log.info(
          "No other virtual desktop exists, the game window stays on the current one. Add a"
              + " desktop with Win+Ctrl+D to keep client tests off the desktop you work on.");
      return;
    }

    int moved = manager.move(gameWindow, otherDesktop.get());
    if (COMUtils.FAILED(moved)) {
      log.warn(
          "Windows refused to move the game window to another virtual desktop (0x{}).",
          Integer.toHexString(moved));
      return;
    }

    log.info("Moved the game window to another virtual desktop.");
    // User32.SetForegroundWindow only succeeds while this process still owns the foreground.
    if (isForeground(gameWindow)) {
      previouslyActiveWindow(manager, gameWindow)
          .filter(User32.INSTANCE::SetForegroundWindow)
          .ifPresent(window -> log.info("Handed the focus back to the previously active window."));
    }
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

  private static List<Guid.GUID> virtualDesktops() {
    if (!Advapi32Util.registryValueExists(
        WinReg.HKEY_CURRENT_USER,
        VIRTUAL_DESKTOPS_REGISTRY_KEY,
        VIRTUAL_DESKTOP_IDS_REGISTRY_VALUE)) {
      return List.of();
    }

    byte[] desktopIds =
        Advapi32Util.registryGetBinaryValue(
            WinReg.HKEY_CURRENT_USER,
            VIRTUAL_DESKTOPS_REGISTRY_KEY,
            VIRTUAL_DESKTOP_IDS_REGISTRY_VALUE);
    List<Guid.GUID> desktops = new ArrayList<>();
    for (int offset = 0; offset + GUID_BYTES <= desktopIds.length; offset += GUID_BYTES) {
      // The registry stores each GUID in its in-memory layout, which Guid.GUID(byte[]) misreads.
      Memory desktopId = new Memory(GUID_BYTES);
      desktopId.write(0, desktopIds, offset, GUID_BYTES);
      desktops.add(new Guid.GUID(desktopId));
    }
    return desktops;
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

    private Optional<String> desktopOf(HWND window) {
      Guid.GUID.ByReference desktop = new Guid.GUID.ByReference();
      int result =
          this._invokeNativeInt(
              GET_WINDOW_DESKTOP_ID, new Object[] {this.getPointer(), window, desktop});
      if (COMUtils.FAILED(result)) {
        return Optional.empty();
      }

      desktop.read();
      return Optional.of(desktop.toGuidString());
    }

    private int move(HWND window, Guid.GUID desktop) {
      return this._invokeNativeInt(
          MOVE_WINDOW_TO_DESKTOP,
          new Object[] {this.getPointer(), window, new Guid.GUID.ByReference(desktop)});
    }
  }
}
