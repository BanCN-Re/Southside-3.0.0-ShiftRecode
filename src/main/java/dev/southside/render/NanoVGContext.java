package dev.southside.render;

import org.lwjgl.nanovg.NanoVGGL3;

public class NanoVGContext {
   public static long timestamp;

   public static void delete() {
      if (timestamp != 0L) {
         long ctx = timestamp;
         timestamp = 0L;
         NanoVGGL3.nvgDelete(ctx);
      }
   }
}
