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

package de.markusbordihn.clientruntimeinterfacetoolkit.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ResponseField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.HotbarSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WindowSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.HotbarCapture;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.StateResponses;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

public final class LocalStateTestHelper {

  private static final String SWORD_ITEM = "minecraft:diamond_sword";
  private static final String SWORD_NAME = "Toolkit Blade";
  private static final String STONE_ITEM = "minecraft:stone";
  private static final String PICKAXE_ITEM = "minecraft:iron_pickaxe";
  private static final int STONE_COUNT = 42;
  private static final int PICKAXE_DAMAGE = 7;
  private static final int SELECTED_SLOT = 2;

  private LocalStateTestHelper() {}

  private static Inventory seededHotbar(GameTestHelper helper) {
    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
    Inventory inventory = player.getInventory();

    ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
    sword.set(DataComponents.CUSTOM_NAME, Component.literal(SWORD_NAME));
    ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
    pickaxe.setDamageValue(PICKAXE_DAMAGE);

    inventory.setItem(0, sword);
    inventory.setItem(1, new ItemStack(Items.STONE, STONE_COUNT));
    inventory.setItem(2, pickaxe);
    inventory.setSelectedSlot(SELECTED_SLOT);

    return inventory;
  }

  private static void assertSlot(
      GameTestHelper helper,
      ItemStackSnapshot slot,
      int expectedSlot,
      String expectedItem,
      int expectedCount) {
    GameTestHelpers.assertEquals(
        helper, "Slot index of slot " + expectedSlot + " is wrong!", expectedSlot, slot.slot());
    GameTestHelpers.assertEquals(
        helper, "Item of slot " + expectedSlot + " is wrong!", expectedItem, slot.item());
    GameTestHelpers.assertEquals(
        helper, "Count of slot " + expectedSlot + " is wrong!", expectedCount, slot.count());
  }

  public static void hotbarReportsTheSeededItems(GameTestHelper helper) {
    HotbarSnapshot hotbar = HotbarCapture.capture(seededHotbar(helper));

    GameTestHelpers.assertEquals(
        helper,
        "Hotbar has the wrong slot count!",
        HotbarSnapshot.SLOT_COUNT,
        hotbar.slots().size());
    GameTestHelpers.assertEquals(
        helper, "Selected slot is wrong!", SELECTED_SLOT, hotbar.selectedSlot());

    assertSlot(helper, hotbar.slots().get(0), 0, SWORD_ITEM, 1);
    GameTestHelpers.assertEquals(
        helper, "Custom item name was lost!", SWORD_NAME, hotbar.slots().get(0).displayName());
    GameTestHelpers.assertTrue(
        helper, "Damageable item has no maximum damage!", hotbar.slots().get(0).maxDamage() > 0);

    assertSlot(helper, hotbar.slots().get(1), 1, STONE_ITEM, STONE_COUNT);
    GameTestHelpers.assertEquals(
        helper, "Undamageable item has a maximum damage!", 0, hotbar.slots().get(1).maxDamage());

    assertSlot(helper, hotbar.slots().get(2), 2, PICKAXE_ITEM, 1);
    GameTestHelpers.assertEquals(
        helper, "Item damage was lost!", PICKAXE_DAMAGE, hotbar.slots().get(2).damage());

    for (int slot = 3; slot < HotbarSnapshot.SLOT_COUNT; slot++) {
      assertSlot(helper, hotbar.slots().get(slot), slot, ItemStackSnapshot.AIR_ITEM, 0);
      GameTestHelpers.assertEquals(
          helper,
          "Empty slot " + slot + " has a display name!",
          "",
          hotbar.slots().get(slot).displayName());
    }

    helper.succeed();
  }

  public static void hotbarResponseCarriesTheSeededItems(GameTestHelper helper) {
    RuntimeStateService runtimeStateService = new RuntimeStateService();
    JsonObject response =
        StateResponses.hotbar(
            runtimeStateService.publish(
                RuntimeSnapshot.captured(
                    ConnectionMode.SINGLEPLAYER,
                    helper.getLevel().getGameTime(),
                    null,
                    HotbarCapture.capture(seededHotbar(helper)),
                    ScreenSnapshot.CLOSED,
                    WindowSnapshot.EMPTY,
                    CursorSnapshot.ORIGIN)));

    GameTestHelpers.assertTrue(
        helper,
        "Hotbar response is not available!",
        response.get(ResponseField.AVAILABLE.wireName()).getAsBoolean());

    JsonObject hotbar = response.getAsJsonObject("hotbar");
    GameTestHelpers.assertEquals(
        helper,
        "Selected slot is wrong on the wire!",
        SELECTED_SLOT,
        hotbar.get("selectedSlot").getAsInt());

    JsonArray slots = hotbar.getAsJsonArray("slots");
    GameTestHelpers.assertEquals(
        helper, "Slot count is wrong on the wire!", HotbarSnapshot.SLOT_COUNT, slots.size());
    GameTestHelpers.assertEquals(
        helper,
        "Item of slot 0 is wrong on the wire!",
        SWORD_ITEM,
        slots.get(0).getAsJsonObject().get("item").getAsString());
    GameTestHelpers.assertEquals(
        helper,
        "Count of slot 1 is wrong on the wire!",
        STONE_COUNT,
        slots.get(1).getAsJsonObject().get("count").getAsInt());
    GameTestHelpers.assertEquals(
        helper,
        "Damage of slot 2 is wrong on the wire!",
        PICKAXE_DAMAGE,
        slots.get(2).getAsJsonObject().get("damage").getAsInt());
    GameTestHelpers.assertEquals(
        helper,
        "Empty slot 8 is wrong on the wire!",
        ItemStackSnapshot.AIR_ITEM,
        slots.get(8).getAsJsonObject().get("item").getAsString());

    helper.succeed();
  }
}
