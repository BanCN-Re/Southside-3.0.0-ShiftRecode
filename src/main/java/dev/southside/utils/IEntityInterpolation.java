package dev.southside.utils;

import net.minecraft.world.phys.Vec3;

public interface IEntityInterpolation {
   Vec3 getInterpolatedPosition();

   void setInterpolatedPosition(Vec3 vec);

   Vec3 getTargetPosition();

   void setTargetPosition(Vec3 vec);

   int getInterpolationTicks();

   void setInterpolationTicks(int n);
}
