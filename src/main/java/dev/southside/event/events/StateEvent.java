package dev.southside.event.events;

import dev.southside.event.Stage;

public class StateEvent {
   public Stage state;

   public void setState(Stage stage) {
      this.state = stage;
   }

   public StateEvent(Stage stage) {
      this.state = stage;
   }

   public Stage getState() {
      return this.state;
   }
}
