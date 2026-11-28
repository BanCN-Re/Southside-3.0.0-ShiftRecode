package dev.southside.utils;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public class EnchantmentUtils {
   public static int computeInt(ResourceKey<Enchantment> registryKey, ItemStack stack) {
      return stack == null
         ? 0
         : stack.getEnchantments()
            .keySet()
            .stream()
            .filter(registryEntry -> registryEntry.is(registryKey))
            .mapToInt(registryEntry2 -> EnchantmentHelper.getItemEnchantmentLevel(registryEntry2, stack))
            .findFirst()
            .orElse(0);
   }
}
