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

package de.markusbordihn.clientruntimeinterfacetoolkit.security;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class OwnerOnlyFile {

  public static final String OWNER_ONLY_PERMISSIONS = "rw-------";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static volatile boolean unsupportedFileSystemReported;

  private OwnerOnlyFile() {}

  public static boolean createEmpty(Path file) throws IOException {
    return createEmpty(file, file.getFileSystem().supportedFileAttributeViews());
  }

  static boolean createEmpty(Path file, Set<String> supportedAttributeViews) throws IOException {
    Files.createDirectories(file.getParent());
    Files.deleteIfExists(file);

    if (supportedAttributeViews.contains("posix")) {
      Files.createFile(
          file,
          PosixFilePermissions.asFileAttribute(
              PosixFilePermissions.fromString(OWNER_ONLY_PERMISSIONS)));
      return true;
    }

    Files.createFile(file);

    if (supportedAttributeViews.contains("acl")) {
      return replaceAccessControlListWithOwnerEntry(file);
    }

    reportUnsupportedFileSystem(file);
    return false;
  }

  private static boolean replaceAccessControlListWithOwnerEntry(Path file) throws IOException {
    AclFileAttributeView attributeView =
        Files.getFileAttributeView(file, AclFileAttributeView.class);
    if (attributeView == null) {
      reportUnsupportedFileSystem(file);
      return false;
    }

    AclEntry ownerEntry =
        AclEntry.newBuilder()
            .setType(AclEntryType.ALLOW)
            .setPrincipal(attributeView.getOwner())
            .setPermissions(EnumSet.allOf(AclEntryPermission.class))
            .build();

    attributeView.setAcl(List.of(ownerEntry));
    return true;
  }

  private static void reportUnsupportedFileSystem(Path file) {
    if (unsupportedFileSystemReported) {
      return;
    }

    unsupportedFileSystemReported = true;
    log.warn(
        "File system of {} supports neither POSIX permissions nor access control lists, the file"
            + " stays readable for other users of this machine.",
        file);
  }
}
