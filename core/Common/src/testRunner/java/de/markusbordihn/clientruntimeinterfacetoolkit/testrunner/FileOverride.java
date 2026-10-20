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
import java.nio.file.Files;
import java.nio.file.Path;

public final class FileOverride implements AutoCloseable {

  private final Path file;
  private final boolean existedBefore;
  private final byte[] originalContent;
  private boolean restored;

  private FileOverride(Path file, boolean existedBefore, byte[] originalContent) {
    this.file = file;
    this.existedBefore = existedBefore;
    this.originalContent = originalContent;
  }

  public static FileOverride write(Path file, byte[] content) {
    try {
      boolean existedBefore = Files.exists(file);
      byte[] originalContent = existedBefore ? Files.readAllBytes(file) : new byte[0];
      Files.createDirectories(file.toAbsolutePath().getParent());
      Files.write(file, content);

      return new FileOverride(file, existedBefore, originalContent);
    } catch (IOException e) {
      throw new UncheckedIOException("Could not override " + file, e);
    }
  }

  public Path file() {
    return this.file;
  }

  @Override
  public void close() {
    if (this.restored) {
      return;
    }

    this.restored = true;
    try {
      if (this.existedBefore) {
        Files.write(this.file, this.originalContent);
      } else {
        Files.deleteIfExists(this.file);
      }
    } catch (IOException e) {
      throw new UncheckedIOException("Could not restore " + this.file, e);
    }
  }
}
