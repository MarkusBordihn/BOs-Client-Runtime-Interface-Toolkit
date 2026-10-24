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

import java.nio.IntBuffer;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.system.MemoryStack;

record WindowPlacement(
    boolean decorated, boolean maximized, int x, int y, int width, int height) {

  static WindowPlacement of(long handle) {
    long windowFlags = SDLVideo.SDL_GetWindowFlags(handle);
    try (MemoryStack stack = MemoryStack.stackPush()) {
      IntBuffer x = stack.callocInt(1);
      IntBuffer y = stack.callocInt(1);
      SDLVideo.SDL_GetWindowPosition(handle, x, y);
      IntBuffer width = stack.callocInt(1);
      IntBuffer height = stack.callocInt(1);
      SDLVideo.SDL_GetWindowSize(handle, width, height);
      return new WindowPlacement(
          (windowFlags & SDLVideo.SDL_WINDOW_BORDERLESS) == 0,
          (windowFlags & SDLVideo.SDL_WINDOW_MAXIMIZED) != 0,
          x.get(0),
          y.get(0),
          width.get(0),
          height.get(0));
    }
  }

  void restore(long handle) {
    SDLVideo.SDL_SetWindowBordered(handle, this.decorated);
    SDLVideo.SDL_SetWindowPosition(handle, this.x, this.y);
    SDLVideo.SDL_SetWindowSize(handle, this.width, this.height);
    if (this.maximized) {
      SDLVideo.SDL_MaximizeWindow(handle);
    }
  }
}
