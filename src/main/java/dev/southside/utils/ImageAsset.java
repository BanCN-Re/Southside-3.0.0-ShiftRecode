package dev.southside.utils;

public class ImageAsset {
   public final String filePath;
   public final int flags;
   private static long timestamp;
   public ImageAsset(String text, int n) {
      this.filePath = text;
      this.flags = n;
   }

   public ImageAsset(String text) {
      this(text, (int)timestamp);
   }

   static {
      long l = 5106507216324657159L;
      timestamp = l;
   }
}
