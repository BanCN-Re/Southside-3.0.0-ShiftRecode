package dev.southside.utils.misc;

import dev.southside.module.impl.world.sca.Line;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public record PointRecord(Vec3 point, Vec3 normal) {
   public static PointRecord getPointRecord2(Vec3 vec, Vec3 vec2, Vec3 vec3) {
      Vec3 dir = vec2.cross(vec3).normalize();
      if (Mth.equal(dir.lengthSqr(), 0.0)) {
         throw new IllegalArgumentException("Points must not be on the same line");
      } else {
         return new PointRecord(vec, dir);
      }
   }

   public Line getLine(PointRecord other) {
      double otherNormalX = other.normal.x;
      double otherNormalY = other.normal.y;
      double otherNormalZ = other.normal.z;
      double d = other.normal.dot(other.point);
      double normalX = this.normal.x;
      double normalY = this.normal.y;
      double normalZ = this.normal.z;
      double d2 = this.normal.dot(this.point);
      double d3 = normalX * otherNormalZ - otherNormalX * normalZ;
      double d4 = normalX * otherNormalY - otherNormalX * normalY;
      if (!Mth.equal(d3, 0.0)) {
         return new Line(
            new Vec3((-d * normalZ + d2 * otherNormalZ) / d3, 0.0, (d * normalX - d2 * otherNormalX) / d3),
            new Vec3((-otherNormalZ * normalY + normalZ * otherNormalY) / d3, 1.0, (otherNormalX * normalY - normalX * otherNormalY) / d3)
         );
      } else {
         return !Mth.equal(d4, 0.0)
            ? new Line(
               new Vec3((-d * normalY + d2 * otherNormalY) / d4, (d * normalX - d2 * otherNormalX) / d4, 0.0),
               new Vec3((-otherNormalY * normalZ + normalY * otherNormalZ) / d4, (otherNormalX * normalZ - normalX * otherNormalZ) / d4, 1.0)
            )
            : null;
      }
   }

   public static PointRecord getPointRecord(Vec3 vec, Vec3 vec2, Vec3 vec3) {
      Vec3 delta = vec2.subtract(vec);
      Vec3 delta2 = vec3.subtract(vec);
      return getPointRecord2(vec, delta, delta2);
   }

   public Double getDouble(Line line) {
      double d = this.point.dot(this.normal);
      double d2 = line.direction.dot(this.normal);
      return Mth.equal(d2, 0.0) ? null : (d - line.origin.dot(this.normal)) / d2;
   }

   public Vec3 computePosition(Line line) {
      Double val = this.getDouble(line);
      return val != null ? line.getPointAt(val) : null;
   }

   public Vec3 getPoint() {
      return this.point;
   }

   public Vec3 getNormal() {
      return this.normal;
   }
}
