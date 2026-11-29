package dev.southside.event.events;

public class YawEvent {
   public float yaw;

   public YawEvent(float f) {
      this.yaw = f;
   }

   public void setYaw(float f) {
      this.yaw = f;
   }

   public float getYaw() {
      return this.yaw;
   }
}
