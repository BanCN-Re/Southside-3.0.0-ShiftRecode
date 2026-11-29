package dev.southside.event.events;

import dev.southside.utils.CancellableEvent;

public class MessageEvent extends CancellableEvent {
   public String message;

   public MessageEvent(String text) {
      this.message = text;
   }

   public void setMessage(String text) {
      this.message = text;
   }

   public String getMessage() {
      return this.message;
   }
}
