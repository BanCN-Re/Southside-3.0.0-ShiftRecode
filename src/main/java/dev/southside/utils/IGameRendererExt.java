package dev.southside.utils;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.Minecraft;

public interface IGameRendererExt {
   void southside$flushGui();

   GpuBufferSlice southside$getNoFogBuffer();

   static void flushGui() {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.gameRenderer instanceof IGameRendererExt ext) {
         ext.southside$flushGui();
      }
   }

   static GpuBufferSlice getNoFogBuffer() {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.gameRenderer instanceof IGameRendererExt ext) {
         return ext.southside$getNoFogBuffer();
      }
      return null;
   }
}
