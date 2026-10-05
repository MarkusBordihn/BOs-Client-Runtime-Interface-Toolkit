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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public final class ResourcePackFolder {

  public static final String DIRECTORY_NAME = "resourcepacks";

  private final Path directory;

  public ResourcePackFolder(Path gameDirectory) {
    this.directory = gameDirectory.resolve(DIRECTORY_NAME);
  }

  private static void deleteTree(Path root) throws IOException {
    if (!Files.exists(root, LinkOption.NOFOLLOW_LINKS)) {
      return;
    }

    try (Stream<Path> paths = Files.walk(root)) {
      for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
        Files.delete(path);
      }
    }
  }

  private static void copyTree(Path source, Path target) throws IOException {
    List<Path> sourcePaths;
    try (Stream<Path> paths = Files.walk(source)) {
      sourcePaths = paths.toList();
    }
    for (Path sourcePath : sourcePaths) {
      Path targetPath = target.resolve(source.relativize(sourcePath).toString());
      if (Files.isDirectory(sourcePath)) {
        Files.createDirectories(targetPath);
      } else {
        Files.copy(sourcePath, targetPath);
      }
    }
  }

  public Path directory() {
    return this.directory;
  }

  public Path replaceWith(Path resourcePack) {
    Path target = this.directory.resolve(resourcePack.getFileName().toString());
    try {
      Files.createDirectories(this.directory);
      deleteTree(target);
      if (Files.isDirectory(resourcePack)) {
        copyTree(resourcePack, target);
      } else {
        Files.copy(resourcePack, target);
      }
    } catch (IOException e) {
      throw new SessionUnavailableException(
          "Unable to copy " + resourcePack + " into " + this.directory + ".", e);
    }

    return target;
  }
}
