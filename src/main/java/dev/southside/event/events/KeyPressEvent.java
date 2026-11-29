package dev.southside.event.events;

public class KeyPressEvent {
   public int keyCode;

   public KeyPressEvent(int n) {
      this.keyCode = n;
   }

   public int getKeyCode() {
      return this.keyCode;
   }
}
