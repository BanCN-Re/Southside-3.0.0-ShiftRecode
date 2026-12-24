package dev.southside.event.events;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public class DrawContextEvent {
   public GuiGraphicsExtractor drawContext;
   public float tickDelta;

   public DrawContextEvent(GuiGraphicsExtractor context, float f) {
      this.drawContext = context;
      this.tickDelta = f;
   }

   public GuiGraphicsExtractor getDrawContext() {
      return this.drawContext;
   }

   public float getTickDelta() {
      return this.tickDelta;
   }
}
