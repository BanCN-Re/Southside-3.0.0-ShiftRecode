package dev.southside.event.events;

public class DisableRotationEvent {
   private boolean disableRotation;

   public void setDisableRotation(boolean flag) {
      this.disableRotation = flag;
   }

   public DisableRotationEvent(boolean flag) {
      this.disableRotation = flag;
   }

   public boolean isDisableRotation() {
      return this.disableRotation;
   }
}
