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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.channels.Channels;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;

public final class GameLog {

  private final Path file;

  public GameLog(Path file) {
    this.file = file;
  }

  public Path file() {
    return this.file;
  }

  public Mark mark() {
    try {
      return new Mark(Files.size(this.file));
    } catch (NoSuchFileException e) {
      return new Mark(0);
    } catch (IOException e) {
      throw new UncheckedIOException("Could not read the size of " + this.file, e);
    }
  }

  public List<String> linesSince(Mark mark) {
    try (SeekableByteChannel channel = Files.newByteChannel(this.file)) {
      boolean clientRestartedSinceMark = channel.size() < mark.byteOffset();
      channel.position(clientRestartedSinceMark ? 0 : mark.byteOffset());
      String written =
          new String(Channels.newInputStream(channel).readAllBytes(), StandardCharsets.UTF_8);
      int lastLineEnd = written.lastIndexOf('\n');
      if (lastLineEnd < 0) {
        return List.of();
      }

      return written.substring(0, lastLineEnd).lines().toList();
    } catch (NoSuchFileException e) {
      return List.of();
    } catch (IOException e) {
      throw new UncheckedIOException("Could not read " + this.file, e);
    }
  }

  public record Mark(long byteOffset) {}
}
