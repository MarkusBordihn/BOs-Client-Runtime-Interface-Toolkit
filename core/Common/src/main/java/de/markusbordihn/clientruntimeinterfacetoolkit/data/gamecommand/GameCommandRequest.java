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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.gamecommand;

import java.util.Locale;
import java.util.Objects;

public record GameCommandRequest(String command) {

  public static final int MAX_LENGTH = 256;

  private static final char SECTION_SIGN = '\u00a7';
  private static final char DELETE = '\u007f';

  public GameCommandRequest {
    Objects.requireNonNull(command, "command");
  }

  public static GameCommandRequest of(String requestedCommand) {
    return of(requestedCommand, MAX_LENGTH);
  }

  public static GameCommandRequest of(String requestedCommand, int maximumLength) {
    String command = withoutLeadingSlash(requestedCommand.trim());
    if (command.isEmpty()) {
      throw new IllegalArgumentException("Parameter command must not be empty.");
    }

    if (command.length() > maximumLength) {
      throw new IllegalArgumentException(
          "Parameter command must be at most "
              + maximumLength
              + " characters but was "
              + command.length()
              + ".");
    }
    if (command.charAt(0) == '/') {
      throw new IllegalArgumentException("Parameter command must name exactly one command.");
    }

    for (int index = 0; index < command.length(); index++) {
      char character = command.charAt(index);
      if (character < ' '
          || character == DELETE
          || character == SECTION_SIGN
          || isTextDirectionControl(character)) {
        throw new IllegalArgumentException(
            "Parameter command must not contain control characters, a section sign or a text"
                + " direction control.");
      }
    }

    return new GameCommandRequest(command);
  }

  public static String normalizeRoot(String commandRoot) {
    return withoutLeadingSlash(commandRoot.trim()).toLowerCase(Locale.ROOT);
  }

  public static boolean isRoot(String commandRoot) {
    return !commandRoot.isEmpty() && commandRoot.chars().noneMatch(Character::isWhitespace);
  }

  private static boolean isTextDirectionControl(char character) {
    return character == '؜'
        || (character >= '‎' && character <= '‏')
        || (character >= '‪' && character <= '‮')
        || (character >= '⁦' && character <= '⁩');
  }

  private static String withoutLeadingSlash(String command) {
    return command.startsWith("/") ? command.substring(1) : command;
  }

  public String root() {
    int firstSpace = this.command.indexOf(' ');
    if (firstSpace < 0) {
      return this.command.toLowerCase(Locale.ROOT);
    }

    return this.command.substring(0, firstSpace).toLowerCase(Locale.ROOT);
  }
}
