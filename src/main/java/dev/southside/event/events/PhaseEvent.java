package dev.southside.event.events;

import dev.southside.event.Stage;

public class PhaseEvent {
   public Stage phase;

   public PhaseEvent(Stage stage) {
      this.phase = stage;
   }
}
