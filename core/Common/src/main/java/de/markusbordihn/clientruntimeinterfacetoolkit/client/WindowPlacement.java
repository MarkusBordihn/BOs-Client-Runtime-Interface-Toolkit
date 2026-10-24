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

import org.lwjgl.glfw.GLFW;

record WindowPlacement(
    boolean decorated, boolean maximized, int x, int y, int width, int height) {

  static WindowPlacement of(long handle) {
    int[] x = new int[1];
    int[] y = new int[1];
    GLFW.glfwGetWindowPos(handle, x, y);
    int[] width = new int[1];
    int[] height = new int[1];
    GLFW.glfwGetWindowSize(handle, width, height);
    return new WindowPlacement(
        GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_DECORATED) == GLFW.GLFW_TRUE,
        GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_MAXIMIZED) == GLFW.GLFW_TRUE,
        x[0],
        y[0],
        width[0],
        height[0]);
  }

  void restore(long handle) {
    GLFW.glfwSetWindowAttrib(
        handle, GLFW.GLFW_DECORATED, this.decorated ? GLFW.GLFW_TRUE : GLFW.GLFW_FALSE);
    GLFW.glfwSetWindowPos(handle, this.x, this.y);
    GLFW.glfwSetWindowSize(handle, this.width, this.height);
    if (this.maximized) {
      GLFW.glfwMaximizeWindow(handle);
    }
  }
}
