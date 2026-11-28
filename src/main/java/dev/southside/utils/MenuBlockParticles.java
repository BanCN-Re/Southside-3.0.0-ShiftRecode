package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

public final class MenuBlockParticles {
   private static final int DEFAULT_INT = 1024;
   private static final long DEFAULT_LONG = 50L;
   @SerializedName("particles")
   private final Deque<MenuBlockParticles.Inner> particles = new ArrayDeque<>();
   @SerializedName("landscape")
   private final MenuIslandLandscape landscape;
   @SerializedName("camera")
   private final Camera camera = new Camera();
   @SerializedName("loadedModels")
   private EntityModelSet loadedModels;
   @SerializedName("lastUpdate")
   private long lastUpdate;
   @SerializedName("remainder")
   private long remainder;

   public MenuBlockParticles(MenuIslandLandscape menuIslandLandscape) {
      this.landscape = menuIslandLandscape;
   }

   public void performAction(MenuIslandLandscape.Entry entry, long l) {
      this.update(l);
      BlockState state = entry.getState();
      if (!state.isAir() && state.shouldSpawnTerrainParticles()) {
         BlockPos pos = entry.getPos();
         entry.getOutline()
            .forAllBoxes(
               (d, d2, d3, d4, d5, d6) -> {
                  double d7 = Math.min(1.0, d4 - d);
                  double d8 = Math.min(1.0, d5 - d2);
                  double d9 = Math.min(1.0, d6 - d3);
                  int n = Math.max(2, Mth.ceil(d7 / 0.25));
                  int n2 = Math.max(2, Mth.ceil(d8 / 0.25));
                  int n3 = Math.max(2, Mth.ceil(d9 / 0.25));

                  for (int i = 0; i < n; i++) {
                     for (int j = 0; j < n2; j++) {
                        for (int k = 0; k < n3; k++) {
                           double d10 = (i + 0.5) / n;
                           double d11 = (j + 0.5) / n2;
                           double d12 = (k + 0.5) / n3;

                           while (this.particles.size() >= 1024) {
                              this.particles.removeFirst();
                           }

                           this.particles
                              .addLast(
                                 new MenuBlockParticles.Inner(
                                    this.landscape,
                                    state,
                                    pos,
                                    pos.getX() + d + d10 * d7,
                                    pos.getY() + d2 + d11 * d8,
                                    pos.getZ() + d3 + d12 * d9,
                                    d10 - 0.5,
                                    d11 - 0.5,
                                    d12 - 0.5
                                 )
                              );
                        }
                     }
                  }
               }
            );
      }
   }

   public void update(long l) {
      EntityModelSet loadedEntityModels = Minecraft.getInstance().getEntityModels();
      if (loadedEntityModels != this.loadedModels || Minecraft.getInstance().getOverlay() != null) {
         this.clear();
         this.loadedModels = loadedEntityModels;
      }

      if (this.lastUpdate != 0L) {
         this.remainder = this.remainder + Math.max(0L, Math.min(250L, l - this.lastUpdate));
      }

      for (this.lastUpdate = l; this.remainder >= 50L; this.remainder -= 50L) {
         for (MenuBlockParticles.Inner inner : this.particles) {
            inner.tick();
         }

         this.particles.removeIf(inner2 -> !inner2.isAlive());
      }
   }

   public void render(PoseStack matrices, MultiBufferSource vertexConsumers, Quaternionfc rotation) {
      if (!this.particles.isEmpty()) {
         this.camera.rotation().set(rotation).conjugate();
         MenuBlockParticles.Entry entry = new MenuBlockParticles.Entry(matrices.last(), vertexConsumers.getBuffer(MenuRenderLayers.MENU_BLOCK_PARTICLES));
         float f = (float)this.remainder / 50.0F;

         for (MenuBlockParticles.Inner inner : this.particles) {
            inner.renderToConsumer(entry, this.camera, f);
         }
      }
   }

   public void clear() {
      this.particles.clear();
      this.lastUpdate = 0L;
      this.remainder = 0L;
   }

   private record Entry(com.mojang.blaze3d.vertex.PoseStack.Pose entry, VertexConsumer delegate) implements VertexConsumer {
      public VertexConsumer addVertex(float x, float y, float z) {
         this.delegate.addVertex(this.entry, x, y, z);
         return this;
      }

      public VertexConsumer setColor(int n, int n2, int n3, int n4) {
         this.delegate.setColor(n, n2, n3, n4);
         return this;
      }

      @Override
      public VertexConsumer setColor(int color) {
         this.delegate.setColor(color);
         return this;
      }

      public VertexConsumer setUv(float x, float y) {
         this.delegate.setUv(x, y);
         return this;
      }

      public VertexConsumer setUv1(int n, int n2) {
         this.delegate.setUv1(n, n2);
         return this;
      }

      public VertexConsumer setUv2(int n, int n2) {
         this.delegate.setUv2(n, n2);
         return this;
      }

