package dev.southside.utils;

public class WindowMetrics {
   public static float getScaleFactor() {
      return (float)MinecraftAccess.getMc().getWindow().getGuiScale();
   }

   public static int getScaledWidth() {
      return MinecraftAccess.getMc().getWindow().getGuiScaledWidth();
   }

   public static int getScaledHeight() {
      return MinecraftAccess.getMc().getWindow().getGuiScaledHeight();
   }

   public static int getFramebufferWidth() {
      return MinecraftAccess.getMc().getWindow().getWidth();
   }

   public static int getFramebufferHeight() {
      return MinecraftAccess.getMc().getWindow().getHeight();
   }

   public static int getWindowWidth() {
      return MinecraftAccess.getMc().getWindow().getWidth();
   }

   public static int getWindowHeight() {
      return MinecraftAccess.getMc().getWindow().getHeight();
   }
}
