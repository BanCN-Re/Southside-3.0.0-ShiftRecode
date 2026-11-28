package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.southside.render.UIMatrixStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import org.joml.Matrix4f;

public class GLPlatformImpl implements IGLPlatform {
   @SerializedName("textRenderer")
   private final Font textRenderer;
   private static final long a = 8212855494427017456L;

   public GLPlatformImpl() {
      this.textRenderer = MinecraftAccess.getMc().font;
   }

   @Override
   public void runTask(Runnable action) {
      action.run();
   }

   @Override
   public float computeFloat(UIMatrixStack matrices, String text, float f, float f2, int n, boolean flag) {
      Matrix4f matrix = matrices == null ? new Matrix4f() : matrices.getModelRecord().getModel();
      RenderDrawBuffer renderDrawBuffer = RenderContextHolder.renderDrawBuffer.getRenderDrawBuffer(matrix);
      BufferSource vertexConsumers = renderDrawBuffer.getVertexConsumers();
      this.textRenderer.drawInBatch(text, f, f2, n, flag, renderDrawBuffer.getMatrix(), vertexConsumers, DisplayMode.NORMAL, 0, (int)a);
      vertexConsumers.endBatch();
      return this.textRenderer.width(text);
   }

   @Override
   public int getWidth(String text) {
      return MinecraftAccess.getMc().font.width(text);
   }

   @Override
   public void render(UIMatrixStack matrices, float f, float f2, float f3, float f4, int n) {
      Matrix4f model = matrices.getModelRecord().getModel();
      if (f < f3) {
         float f5 = f;
         f = f3;
         f3 = f5;
      }

      if (f2 < f4) {
         float f6 = f2;
         f2 = f4;
         f4 = f6;
      }

      float f7 = ARGB.alpha(n) / 255.0F;
      float f8 = ARGB.red(n) / 255.0F;
      float f9 = ARGB.green(n) / 255.0F;
      float f10 = ARGB.blue(n) / 255.0F;
      BufferSource vertexConsumers = RenderContextHolder.renderDrawBufferValue.getRenderDrawBuffer(model).getVertexConsumers();
      VertexConsumer buffer = vertexConsumers.getBuffer(RenderTypes.debugQuads());
      buffer.addVertex(model, f, f2, 0.0F).setColor(f8, f9, f10, f7);
      buffer.addVertex(model, f, f4, 0.0F).setColor(f8, f9, f10, f7);
      buffer.addVertex(model, f3, f4, 0.0F).setColor(f8, f9, f10, f7);
      buffer.addVertex(model, f3, f2, 0.0F).setColor(f8, f9, f10, f7);
      vertexConsumers.endBatch();
   }
}
