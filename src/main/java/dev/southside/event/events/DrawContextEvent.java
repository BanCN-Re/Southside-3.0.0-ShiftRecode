package dev.southside.event.events;

import net.minecraft.client.gui.GuiGraphics;

public class DrawContextEvent {
   public GuiGraphics drawContext;
   public float tickDelta;

   public DrawContextEvent(GuiGraphics context, float f) {
      this.drawContext = context;
      this.tickDelta = f;
   }

   public GuiGraphics getDrawContext() {
      return this.drawContext;
   }

   public float getTickDelta() {
      return this.tickDelta;
   }
}
