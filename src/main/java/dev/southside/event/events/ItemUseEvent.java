package dev.southside.event.events;

import com.google.gson.annotations.SerializedName;
import dev.southside.utils.CancellableEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public class ItemUseEvent extends CancellableEvent {
   @SerializedName("hand")
   public InteractionHand hand;
   @SerializedName("itemStack")
   public ItemStack itemStack;

   public ItemStack getItemStack() {
      return this.itemStack;
   }

   public InteractionHand getHand() {
      return this.hand;
   }

   public ItemUseEvent(InteractionHand hand2, ItemStack stack) {
      this.hand = hand2;
      this.itemStack = stack;
   }
}
