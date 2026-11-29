package dev.southside.event.events;

import dev.southside.utils.CancellableEvent;
import net.minecraft.client.gui.screens.Screen;

public class ScreenEvent extends CancellableEvent {
   public Screen screen;

   public ScreenEvent(Screen screen2) {
      this.screen = screen2;
   }
}
