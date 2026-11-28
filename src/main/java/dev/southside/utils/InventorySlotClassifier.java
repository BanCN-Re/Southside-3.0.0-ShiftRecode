package dev.southside.utils;

import dev.southside.module.impl.world.Scaffold;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.WritableBookItem;
import net.minecraft.world.item.WrittenBookItem;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;

public class InventorySlotClassifier {
   public static final Minecraft mc = Minecraft.getInstance();
   private static final long DEFAULT_LONG = 8983992343849861220L;

   private static boolean isValidItem(ItemStack stack) {
      return InventoryUtils.isEmpty(stack);
   }

   public static boolean matchesSlot(Slot slot) {
      ItemStack stack = slot.getItem();
      return !stack.isEmpty() && (stack.getItem() == Items.EGG || stack.getItem() == Items.SNOWBALL) && isValidItem(stack);
   }

   public static boolean matchesSlotEx(Slot slot) {
      ItemStack stack = slot.getItem();
      return !stack.isEmpty() && stack.getItem() instanceof BowItem && isValidItem(stack);
   }

   public static boolean matchesSlotAlt(Slot slot) {
      ItemStack stack = slot.getItem();
      return !stack.isEmpty() && stack.getItem() instanceof CrossbowItem && isValidItem(stack);
   }

   public static boolean matchesSlotImpl(Slot slot) {
      ItemStack stack = slot.getItem();
      return !stack.isEmpty() && stack.getItem() instanceof SwordItem;
   }

   public static boolean matchesSlotDirect(Slot slot) {
      ItemStack stack = slot.getItem();
      return !stack.isEmpty() && stack.getItem() instanceof AxeItem && !isValidItemAlt(stack) && isValidItem(stack);
   }

   public static boolean matchesSlotSafe(Slot slot) {
      ItemStack stack = slot.getItem();
      return !stack.isEmpty() && stack.getItem() instanceof PickaxeItem && isValidItem(stack);
   }

   public static boolean matchesSlotCustom(Slot slot) {
      ItemStack stack = slot.getItem();
      return !stack.isEmpty() && stack.getItem() instanceof ShovelItem && isValidItem(stack);
   }

   public static boolean matchesSlotWithOffset(Slot slot) {
      ItemStack stack = slot.getItem();
      return !stack.isEmpty() && stack.getItem() instanceof FishingRodItem && isValidItem(stack);
   }

   public static boolean matchesSlotByIndex(Slot slot) {
      ItemStack stack = slot.getItem();
      return !stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem && !Scaffold.invalidBlocks.contains(blockItem.getBlock()) && isValidItem(stack);
   }

   public static boolean matchesSlotInternal(Slot slot) {
      ItemStack stack = slot.getItem();
      return !stack.isEmpty() && stack.getItem() instanceof AxeItem && isValidItemAlt(stack) && isValidItem(stack) && !isValidItemEx(stack);
   }

   private static boolean isValidItemEx(ItemStack stack) {
      return stack.getHoverName().getString().contains("一刀")
         || !stack.getComponents().isEmpty() && stack.getComponents().toString().contains("一刀")
         || stack.getItem() == Items.GOLDEN_AXE && EnchantmentUtils.computeInt(Enchantments.SHARPNESS, stack) > (int)DEFAULT_LONG;
   }

   public static boolean isValidItemAlt(ItemStack stack) {
      return InventoryUtils.isEmptyV3(stack);
   }

   public static boolean isValidItemImpl(ItemStack stack) {
      return InventoryUtils.isValidItemSafe(stack);
   }

   public static boolean isValidItemDirect(ItemStack stack) {
      if (stack.isEmpty()) {
         return true;
      }

      Item item = stack.getItem();
      return item instanceof BlockItem blockItem
         ? blockItem.getBlock() != Blocks.ENCHANTING_TABLE && blockItem.getBlock() != Blocks.COBWEB
         : !(item instanceof WrittenBookItem)
            && !(item instanceof WritableBookItem)
            && !(item instanceof ExperienceBottleItem)
            && !(item instanceof FireworkRocketItem)
            && item != Items.WHEAT_SEEDS
            && item != Items.BEETROOT_SEEDS
            && item != Items.MELON_SEEDS
            && item != Items.PUMPKIN_SEEDS
            && item != Items.FLINT_AND_STEEL;
   }

