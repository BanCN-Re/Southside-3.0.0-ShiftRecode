package dev.southside.event.events;

import com.google.gson.annotations.SerializedName;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.Level;

public class EntityRemoveEvent {
   @SerializedName("entity")
   public Entity entity;
   @SerializedName("removalReason")
   public RemovalReason removalReason;
   @SerializedName("world")
   public Level world;

   public EntityRemoveEvent(Entity entity2, RemovalReason removalReason2, Level world2) {
      this.entity = entity2;
      this.removalReason = removalReason2;
      this.world = world2;
   }
}
