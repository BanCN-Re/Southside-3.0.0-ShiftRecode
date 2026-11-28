package dev.southside.utils;

import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class MissHitResult extends HitResult {
   public MissHitResult(Vec3 vec) {
      super(vec);
   }

   public Type getType() {
      return Type.MISS;
   }
}
