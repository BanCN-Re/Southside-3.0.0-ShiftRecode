package dev.southside.utils;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class EntityDistanceUtils {
   public static double computeDistance(Player player, Entity entity) {
      Vec3 eyePos = player.getEyePosition();
      AABB boundingBox = entity.getBoundingBox();
      double x = eyePos.x;
      double y = eyePos.y;
      double z = eyePos.z;
      double minX = boundingBox.minX;
      double minY = boundingBox.minY;
      double minZ = boundingBox.minZ;
      double maxX = boundingBox.maxX;
      double maxY = boundingBox.maxY;
      double maxZ = boundingBox.maxZ;
      double d = Math.max(minX, Math.min(x, maxX));
      double d2 = Math.max(minY, Math.min(y, maxY));
      double d3 = Math.max(minZ, Math.min(z, maxZ));
      Vec3 vec = new Vec3(d, d2, d3);
      return eyePos.distanceTo(vec);
   }
}
