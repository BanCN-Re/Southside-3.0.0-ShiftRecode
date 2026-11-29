package dev.southside.gui;

import dev.southside.utils.NanoVGHelper;
import dev.southside.utils.OneConfigFonts;
import java.awt.Color;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class GuiMenuButton extends AbstractWidget {
   private final Runnable onPress;

   public GuiMenuButton(int x, int y, int widthIn, int heightIn, Component label, Runnable onPress) {
      super(x, y, 150, 25, label);
      this.onPress = onPress;
   }

   @Override
   protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
      // Drawn inside ModdedMainMenu's NanoVG pass via renderNanoVG(vg)
   }

   public void renderNanoVG(long vg) {
      if (!this.visible) {
         return;
      }
      float fontSize = 13.0F;
      String label = this.getMessage().getString();
      NanoVGHelper nanovg = NanoVGHelper.INSTANCE;
      float textWidth = nanovg.getTextWidth(vg, label, fontSize, OneConfigFonts.WQY_MICROHEI);
      nanovg.drawRoundedRect(
         vg,
         this.getX(),
         this.getY(),
         this.width,
         this.height,
         new Color(255, 255, 255, 200).getRGB(),
         5.0F
      );
      nanovg.drawTextEx(
         vg,
         label,
         this.getX() + (this.width / 2.0F) - textWidth / 2.0F,
         this.getY() + this.height / 2.0F,
         0xFF000000,
         fontSize,
         OneConfigFonts.WQY_MICROHEI
      );
   }

   @Override
   public void onClick(MouseButtonEvent event, boolean isDoubleClick) {
      if (this.onPress != null) {
         this.onPress.run();
      }
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput output) {
      this.defaultButtonNarrationText(output);
   }
}
