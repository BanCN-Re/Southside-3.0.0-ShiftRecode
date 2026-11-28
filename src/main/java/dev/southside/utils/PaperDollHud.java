package dev.southside.utils;

import cc.polyfrost.oneconfig.hud.Hud;
import com.google.gson.annotations.SerializedName;
import dev.southside.module.values.BooleanValue;
import dev.southside.render.UIMatrixStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class PaperDollHud extends Hud {
   private static final float DEFAULT_FLOAT = 64.0F;
   private static final float DEFAULT_FLOAT_VALUE = 60.0F;
   private static final Quaternionf orientation = new Quaternionf().rotationZ((float) Math.PI).rotateX((float) (-Math.PI / 18));
   @SerializedName("alwaysShow")
   public final BooleanValue alwaysShow = new BooleanValue("Always Show", true);
   @SerializedName("renderState")
   private final AvatarRenderState renderState = new AvatarRenderState();

   public PaperDollHud() {
      super(8.0F, 28.0F);
      this.resetPosition();
   }

   @Override
   public void draw(GuiGraphics context, UIMatrixStack matrices, float f, float f2, float f3, boolean flag) {
      LocalPlayer player = mc.player;
      if (mc.level != null && player != null && !player.isSpectator() && player.isAlive() && !player.isSleeping()) {
         if (flag || !mc.options.hideGui && ((Boolean)this.alwaysShow.getValue() || isValid(player))) {
            if (mc.getEntityRenderDispatcher().getRenderer(player) instanceof AvatarRenderer playerEntityRenderer) {
               float tickDelta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
               playerEntityRenderer.extractRenderState(player, this.renderState, tickDelta);
               float f4 = this.renderState.isFallFlying ? this.renderState.fallFlyingScale() : this.renderState.swimAmount;
               float interpolated = Mth.rotLerp(tickDelta, player.yBodyRotO, player.yBodyRot);
               this.renderState.bodyRot = 205.0F + 40.0F * f4;
               this.renderState.yRot = Mth.clamp(Mth.wrapDegrees(player.getViewYRot(tickDelta) - interpolated), -60.0F, 60.0F);
               this.renderState.xRot = Mth.clamp(player.getViewXRot(tickDelta), -65.0F, 65.0F) * (1.0F - f4);
               this.renderState.shouldApplyFlyingYRot = false;
               this.renderState.nameTag = null;
               this.renderState.scoreText = null;
               this.renderState.isInvisible = false;
               this.renderState.isInvisibleToPlayer = false;
               this.renderState.outlineColor = 0;
               this.renderState.shadowPieces.clear();
               this.renderState.boundingBoxWidth /= this.renderState.scale;
               this.renderState.boundingBoxHeight /= this.renderState.scale;
               float scale = 24.0F * f3 / this.renderState.scale;
               this.renderState.scale = 1.0F;
               int x0 = Math.round(f);
               int y0 = Math.round(f2);
               int x1 = Math.round(f + 64.0F * f3);
               int y1 = Math.round(f2 + 60.0F * f3);
               Vector3f translation = new Vector3f(0.0F, this.renderState.boundingBoxHeight / 2.0F + (this.renderState.isVisuallySwimming ? 0.0F : 0.1F * f4), 0.0F);
               context.submitEntityRenderState(this.renderState, scale, translation, orientation, new Quaternionf(), x0, y0, x1, y1);
            }
         }
      }
   }

   private static boolean isValid(LocalPlayer player) {
      return player.walkAnimation.isMoving()
         || player.isSprinting()
         || player.isCrouching()
         || player.isSwimming()
         || player.isFallFlying()
         || !player.onGround()
         || player.isUsingItem()
         || player.swinging;
   }

   @Override
   public float computeFloat(float f, boolean flag) {
      return 64.0F * f;
   }

   @Override
   public float setScale(float f, boolean flag) {
      return 60.0F * f;
   }
}
