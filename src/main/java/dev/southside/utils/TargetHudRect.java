package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import java.awt.Color;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import org.joml.Matrix3x2fStack;

public class TargetHudRect {
   private static final float DEFAULT_FLOAT = 160.0F;
   private static final float DEFAULT_FLOAT_VALUE = 40.0F;
   @SerializedName("offsetAnimation")
   public final SmoothFloat offsetAnimation = new SmoothFloat(3.0F, 0.0F);
   @SerializedName("healthAnimation")
   public final SmoothFloat healthAnimation = new SmoothFloat(3.0F, 1.0F);
   @SerializedName("player")
   public AbstractClientPlayer player;

   public TargetHudRect(AbstractClientPlayer player2) {
      this.player = player2;
   }

   public void fromHsb(long l, float f, float f2, float f3) {
      if (!(this.offsetAnimation.getValue() < -(40.0F * f))) {
         float f4 = this.offsetAnimation.getValue() + f3;
         float f5 = 160.0F * f;
         float f6 = 40.0F * f;
         float f7 = f;
         NanoVGHelper nvg = NanoVGHelper.INSTANCE;
         nvg.drawRect(l, f2, f4, f5, f6, 855638015);
         nvg.drawRect(l, f2 + f7, f4 + f7, f5 - f7 * 2.0F, f6 - f7 * 2.0F, 1679037460);
         nvg.draw(l, this.player.getDisplayName().getString(), f2 + 44.0F * f, f4 + 11.0F * f, -1, 10.0F * f, OneConfigFonts.REGULAR);
         float f8 = f2 + 44.0F * f;
         float f9 = f4 + 25.0F * f;
         float f10 = f5 - 54.0F * f;
         float f11 = 6.0F * f;
         nvg.drawRect(l, f8, f9, f10, f11, 1342177280);
         float f12 = this.player.getHealth() / this.player.getMaxHealth();
         this.healthAnimation.setTarget(f12);
         float f13 = f10 * this.healthAnimation.getValue();
         int n = Color.HSBtoRGB(Math.max(0.0F, f12) / 3.0F, 1.0F, 1.0F);
         nvg.drawRect(l, f8, f9, f13, f11, n);
      }
   }

   public void render(GuiGraphics context, float f, float f2, float f3) {
      Matrix3x2fStack matrices = context.pose();
      matrices.pushMatrix();
      matrices.translate(f2, f3 + this.offsetAnimation.getValue());
      float f4 = 28.0F * f;
      float f5 = 8.0F * f;
      float f6 = (40.0F * f - f4) / 2.0F;
      PlayerFaceRenderer.draw(context, this.player.getSkin(), (int)f5, (int)f6, (int)f4);
      matrices.popMatrix();
   }
}
