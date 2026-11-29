package dev.southside.event.events;

public class ButtonEvent {
   public int button;
   public int action;
   public int modifiers;

   public ButtonEvent(int n, int n2, int n3) {
      this.button = n;
      this.action = n2;
      this.modifiers = n3;
   }

   public int getButton() {
      return this.button;
   }

   public int getAction() {
      return this.action;
   }

   public int getModifiers() {
      return this.modifiers;
   }
}
