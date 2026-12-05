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

import javax.inject.Inject;
import org.gradle.api.Named;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;

public abstract class ClientTestRun implements Named {

  private final String name;

  @Inject
  public ClientTestRun(String name) {
    this.name = name;
    this.getScenario().convention("");
    this.getInAllClientTests().convention(true);
    this.getLoadersInSequence().convention(false);
  }

  @Override
  public String getName() {
    return this.name;
  }

  public abstract Property<String> getScenario();

  public abstract Property<String> getDescription();

  public abstract MapProperty<String, String> getSystemProperties();

  public abstract Property<Boolean> getInAllClientTests();

  public abstract Property<Boolean> getLoadersInSequence();

  public abstract ListProperty<String> getIncludedTests();

  public abstract Property<Integer> getReusePassedRunMinutes();

  public void systemProperty(String key, String value) {
    this.getSystemProperties().put(key, value);
  }

  public void includeTests(String testNamePattern) {
    this.getIncludedTests().add(testNamePattern);
  }
}
