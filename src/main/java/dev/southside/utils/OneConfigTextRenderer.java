package dev.southside.utils;

import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

public final class OneConfigTextRenderer {
   private static final Pattern COLOR_CODES = Pattern.compile("(?i)§[0-9a-f]");

   private OneConfigTextRenderer() {
   }

   public static void applyText(GuiGraphicsExtractor context, String text, float x, float y, int color, OneConfigTextRenderer.Mode mode, float scale) {
      Matrix3x2fStack pose = context.pose();
      pose.pushMatrix();
      pose.translate(x, y);
      pose.scale(scale, scale);
      Font font = Minecraft.getInstance().font;
      // A colour with no alpha means fully opaque, as the old batched text renderer treated it.
      int opaque = (color & 0xFC000000) == 0 ? color | 0xFF000000 : color;
      if (mode == OneConfigTextRenderer.Mode.FULL) {
         drawBorder(context, font, COLOR_CODES.matcher(text).replaceAll("§r"));
      }

      context.text(font, text, 0, 0, opaque, mode == OneConfigTextRenderer.Mode.SHADOW);
      pose.popMatrix();
   }

   private static void drawBorder(GuiGraphicsExtractor context, Font font, String text) {
      Matrix3x2fStack pose = context.pose();
      for (int xOff = -2; xOff <= 2; xOff++) {
         for (int yOff = -2; yOff <= 2; yOff++) {
            if (xOff * xOff != yOff * yOff) {
               pose.pushMatrix();
               pose.translate(xOff / 2.0F, yOff / 2.0F);
               context.text(font, text, 0, 0, 63 << 24, false);
               pose.popMatrix();
            }
         }
      }
   }

   public enum Mode {
      NONE,
      SHADOW,
      FULL;

      public static OneConfigTextRenderer.Mode fromOrdinal(int n) {
         return values()[n];
      }
   }
}
