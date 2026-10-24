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

package de.markusbordihn.clientruntimeinterfacetoolkit.extension;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.nio.file.Path;
import java.util.Objects;

public record ExtensionContext(
    ToolkitConfig config,
    ClientTaskExecutor clientTaskExecutor,
    Path configDirectory,
    CommandRunner commandRunner,
    RunNotes runNotes,
    EventPublisher eventPublisher) {

  public ExtensionContext {
    Objects.requireNonNull(config, "config");
    Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    Objects.requireNonNull(configDirectory, "configDirectory");
    Objects.requireNonNull(commandRunner, "commandRunner");
    Objects.requireNonNull(runNotes, "runNotes");
    Objects.requireNonNull(eventPublisher, "eventPublisher");
  }
}
