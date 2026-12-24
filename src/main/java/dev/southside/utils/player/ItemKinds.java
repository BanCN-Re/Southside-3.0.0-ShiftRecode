package dev.southside.utils.player;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;

/** Tool checks by item tag; 26.x no longer has an Item subclass per tool type. */
public final class ItemKinds {
   private ItemKinds() {
   }

   public static boolean isAxe(Item item) {
      return item.builtInRegistryHolder().is(ItemTags.AXES);
   }

   public static boolean isShovel(Item item) {
      return item.builtInRegistryHolder().is(ItemTags.SHOVELS);
   }

   public static boolean isHoe(Item item) {
      return item.builtInRegistryHolder().is(ItemTags.HOES);
   }
}
