package dev.southside.event.events;

public class JumpYawEvent {
   public float yaw;

   public float getYaw() {
      return this.yaw;
   }

   public void setYaw(float f) {
      this.yaw = f;
   }

   public JumpYawEvent(float f) {
      this.yaw = f;
   }
}
