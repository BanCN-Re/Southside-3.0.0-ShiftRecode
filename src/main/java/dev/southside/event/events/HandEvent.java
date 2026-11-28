package dev.southside.event.events;

import com.google.gson.annotations.SerializedName;
import dev.southside.utils.CancellableEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public class HandEvent extends CancellableEvent {
   @SerializedName("hand")
   public InteractionHand hand;
   @SerializedName("itemStack")
   public ItemStack itemStack;

   public HandEvent(InteractionHand hand2, ItemStack stack) {
      this.hand = hand2;
      this.itemStack = stack;
   }

   public void setItemStack(ItemStack stack) {
      this.itemStack = stack;
   }

   public void setItemStack2(ItemStack stack) {
      this.itemStack = stack;
   }

   public InteractionHand getHand() {
      return this.hand;
   }

   public ItemStack getItemStack() {
      return this.itemStack;
   }
}
