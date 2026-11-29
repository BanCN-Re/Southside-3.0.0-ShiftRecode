package dev.southside.event.events;

import dev.southside.event.Stage;
import dev.southside.utils.CancellableEvent;
import net.minecraft.world.entity.Entity;

public class EntityEvent extends CancellableEvent {
   public Entity entity;
   public Stage phase;

   public EntityEvent(Entity entity2, Stage stage) {
      this.entity = entity2;
      this.phase = stage;
   }
}
