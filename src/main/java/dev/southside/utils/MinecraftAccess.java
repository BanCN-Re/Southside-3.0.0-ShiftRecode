package dev.southside.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.ClientLevel;

public class MinecraftAccess {
   public static Minecraft getMc() {
      return Minecraft.getInstance();
   }

   public static ClientLevel getClientWorld() {
      return getMc().level;
   }

   public static Options getGameOptions() {
      return getMc().options;
   }

   public static long getWindowHandle() {
      return getMc().getWindow().handle();
   }

   public static int getGuiScale() {
      return getHeight();
   }

   private static int getHeight() {
      return (Integer)getGameOptions().guiScale().get();
   }

   public static void setGuiScale(int n) {
      setValue(n);
   }

   public static void setValue(int n) {
      getGameOptions().guiScale().set(n);
   }
}
