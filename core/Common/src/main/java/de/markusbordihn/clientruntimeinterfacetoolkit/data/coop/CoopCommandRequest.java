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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.coop;

import java.util.Objects;

public record CoopCommandRequest(String command) implements CoopRequest {

  // The server runs it directly, so the 256 characters of a chat command packet do not apply.
  public static final int MAX_COMMAND_LENGTH = 8192;

  private static final int MAX_UTF8_BYTES_PER_CHAR = 3;
  public static final int MAX_COMMAND_BYTES = MAX_COMMAND_LENGTH * MAX_UTF8_BYTES_PER_CHAR;

  public CoopCommandRequest {
    Objects.requireNonNull(command, "command");
  }

  @Override
  public CoopRequestType type() {
    return CoopRequestType.COMMAND;
  }
}
