package dev.southside.utils;

import net.minecraft.client.Minecraft;
import net.neoforged.fml.loading.FMLEnvironment;

public class FabricPlatformImpl implements OneConfigPlatform {
   private static long timestamp;

   @Override
   public OneConfigPlatform.Mode getMode() {
      return OneConfigPlatform.Mode.FORGE;
   }

   @Override
   public boolean isOnThread() {
      return Minecraft.getInstance().isSameThread();
   }

   @Override
   public int getHeight() {
      return (int)timestamp;
   }

   @Override
   public boolean isDevelopmentEnvironment() {
      return !FMLEnvironment.isProduction();
   }

   static {
      long l = 2556407591626354440L;
      timestamp = l;
   }
}
