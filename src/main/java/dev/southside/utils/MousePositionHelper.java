package dev.southside.utils;

public class MousePositionHelper {
   public static final class Inner {
      public static double getX() {
         return dev.southside.patch.McAccess.getDouble(net.minecraft.client.MouseHandler.class, MinecraftAccess.getMc().mouseHandler, "xpos");
      }

      public static double getY() {
         return dev.southside.patch.McAccess.getDouble(net.minecraft.client.MouseHandler.class, MinecraftAccess.getMc().mouseHandler, "ypos");
      }
   }
}
