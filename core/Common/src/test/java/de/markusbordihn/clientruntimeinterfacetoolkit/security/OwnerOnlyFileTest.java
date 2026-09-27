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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OwnerOnlyFileTest {

  @TempDir private Path directory;

  @Test
  @DisplayName("The created file is empty, so no secret can predate its permissions")
  void createdFileIsEmpty() throws IOException {
    Path file = this.directory.resolve("nested").resolve("session.json");

    OwnerOnlyFile.createEmpty(file);

    Assertions.assertTrue(Files.exists(file));
    Assertions.assertEquals(0L, Files.size(file));
  }

  @Test
  @DisplayName("A POSIX file system carries owner only permissions")
  void posixFileSystemCarriesOwnerOnlyPermissions() throws IOException {
    Assumptions.assumeTrue(this.supportsAttributeView("posix"));
    Path file = this.directory.resolve("session.json");

    Assertions.assertTrue(OwnerOnlyFile.createEmpty(file));
    Assertions.assertEquals(
        PosixFilePermissions.fromString(OwnerOnlyFile.OWNER_ONLY_PERMISSIONS),
        Files.getPosixFilePermissions(file));
  }

  @Test
  @DisplayName("An access control list file system keeps a single allow entry for the owner")
  void accessControlListFileSystemKeepsSingleOwnerEntry() throws IOException {
    Assumptions.assumeTrue(this.supportsAttributeView("acl"));
    Path file = this.directory.resolve("session.json");

    Assertions.assertTrue(OwnerOnlyFile.createEmpty(file));

    AclFileAttributeView attributeView =
        Files.getFileAttributeView(file, AclFileAttributeView.class);
    List<AclEntry> entries = attributeView.getAcl();
    Assertions.assertEquals(1, entries.size());

    AclEntry ownerEntry = entries.get(0);
    Assertions.assertEquals(AclEntryType.ALLOW, ownerEntry.type());
    Assertions.assertEquals(attributeView.getOwner(), ownerEntry.principal());
    Assertions.assertTrue(ownerEntry.flags().isEmpty());
  }

  @Test
  @DisplayName("An existing file with loose permissions is replaced")
  void existingFileWithLoosePermissionsIsReplaced() throws IOException {
    Path file = this.directory.resolve("session.json");
    Files.writeString(file, "{\"secret\":\"stale\"}", StandardCharsets.UTF_8);
    if (this.supportsAttributeView("posix")) {
      Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-rw-rw-"));
    }

    OwnerOnlyFile.createEmpty(file);

    Assertions.assertEquals(0L, Files.size(file));
    if (this.supportsAttributeView("posix")) {
      Assertions.assertEquals(
          PosixFilePermissions.fromString(OwnerOnlyFile.OWNER_ONLY_PERMISSIONS),
          Files.getPosixFilePermissions(file));
    }
  }

  @Test
  @DisplayName("A file system without permission support reports failure instead of throwing")
  void fileSystemWithoutPermissionSupportReportsFailure() throws IOException {
    Path file = this.directory.resolve("session.json");

    Assertions.assertFalse(OwnerOnlyFile.createEmpty(file, Set.of("basic")));
    Assertions.assertTrue(Files.exists(file));
    Assertions.assertEquals(0L, Files.size(file));
  }

  private boolean supportsAttributeView(String name) {
    return this.directory.getFileSystem().supportedFileAttributeViews().contains(name);
  }
}