   public static float computeFloat(ItemStack stack) {
      return InventoryUtils.computeFloatSafe(stack);
   }

   public static float computeFloatEx(ItemStack stack) {
      return InventoryUtils.computeFloatCustom(stack);
   }

   public static float computeFloatAlt(ItemStack stack) {
      return InventoryUtils.computeFloatDirect(stack);
   }

   public static float computeFloatImpl(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         float f = 0.0F;
         if (stack.getItem() instanceof AxeItem && isValidItemAlt(stack)) {
            Item item = stack.getItem();
            if (item == Items.WOODEN_AXE || item == Items.GOLDEN_AXE) {
               f += 4.0F;
            } else if (item == Items.STONE_AXE) {
               f += 5.0F;
            } else if (item == Items.IRON_AXE) {
               f += 6.0F;
            } else if (item == Items.DIAMOND_AXE) {
               f += 7.0F;
            }
         }

         int n = EnchantmentUtils.computeInt(Enchantments.SHARPNESS, stack);
         if (n > 0) {
            f += 1.0F + (n - 1) * 0.5F;
         }

         return f;
      } else {
         return 0.0F;
      }
   }

   public static float computeFloatDirect(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         float f = 0.0F;
         if (stack.getItem() instanceof SwordItem) {
            f += stack.getDamageValue() + 1.0F;
         }

         int n = EnchantmentUtils.computeInt(Enchantments.SHARPNESS, stack);
         if (n > 0) {
            f += 1.0F + (n - 1) * 0.5F;
         }

         return f;
      } else {
         return 0.0F;
      }
   }

   public static float computeFloatSafe(ItemStack stack) {
      return InventoryUtils.computeFloatEx(stack);
   }

   public static float computeFloatCustom(ItemStack stack) {
      return InventoryUtils.computeFloat(stack);
   }

   public static float computeFloat(EquipmentSlot equipmentSlot) {
      if (equipmentSlot == null) {
         return 0.0F;
      }

      return switch (equipmentSlot) {
         case HEAD -> computeFloatCustom((ItemStack)mc.player.getInventory().armor.get(3));
         case CHEST -> computeFloatCustom((ItemStack)mc.player.getInventory().armor.get(2));
         case LEGS -> computeFloatCustom((ItemStack)mc.player.getInventory().armor.get(1));
         case FEET -> computeFloatCustom((ItemStack)mc.player.getInventory().armor.get(0));
         default -> 0.0F;
      };
   }

   public static List<Slot> collectItems() {
      return new ArrayList<>(mc.player.containerMenu.slots);
   }

   public static boolean matchesSlotHelper(Slot slot) {
      return slot.container != mc.player.getInventory();
   }

   private static Optional<Slot> getOptional(Predicate<Slot> predicate, Comparator<Slot> comparator) {
      return collectItems().stream().filter(predicate).sorted(comparator).filter(InventorySlotClassifier::matchesSlotHelper).findFirst();
   }

   private static int computeInt(float f) {
      return -((int)(f * 100.0F));
   }

   public static double computeDouble(Slot slot) {
      return -slot.getItem().getCount();
   }

   public static ItemStack getItemStack9() {
      return getOptional(InventorySlotClassifier::matchesSlotByIndex, Comparator.comparingDouble(InventorySlotClassifier::computeDouble))
         .<ItemStack>map(Slot::getItem)
         .orElse(null);
   }

   public static ItemStack getItemStack5() {
      return getOptional(InventorySlotClassifier::matchesSlotImpl, Comparator.comparingInt(slot -> (int)(computeFloatDirect(slot.getItem()) * 100.0F)))
         .<ItemStack>map(Slot::getItem)
         .orElse(null);
   }

   public static ItemStack getItemStack2() {
      return getOptional(InventorySlotClassifier::matchesSlotInternal, Comparator.comparingInt(slot -> computeInt(computeFloatImpl(slot.getItem()))))
         .<ItemStack>map(Slot::getItem)
         .orElse(null);
   }

   public static ItemStack getItemStack() {
      return getOptional(InventorySlotClassifier::matchesSlotDirect, Comparator.comparingInt(slot -> computeInt(computeFloatSafe(slot.getItem()))))
         .<ItemStack>map(Slot::getItem)
         .orElse(null);
   }

   public static ItemStack getItemStack6() {
      return getOptional(InventorySlotClassifier::matchesSlotSafe, Comparator.comparingDouble(slot -> -computeFloatSafe(slot.getItem())))
         .<ItemStack>map(Slot::getItem)
         .orElse(null);
   }

   public static ItemStack getItemStack8() {
      return getOptional(InventorySlotClassifier::matchesSlotCustom, Comparator.comparingInt(slot -> computeInt(computeFloatImpl(slot.getItem()))))
         .<ItemStack>map(Slot::getItem)
         .orElse(null);
   }

   public static ItemStack getItemStack10() {
      return getOptional(InventorySlotClassifier::matchesSlotAlt, Comparator.comparingInt(slot -> computeInt(computeFloatAlt(slot.getItem()))))
         .<ItemStack>map(Slot::getItem)
         .orElse(null);
   }

   public static ItemStack getItemStack3() {
      return getOptional(InventorySlotClassifier::matchesSlotEx, Comparator.comparingInt(slot -> computeInt(computeFloat(slot.getItem()))))
         .<ItemStack>map(Slot::getItem)
         .orElse(null);
   }

   public static ItemStack getItemStack4() {
      return getOptional(InventorySlotClassifier::matchesSlotEx, Comparator.comparingInt(slot -> computeInt(computeFloatEx(slot.getItem()))))
         .<ItemStack>map(Slot::getItem)
         .orElse(null);
   }

   public static ItemStack getItemStack7() {
      return collectItems()
         .stream()
         .filter(InventorySlotClassifier::matchesSlotWithOffset)
         .filter(InventorySlotClassifier::matchesSlotHelper)
         .<ItemStack>map(Slot::getItem)
         .findFirst()
         .orElse(null);
   }

   public static float getProgress() {
      return getOptional(InventorySlotClassifier::matchesSlotImpl, Comparator.comparingDouble(slot -> computeFloatDirect(slot.getItem())))
         .map(slot2 -> computeFloatDirect(slot2.getItem()))
         .orElse(0.0F);
   }

   public static float getProgressEx() {
      return getOptional(InventorySlotClassifier::matchesSlotDirect, Comparator.comparingDouble(slot -> -computeFloatSafe(slot.getItem())))
         .map(slot2 -> computeFloatSafe(slot2.getItem()))
         .orElse(0.0F);
   }

   public static float getProgressAlt() {
      return getOptional(InventorySlotClassifier::matchesSlotSafe, Comparator.comparingDouble(slot -> -computeFloatSafe(slot.getItem())))
         .map(slot2 -> computeFloatSafe(slot2.getItem()))
         .orElse(0.0F);
   }

   public static float getProgressImpl() {
      return getOptional(InventorySlotClassifier::matchesSlotCustom, Comparator.comparingDouble(slot -> -computeFloatSafe(slot.getItem())))
         .map(slot2 -> computeFloatSafe(slot2.getItem()))
         .orElse(0.0F);
   }

   public static float getProgressDirect() {
      return getOptional(InventorySlotClassifier::matchesSlotAlt, Comparator.comparingDouble(slot -> -computeFloatAlt(slot.getItem())))
         .map(slot2 -> computeFloatAlt(slot2.getItem()))
         .orElse(0.0F);
   }

   public static float getProgressSafe() {
      return getOptional(InventorySlotClassifier::matchesSlotEx, Comparator.comparingDouble(slot -> -computeFloat(slot.getItem())))
         .map(slot2 -> computeFloat(slot2.getItem()))
         .orElse(0.0F);
   }

   public static float getProgressCustom() {
      return getOptional(InventorySlotClassifier::matchesSlotEx, Comparator.comparingDouble(slot -> -computeFloatEx(slot.getItem())))
         .map(slot2 -> computeFloatEx(slot2.getItem()))
         .orElse(0.0F);
   }

   public static int computeInt(Item item) {
      NonNullList main = mc.player.getInventory().items;

      for (int i = 0; i < main.size(); i++) {
         if (((ItemStack)main.get(i)).getItem() == item) {
            return i;
         }
      }

      return -1;
   }
}
