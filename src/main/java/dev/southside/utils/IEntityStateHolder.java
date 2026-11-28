package dev.southside.utils;

import net.minecraft.world.entity.Entity;

public interface IEntityStateHolder {
   void setEntity(Entity entity);

   Entity getEntity();
}