      public VertexConsumer setNormal(float x, float y, float z) {
         this.delegate.setNormal(this.entry, x, y, z);
         return this;
      }

      @Override
      public VertexConsumer setLineWidth(float lineWidth) {
         this.delegate.setLineWidth(lineWidth);
         return this;
      }

      public com.mojang.blaze3d.vertex.PoseStack.Pose getEntry() {
         return this.entry;
      }

      public VertexConsumer getDelegate() {
         return this.delegate;
      }
   }

   private static final class Inner extends TerrainParticle {
      @SerializedName("landscape")
      private final MenuIslandLandscape landscape;
      @SerializedName("resting")
      private boolean resting;
      private static final long DEFAULT_LONG = -7691414200866832144L;

      public Inner(MenuIslandLandscape menuIslandLandscape, BlockState state, BlockPos pos, double d, double d2, double d3, double d4, double d5, double d6) {
         super(null, d, d2, d3, d4, d5, d6, state, pos);
         this.landscape = menuIslandLandscape;
         this.hasPhysics = false;
      }

      public int getLightColor(float f) {
         return (int)DEFAULT_LONG;
      }

      public void renderToConsumer(VertexConsumer consumer, Camera camera, float partialTick) {
         Quaternionf rot = new Quaternionf(camera.rotation());
         if (this.roll != 0.0F) {
            rot.rotateZ(Mth.lerp(partialTick, this.oRoll, this.roll));
         }
         float cx = (float)(Mth.lerp(partialTick, this.xo, this.x) - camera.position().x());
         float cy = (float)(Mth.lerp(partialTick, this.yo, this.y) - camera.position().y());
         float cz = (float)(Mth.lerp(partialTick, this.zo, this.z) - camera.position().z());
         float size = this.getQuadSize(partialTick);
         float u0 = this.getU0();
         float u1 = this.getU1();
         float v0 = this.getV0();
         float v1 = this.getV1();
         int light = this.getLightColor(partialTick);
         int r = (int)(Mth.clamp(this.rCol, 0.0F, 1.0F) * 255.0F);
         int g = (int)(Mth.clamp(this.gCol, 0.0F, 1.0F) * 255.0F);
         int b = (int)(Mth.clamp(this.bCol, 0.0F, 1.0F) * 255.0F);
         int a = (int)(Mth.clamp(this.alpha, 0.0F, 1.0F) * 255.0F);
         Vector3f v = new Vector3f();
         emitQuadVertex(consumer, rot, cx, cy, cz, 1.0F, -1.0F, size, u1, v1, r, g, b, a, light, v);
         emitQuadVertex(consumer, rot, cx, cy, cz, 1.0F, 1.0F, size, u1, v0, r, g, b, a, light, v);
         emitQuadVertex(consumer, rot, cx, cy, cz, -1.0F, 1.0F, size, u0, v0, r, g, b, a, light, v);
         emitQuadVertex(consumer, rot, cx, cy, cz, -1.0F, -1.0F, size, u0, v1, r, g, b, a, light, v);
      }

      private static void emitQuadVertex(
         VertexConsumer consumer, Quaternionf rot, float cx, float cy, float cz,
         float ox, float oy, float size, float u, float v, int r, int g, int b, int a, int light, Vector3f tmp
      ) {
         tmp.set(ox, oy, 0.0F).rotate(rot).mul(size).add(cx, cy, cz);
         consumer.addVertex(tmp.x, tmp.y, tmp.z).setUv(u, v).setColor(r, g, b, a).setLight(light);
      }

      public void move(double x, double y, double z) {
         if (!this.resting) {
            AABB boundingBox = this.getBoundingBox();
            List collisions = this.landscape.getCollisions();
            double d = x;
            double d2 = y;
            double d3 = z;
            y = Shapes.collide(Axis.Y, boundingBox, collisions, y);
            if (y != 0.0) {
               boundingBox = boundingBox.move(0.0, y, 0.0);
            }

            boolean flag = Math.abs(x) < Math.abs(z);
            if (flag) {
               z = Shapes.collide(Axis.Z, boundingBox, collisions, z);
               if (z != 0.0) {
                  boundingBox = boundingBox.move(0.0, 0.0, z);
               }
            }

            x = Shapes.collide(Axis.X, boundingBox, collisions, x);
            if (!flag) {
               if (x != 0.0) {
                  boundingBox = boundingBox.move(x, 0.0, 0.0);
               }

               z = Shapes.collide(Axis.Z, boundingBox, collisions, z);
            }

            super.move(x, y, z);
            this.resting = Math.abs(d2) >= 1.0E-5 && Math.abs(y) < 1.0E-5;
            this.onGround = d2 != y && d2 < 0.0;
            if (d != x) {
               this.xd = 0.0;
            }

            if (d3 != z) {
               this.zd = 0.0;
            }
         }
      }
   }
}
