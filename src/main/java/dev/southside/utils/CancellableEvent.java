package dev.southside.utils;

public abstract class CancellableEvent implements ICancellable {
   public boolean cancelled;

   @Override
   public boolean isCancelled() {
      return this.cancelled;
   }

   @Override
   public void setCancelled(boolean flag) {
      this.cancelled = flag;
   }
}
