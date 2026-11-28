package dev.southside.event.events;

import com.google.gson.annotations.SerializedName;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public class EntityAddEvent {
   @SerializedName("entity")
   public Entity entity;
   @SerializedName("world")
   public Level world;

   public EntityAddEvent(Entity entity2, Level world2) {
      this.entity = entity2;
      this.world = world2;
   }
}
