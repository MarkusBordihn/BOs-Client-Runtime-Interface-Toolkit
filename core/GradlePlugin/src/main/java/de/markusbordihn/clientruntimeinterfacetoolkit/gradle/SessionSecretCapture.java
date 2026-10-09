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

package de.markusbordihn.clientruntimeinterfacetoolkit.gradle;

import groovy.json.JsonSlurper;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gradle.api.tasks.testing.TestDescriptor;
import org.gradle.api.tasks.testing.TestListener;
import org.gradle.api.tasks.testing.TestResult;

// The client deletes session.json on a clean stop, so the secret is read while the tests run.
final class SessionSecretCapture implements TestListener {

  static final String SESSION_FILE_NAME = "session.json";

  private final File sessionFile;
  private final Set<String> secrets = new LinkedHashSet<>();

  SessionSecretCapture(File toolkitDirectory) {
    this.sessionFile = new File(toolkitDirectory, SESSION_FILE_NAME);
  }

  private static String secretOf(File sessionFile) {
    if (!sessionFile.isFile()) {
      return null;
    }

    try {
      Object session = new JsonSlurper().parse(sessionFile, StandardCharsets.UTF_8.name());
      if (session instanceof Map<?, ?> fields && fields.get("secret") instanceof String secret) {
        return secret.isEmpty() ? null : secret;
      }
    } catch (Exception e) {
      return null;
    }
    return null;
  }

  synchronized void capture() {
    String secret = secretOf(this.sessionFile);
    if (secret != null) {
      this.secrets.add(secret);
    }
  }

  synchronized List<String> secrets() {
    this.capture();
    return new ArrayList<>(this.secrets);
  }

  synchronized void clear() {
    this.secrets.clear();
  }

  @Override
  public void beforeSuite(TestDescriptor suite) {}

  @Override
  public void afterSuite(TestDescriptor suite, TestResult result) {}

  @Override
  public void beforeTest(TestDescriptor testDescriptor) {
    this.capture();
  }

  @Override
  public void afterTest(TestDescriptor testDescriptor, TestResult result) {}
}
