package dev.southside.utils;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import dev.southside.patch.McAccess;

public interface IGameRendererExt {
   void southside$flushGui();

   GpuBufferSlice southside$getNoFogBuffer();

   static void flushGui() {
      McAccess.flushGui();
   }

   static GpuBufferSlice getNoFogBuffer() {
      return McAccess.getNoFogBuffer();
   }
}
