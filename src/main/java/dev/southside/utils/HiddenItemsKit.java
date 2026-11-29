package dev.southside.utils;

import dev.southside.Southside;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTab.Row;
import net.minecraft.world.item.CreativeModeTab.TabVisibility;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.RegisterEvent;

public final class HiddenItemsKit {
   private static final String DEFAULT_TEXT = "/assets/southside/items/two_b_op_kit.nbt";
   private static final long DEFAULT_LONG = 1048576L;

   private HiddenItemsKit() {
   }

   public static void onRegister(RegisterEvent event) {
      if (!event.getRegistryKey().equals(Registries.CREATIVE_MODE_TAB)) {
         return;
      }

      CompoundTag nbtCompound = getNbtCompound();
      event.register(
         Registries.CREATIVE_MODE_TAB,
         helper -> helper.register(
            Identifier.fromNamespaceAndPath("southside", "special_items"),
            new CreativeModeTab.Builder(Row.TOP, 0)
               .title(Component.translatable("itemGroup.southside.special_items"))
               .icon(Items.BARRIER::getDefaultInstance)
               .displayItems(
                  (displayContext, entries) -> {
                     for (Item item : new Item[]{
                        Items.BARRIER,
                        Items.LIGHT,
                        Items.STRUCTURE_VOID,
                        Items.STRUCTURE_BLOCK,
                        Items.JIGSAW,
                        Items.COMMAND_BLOCK,
                        Items.CHAIN_COMMAND_BLOCK,
                        Items.REPEATING_COMMAND_BLOCK,
                        Items.COMMAND_BLOCK_MINECART,
                        Items.DEBUG_STICK,
                        Items.KNOWLEDGE_BOOK,
                        Items.PETRIFIED_OAK_SLAB,
                        Items.SPAWNER,
                        Items.TRIAL_SPAWNER,
                        Items.VAULT,
                        Items.BEDROCK,
                        Items.END_PORTAL_FRAME
                     }) {
                        entries.accept(item, TabVisibility.PARENT_TAB_ONLY);
                     }

                     if (nbtCompound != null) {
                        ItemStack.CODEC
                           .parse(displayContext.holders().createSerializationContext(NbtOps.INSTANCE), nbtCompound)
                           .result()
                           .filter(stack -> !stack.isEmpty())
                           .ifPresent(stack2 -> entries.accept(stack2.copyWithCount(1), TabVisibility.PARENT_TAB_ONLY));
                     }
                  }
               )
               .build()
         )
      );
   }

   private static CompoundTag getNbtCompound() {
      try (InputStream resourceAsStream = dev.southside.patch.PayloadResources.open("/assets/southside/items/two_b_op_kit.nbt", HiddenItemsKit.class)) {
         if (resourceAsStream == null) {
            throw new IOException("Missing resource: /assets/southside/items/two_b_op_kit.nbt");
         } else {
            return NbtIo.read(new DataInputStream(new BufferedInputStream(resourceAsStream)), NbtAccounter.create(DEFAULT_LONG));
         }
      } catch (IOException e) {
         Southside.LOGGER.warn("Could not load the hidden items kit", e);
         return null;
      }
   }
}
