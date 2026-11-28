package dev.southside.utils.misc;

import dev.southside.utils.Rotation;
import net.minecraft.world.phys.Vec3;

public record PositionRecord(Vec3 position, Rotation rotation) {
   public Vec3 getPosition() {
      return this.position;
   }

   public Rotation getRotation() {
      return this.rotation;
   }
}
