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

package de.markusbordihn.clientruntimeinterfacetoolkit.contract;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.AssertOutcomeField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.AssertionFailureField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.BlockPositionField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.BlockStateField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CapabilityField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CapeTextureField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CaptureCompareField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CaptureCropField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CaptureImageField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CaptureRatioField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CaptureScreenField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CaptureStableField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CaptureWindowField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CompanionStateField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CooperationField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CursorField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.DiagnosticsActionsField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.DiagnosticsEventsField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.DiagnosticsExecutorField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.DiagnosticsRequestsField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.DiagnosticsSessionsField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.DiagnosticsSnapshotField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.EffectField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.EntityBoundsField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.EntityField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.EventField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.GrantedOriginField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.GuiBoundsField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.GuiSlotField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.GuiTargetField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.GuiWidgetField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.HotbarField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.InventoryField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ItemModelField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ItemModelResourceField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ItemStackField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.LimitsField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.MovementField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ObjectShape;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.PlayerField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.PointField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.PositionField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.PresentationField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ProfileField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.RateLimitFailureField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.RecipeViewerStateField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.RecordingStatusField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.RenderProfileField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.RenderSettingRefusalField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.RenderSettingsField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ResourcePackField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.RotationField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.SavedWorldField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ScreenField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ShoulderEntitiesField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.SkinTextureField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.StateBundleField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.TargetField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.VitalsField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitAreaField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitBlockStateField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitChatMessageField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitConditionField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitDayTimeField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitEntityField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitItemCountField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitItemSlotField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitLayoutField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitPlayerEffectField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitPlayerShoulderField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitRotationField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitSettleField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitTargetBlockField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitWidgetField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WindowField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WorldField;
import java.util.List;

public final class ContractShapes {

  public static final List<ObjectShape> ALL =
      List.of(
          PositionField.SHAPE,
          BlockPositionField.SHAPE,
          PointField.SHAPE,
          RotationField.SHAPE,
          VitalsField.SHAPE,
          MovementField.SHAPE,
          PlayerField.SHAPE,
          EffectField.SHAPE,
          ShoulderEntitiesField.SHAPE,
          ItemStackField.SHAPE,
          HotbarField.SHAPE,
          InventoryField.SHAPE,
          TargetField.SHAPE,
          BlockStateField.SHAPE,
          EntityField.SHAPE,
          EntityBoundsField.SHAPE,
          ItemModelField.SHAPE,
          ItemModelResourceField.SHAPE,
          WorldField.SHAPE,
          ScreenField.SHAPE,
          WindowField.SHAPE,
          CursorField.SHAPE,
          PresentationField.SHAPE,
          SkinTextureField.SHAPE,
          CapeTextureField.SHAPE,
          ProfileField.SHAPE,
          StateBundleField.SHAPE,
          GuiBoundsField.SHAPE,
          GuiWidgetField.SHAPE,
          GuiSlotField.SHAPE,
          GuiTargetField.SHAPE,
          CapabilityField.SHAPE,
          LimitsField.SHAPE,
          GrantedOriginField.SHAPE,
          CooperationField.SHAPE,
          CaptureCropField.SHAPE,
          CaptureImageField.SHAPE,
          CaptureWindowField.SHAPE,
          CaptureScreenField.SHAPE,
          CaptureCompareField.SHAPE,
          CaptureStableField.SHAPE,
          CaptureRatioField.SHAPE,
          EventField.SHAPE,
          CompanionStateField.SHAPE,
          WaitAreaField.SHAPE,
          WaitRotationField.SHAPE,
          WaitWidgetField.SHAPE,
          WaitTargetBlockField.SHAPE,
          WaitBlockStateField.SHAPE,
          WaitDayTimeField.SHAPE,
          WaitItemSlotField.SHAPE,
          WaitItemCountField.SHAPE,
          WaitEntityField.SHAPE,
          WaitChatMessageField.SHAPE,
          WaitPlayerEffectField.SHAPE,
          WaitPlayerShoulderField.SHAPE,
          WaitSettleField.SHAPE,
          WaitLayoutField.SHAPE,
          WaitConditionField.SHAPE,
          AssertOutcomeField.SHAPE,
          AssertionFailureField.SHAPE,
          RateLimitFailureField.SHAPE,
          RecordingStatusField.SHAPE,
          RenderProfileField.SHAPE,
          RenderSettingsField.SHAPE,
          RenderSettingRefusalField.SHAPE,
          RecipeViewerStateField.SHAPE,
          ResourcePackField.SHAPE,
          SavedWorldField.SHAPE,
          DiagnosticsSnapshotField.SHAPE,
          DiagnosticsRequestsField.SHAPE,
          DiagnosticsExecutorField.SHAPE,
          DiagnosticsActionsField.SHAPE,
          DiagnosticsEventsField.SHAPE,
          DiagnosticsSessionsField.SHAPE);

  private ContractShapes() {}
}
