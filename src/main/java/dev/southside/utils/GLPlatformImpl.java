package dev.southside.utils;

public class GLPlatformImpl implements IGLPlatform {
   @Override
   public void runTask(Runnable action) {
      action.run();
   }

   @Override
   public int getWidth(String text) {
      return MinecraftAccess.getMc().font.width(text);
   }
}
