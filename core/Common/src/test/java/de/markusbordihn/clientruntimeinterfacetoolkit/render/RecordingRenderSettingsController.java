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

package de.markusbordihn.clientruntimeinterfacetoolkit.render;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettings;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingsStatus;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

final class RecordingRenderSettingsController implements RenderSettingsController {

  static final String REMOTE_SERVER_REASON = "Time and weather need a single player world.";

  final List<RenderSettings> applied = new ArrayList<>();
  final List<Set<RenderSettingKey>> resets = new ArrayList<>();
  final List<Boolean> chatClears = new ArrayList<>();
  boolean remoteServer;
  private RenderSettings active = RenderSettings.EMPTY;

  @Override
  public RenderSettingsStatus apply(RenderSettings settings) {
    this.applied.add(settings);
    List<RenderSettingRefusal> refusals = new ArrayList<>();
    RenderSettings accepted = settings;
    if (this.remoteServer && settings.pinsWorld()) {
      Set<RenderSettingKey> worldKeys = EnumSet.noneOf(RenderSettingKey.class);
      for (RenderSettingKey key : settings.keys()) {
        if (key.world()) {
          worldKeys.add(key);
          refusals.add(new RenderSettingRefusal(key, REMOTE_SERVER_REASON));
        }
      }
      accepted = settings.without(worldKeys);
    }
    this.active = this.active.merge(accepted);
    return new RenderSettingsStatus(this.active, List.copyOf(refusals), null, List.of());
  }

  @Override
  public RenderSettingsStatus reset(Set<RenderSettingKey> keys) {
    this.resets.add(EnumSet.copyOf(keys));
    this.active = this.active.without(keys);
    return this.status();
  }

  @Override
  public RenderSettingsStatus status() {
    return new RenderSettingsStatus(this.active, List.of(), null, List.of());
  }

  @Override
  public void clearChat(boolean sentHistory) {
    this.chatClears.add(sentHistory);
  }
}
