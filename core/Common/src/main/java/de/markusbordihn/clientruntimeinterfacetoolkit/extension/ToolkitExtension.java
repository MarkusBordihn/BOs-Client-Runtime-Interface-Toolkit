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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingProvider;
import java.util.List;
import java.util.Set;

public interface ToolkitExtension {

  String modId();

  default String commandPrefix() {
    return this.modId();
  }

  default Set<String> claimedConfigKeys() {
    return Set.of();
  }

  default Set<String> events() {
    return Set.of();
  }

  default List<Capability> capabilities(ExtensionContext context) {
    return List.of();
  }

  default List<ExtensionCommand> commands(ExtensionContext context) {
    return List.of();
  }

  default List<RecordingProvider> recordingProviders(ExtensionContext context) {
    return List.of();
  }

  default RunLifecycleListener runLifecycleListener(ExtensionContext context) {
    return RunLifecycleListener.NONE;
  }

  default ToolkitLifecycleListener toolkitLifecycleListener(ExtensionContext context) {
    return ToolkitLifecycleListener.NONE;
  }

  default ClientTickHook clientTickHook(ExtensionContext context) {
    return ClientTickHook.NONE;
  }

  default RenderFrameHook renderFrameHook(ExtensionContext context) {
    return RenderFrameHook.NONE;
  }
}
