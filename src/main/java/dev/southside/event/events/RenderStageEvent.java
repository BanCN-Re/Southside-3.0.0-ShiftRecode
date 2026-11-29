package dev.southside.event.events;

import dev.southside.event.Stage;

public class RenderStageEvent {
   public Stage phase;
   public float tickDelta;

   public RenderStageEvent(Stage stage, float f) {
      this.phase = stage;
      this.tickDelta = f;
   }
}
