package dev.southside.event.events;

import com.google.gson.annotations.SerializedName;
import net.minecraft.client.gui.GuiGraphics;

public class DrawContextEvent {
   @SerializedName("drawContext")
   public GuiGraphics drawContext;
   @SerializedName("tickDelta")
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
