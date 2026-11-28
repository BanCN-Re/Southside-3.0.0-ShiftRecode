package dev.southside.module.impl.render;

import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import dev.southside.event.EventTarget;
import dev.southside.event.events.CameraEvent;
import dev.southside.event.events.ClientPlayerEntityEvent;
import dev.southside.event.events.DrawContextEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.values.BooleanValue;
import dev.southside.render.GlHelper;
import dev.southside.render.MSAA;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix4f;

public class Compass extends Module {
   @SerializedName("compassOnly")
   public final BooleanValue compassOnly = new BooleanValue("Compass Only", true);
   @SerializedName("noPlayerOnly")
   public final BooleanValue noPlayerOnly = new BooleanValue("No Player Only", true);
   @SerializedName("hasCompass")
   private boolean hasCompass;
   @SerializedName("spawnPosition")
   private BlockPos spawnPosition;
   @SerializedName("interpolatedYaw")
   private float interpolatedYaw;
   @SerializedName("interpolatedX")
   private double interpolatedX;
   @SerializedName("interpolatedZ")
   private double interpolatedZ;

   public Compass() {
      super(Category.Render, "Compass");
   }

   @EventTarget
   public void onCamera(CameraEvent cameraEvent) {
      if (mc2.player != null && mc2.level != null) {
         this.interpolatedX = Mth.lerp(cameraEvent.tickDelta, mc2.player.xOld, mc2.player.getX());
         this.interpolatedZ = Mth.lerp(cameraEvent.tickDelta, mc2.player.zOld, mc2.player.getZ());
         this.interpolatedYaw = Mth.lerp(cameraEvent.tickDelta, mc2.player.yBobO, mc2.player.yBob);
      }
   }

   @EventTarget
   public void onClientPlayerEntity(ClientPlayerEntityEvent clientPlayerEntityEvent) {
      if (mc2.player != null && mc2.level != null) {
         this.spawnPosition = mc2.level.getRespawnData().pos().immutable();
         this.hasCompass = false;

         for (int i = 0; i < mc2.player.getInventory().getContainerSize(); i++) {
            if (mc2.player.getInventory().getItem(i).is(Items.COMPASS)) {
               this.hasCompass = true;
               break;
            }
         }
      } else {
         this.hasCompass = false;
         this.spawnPosition = null;
      }
   }

   @EventTarget
   public void onDrawContext(DrawContextEvent drawContextEvent) {
      if (mc2.player != null
         && mc2.level != null
         && this.spawnPosition != null
         && (!(Boolean)this.compassOnly.getValue() || this.hasCompass)
         && (!(Boolean)this.noPlayerOnly.getValue() || !mc2.level.players().stream().anyMatch(player -> player != mc2.player))) {
         float f = (float)(
            Math.toDegrees(Math.atan2(this.spawnPosition.getZ() - this.interpolatedZ, this.spawnPosition.getX() - this.interpolatedX))
               - 90.0
               - this.interpolatedYaw
         );
         float f2 = mc2.getWindow().getGuiScaledWidth() / 2.0F;
         float f3 = mc2.getWindow().getGuiScaledHeight() / 2.0F;
         MSAA.runTask(() -> this.render(drawContextEvent.getDrawContext().pose(), f2, f3, f));
      }
   }

   private void render(Matrix3x2fStack matrices, float f, float f2, float f3) {
      matrices.pushMatrix();

      try {
         matrices.translate(f, f2);
         matrices.rotate((float)Math.toRadians(f3));
         matrices.translate(-f, -f2);
         Matrix4f positionMatrix = new Matrix4f(
            matrices.m00(), matrices.m01(), 0.0F, 0.0F,
            matrices.m10(), matrices.m11(), 0.0F, 0.0F,
            0.0F, 0.0F, 1.0F, 0.0F,
            matrices.m20(), matrices.m21(), 0.0F, 1.0F
         );
         float f4 = f2 - 45.0F;
         GlStateManager._enableBlend();
         GlStateManager._disableDepthTest();
         GlStateManager._disableCull();
         BufferBuilder bufferBuilder = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
         bufferBuilder.addVertex(positionMatrix, f, f4, 0.0F).setColor(-1);
         bufferBuilder.addVertex(positionMatrix, f - 5.0F, f4 + 10.0F, 0.0F).setColor(-1);
         bufferBuilder.addVertex(positionMatrix, f, f4 + 10.0F, 0.0F).setColor(-1);
         bufferBuilder.addVertex(positionMatrix, f + 5.0F, f4 + 10.0F, 0.0F).setColor(-1);
         GlHelper.drawMesh(bufferBuilder.build(), false, GlHelper.getGuiOrthoProjection(), new Matrix4f());
      } finally {
         GlStateManager._enableCull();
         GlStateManager._enableDepthTest();
         GlStateManager._disableBlend();
         matrices.popMatrix();
      }
   }
}
