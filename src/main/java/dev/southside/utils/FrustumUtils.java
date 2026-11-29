package dev.southside.utils;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FrustumUtils {
   public static Frustum getFrustum() {
      return dev.southside.patch.StateStore.levelRendererFrustum;
   }

   private FrustumUtils() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   public static boolean isValidTarget(Entity entity) {
      Vec3 pos = dev.southside.patch.McAccess.getCameraEntity(IMinecraft.mc).position();
      return isBoxVisible(entity.getBoundingBox()) || entity.shouldRender(pos.x, pos.y, pos.z);
   }

   public static boolean isBoxVisible(AABB box) {
      Camera camera = IMinecraft.mc.gameRenderer.getMainCamera();
      Frustum frustum = getFrustum();
      if (frustum == null) {
         return false;
      }
      frustum.prepare(camera.position().x, camera.position().y, camera.position().z);
      return frustum.isVisible(box);
   }

   public static Vec3 computePosition(float f, float f2, float f3, float f4, float f5, float f6) {
      float tickDelta = IMinecraft.mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      double d = f + (f4 - f) * tickDelta - IMinecraft.mc.getEntityRenderDispatcher().camera.position().x();
      double d2 = f2 + (f5 - f2) * tickDelta - IMinecraft.mc.getEntityRenderDispatcher().camera.position().y();
      double d3 = f3 + (f6 - f3) * tickDelta - IMinecraft.mc.getEntityRenderDispatcher().camera.position().z();
      return new Vec3(d, d2, d3);
   }
}
