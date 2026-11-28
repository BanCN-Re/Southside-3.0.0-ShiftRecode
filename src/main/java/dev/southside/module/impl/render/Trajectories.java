package dev.southside.module.impl.render;

import cc.polyfrost.oneconfig.config.core.OneColor;
import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.southside.event.EventTarget;
import dev.southside.event.events.CameraEvent;
import dev.southside.event.events.ClientWorldEvent;
import dev.southside.event.events.DrawContextEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.values.BooleanValue;
import dev.southside.render.ProjectionUtils;
import dev.southside.utils.BoxMeshRenderer;
import dev.southside.utils.ColorValue;
import dev.southside.utils.EnchantmentUtils;
import dev.southside.utils.NumberValue;
import dev.southside.utils.ObjectPool;
import dev.southside.utils.ProjectileSimulator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec2;
import org.joml.Matrix3x2fStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

public class Trajectories extends Module {
   private static final double DEFAULT_DOUBLE = Math.toRadians(10.0);
   @SerializedName("otherPlayers")
   public final BooleanValue otherPlayers = new BooleanValue("Other Players", true);
   @SerializedName("firedProjectiles")
   public final BooleanValue firedProjectiles = new BooleanValue("Fired Projectiles", false);
   @SerializedName("firedProjectilesOnlyPearl")
   public final BooleanValue firedProjectilesOnlyPearl = new BooleanValue("Fired Projectiles Only Pearl", false);
   @SerializedName("pearlLandingTag")
   public final BooleanValue pearlLandingTag = new BooleanValue("Pearl Landing Tag", true);
   @SerializedName("pearlTagScale")
   public final NumberValue pearlTagScale = new NumberValue("Pearl Tag Scale", 0.8, 0.2, 2.0, 0.1);
   @SerializedName("pearlTagBgAlpha")
   public final NumberValue pearlTagBgAlpha = new NumberValue("Pearl Tag Bg Alpha", 0.25, 0.05, 1.0, 0.05);
   @SerializedName("accurate")
   public final BooleanValue accurate = new BooleanValue("Accurate", false);
   @SerializedName("tntTrajectories")
   public final BooleanValue tntTrajectories = new BooleanValue("Tnt", true);
   @SerializedName("simulationSteps")
   public final NumberValue simulationSteps = new NumberValue("Simulation Steps", 500, 50, 5000, 1);
   @SerializedName("sideColor")
   public final ColorValue sideColor = new ColorValue("Side Color", true, new OneColor(255, 0, 0, 35));
   @SerializedName("lineColor")
   public final ColorValue lineColor = new ColorValue("Line Color", true, new OneColor(255, 0, 0, 35));
   @SerializedName("simulator")
   public final ProjectileSimulator simulator = new ProjectileSimulator();
   @SerializedName("vectorPool")
   public final ObjectPool<Vector3d> vectorPool = new ObjectPool<>(Vector3d::new);
   @SerializedName("paths")
   private final List<Trajectories.Inner> paths = new ArrayList<>();
   @SerializedName("landingMarkers")
   private final List<Trajectories.Entry> landingMarkers = new ArrayList<>();
   @SerializedName("pearlMarkers")
   private final Map<Integer, Trajectories.Entry> pearlMarkers = new HashMap<>();

   public Trajectories() {
      super(Category.Render, "Trajectories", "Projectile trajectory prediction.");
      this.hideIf(this.firedProjectilesOnlyPearl.getLabel(), () -> !(Boolean)this.firedProjectiles.getValue());
      this.hideIf(this.pearlTagScale.getLabel(), () -> !(Boolean)this.pearlLandingTag.getValue());
      this.hideIf(this.pearlTagBgAlpha.getLabel(), () -> !(Boolean)this.pearlLandingTag.getValue());
   }

   @EventTarget
   public void onCamera(CameraEvent cameraEvent) {
      this.landingMarkers.clear();
      if (mc2.level != null && mc2.player != null) {
         for (Player player : mc2.level.players()) {
            if ((Boolean)this.otherPlayers.getValue() || player == mc2.player) {
               this.performAction(player, cameraEvent.tickDelta);
               this.update(cameraEvent);
            }
         }

         if (!(Boolean)this.firedProjectiles.getValue() && !(Boolean)this.pearlLandingTag.getValue()) {
            this.pearlMarkers.clear();
         } else {
            HashSet set = new HashSet();

            for (Entity entity : mc2.level.entitiesForRendering()) {
               if (entity instanceof Projectile) {
                  boolean flag = entity instanceof ThrownEnderpearl;
                  boolean flag2 = (Boolean)this.firedProjectiles.getValue() && (!(Boolean)this.firedProjectilesOnlyPearl.getValue() || flag);
                  boolean flag3 = (Boolean)this.pearlLandingTag.getValue() && flag;
                  if (flag2 || flag3) {
                     if (flag) {
                        set.add(entity.getId());
                     }

                     Trajectories.Entry entry = flag3 ? this.pearlMarkers.get(entity.getId()) : null;
                     if (entry != null) {
                        this.landingMarkers.add(entry);
                        if (!flag2) {
                           continue;
                        }
                     }

                     this.updateEntity(entity, cameraEvent.tickDelta);
                     if (flag2) {
                        this.update(cameraEvent);
                     }

                     if (flag3 && entry == null) {
                        this.performAction((ThrownEnderpearl)entity);
                     }
                  }
               }
            }

            this.pearlMarkers.keySet().removeIf(integer -> !set.contains(integer));
         }
      } else {
         this.clear();
      }
   }

   private void updateEntity(Entity entity, float f) {
      this.forEach();
      if (this.simulator.isValid(entity, (Boolean)this.tntTrajectories.getValue(), f)) {
         this.getInner().performAction();
      }
   }

   private void performAction(Player player, float f) {
      this.forEach();
      ItemStack mainHandStack = player.getMainHandItem();
      if (mainHandStack.isEmpty() || !isValid(mainHandStack.getItem())) {
         mainHandStack = player.getOffhandItem();
      }

      if (!mainHandStack.isEmpty() && isValid(mainHandStack.getItem()) && this.isValid(player, mainHandStack, 0.0, f)) {
         if (mainHandStack.getItem() instanceof CrossbowItem
            && EnchantmentUtils.computeInt(Enchantments.MULTISHOT, mainHandStack) > 0
            && this.isValid(player, mainHandStack, DEFAULT_DOUBLE, f)) {
            this.isValid(player, mainHandStack, -DEFAULT_DOUBLE, f);
         }
      }
   }

   private boolean isValid(Player player, ItemStack stack, double d, float f) {
      if (!this.simulator.isValid(player, stack, d, (Boolean)this.accurate.getValue(), (Boolean)this.tntTrajectories.getValue(), false, f)) {
         return false;
      }

      this.getInner().performAction();
      return true;
   }

   private static boolean isValid(Item item) {
      return item instanceof BowItem
         || item instanceof CrossbowItem
         || item instanceof FishingRodItem
         || item instanceof TridentItem
         || item instanceof SnowballItem
         || item instanceof EggItem
         || item instanceof EnderpearlItem
         || item instanceof ExperienceBottleItem
         || item instanceof ThrowablePotionItem
         || item == Items.TNT;
   }

   private Trajectories.Inner getInner() {
      for (Trajectories.Inner inner : this.paths) {
         if (inner.points.isEmpty()) {
            return inner;
         }
      }

      Trajectories.Inner inner2 = new Trajectories.Inner();
      this.paths.add(inner2);
      return inner2;
   }

   private void update(CameraEvent cameraEvent) {
      for (Trajectories.Inner inner : this.paths) {
         inner.setProgress(cameraEvent.tickDelta);
      }
   }

   private void forEach() {
      this.paths.forEach(Trajectories.Inner::performActionAlt);
   }

   private void performAction(ThrownEnderpearl enderPearlEntity) {
      if (!this.paths.isEmpty() && this.paths.getFirst().impactPosition != null) {
         Vector3d impactPosition = this.paths.getFirst().impactPosition;
         Entity owner = enderPearlEntity.getOwner();
         Trajectories.Entry entry = new Trajectories.Entry(
            owner == null ? "Unknown" : owner.getName().getString(),
            new Vec3(impactPosition.x, impactPosition.y, impactPosition.z),
            Mth.floor(impactPosition.x),
            Mth.floor(impactPosition.y),
            Mth.floor(impactPosition.z)
         );
         this.pearlMarkers.put(enderPearlEntity.getId(), entry);
         this.landingMarkers.add(entry);
      }
   }

   @EventTarget
   public void onDrawContext(DrawContextEvent drawContextEvent) {
      if ((Boolean)this.pearlLandingTag.getValue() && mc2.level != null && mc2.player != null) {
         for (Trajectories.Entry entry : this.landingMarkers) {
            Vec3 position = entry.position;
            Vec2 vec2f = ProjectionUtils.getVec2f(position.x, position.y + 0.25, position.z, 0.0, 0.0);
            if (vec2f != null) {
               this.renderPearlLandingTag(drawContextEvent.getDrawContext(), vec2f, entry);
            }
         }
      }
   }

   private void renderPearlLandingTag(GuiGraphics context, Vec2 vec2, Trajectories.Entry entry) {
      String text = entry.ownerName + " Pearl";
      short s = -8714;
      int blockZ = entry.blockZ;
      int blockY = entry.blockY;
      int blockX = entry.blockX;
      short s2 = -5743;
      String text2 = "XYZ: " + blockX + ", " + blockY + ", " + blockZ;
      int n = Math.max(mc2.font.width(text), mc2.font.width(text2)) + 8;
      int n2 = -n / 2;
      float clamped = Mth.clamp(((Number)this.pearlTagBgAlpha.getValue()).floatValue(), 0.0F, 1.0F);
      int n3 = (int)(clamped * 255.0F) << 24;
      float f = ((Number)this.pearlTagScale.getValue()).floatValue();
      Matrix3x2fStack matrices = context.pose();
      matrices.pushMatrix();

      try {
         matrices.translate(vec2.x, vec2.y);
         matrices.scale(f, f);
         context.fill(n2, -28, n2 + n, -2, n3);
         context.drawString(mc2.font, text, n2 + (n - mc2.font.width(text)) / 2, -26, -1, true);
         context.drawString(mc2.font, text2, n2 + (n - mc2.font.width(text2)) / 2, -15, -1, true);
      } finally {
         matrices.popMatrix();
      }
   }

   @EventTarget
   public void onClientWorld(ClientWorldEvent clientWorldEvent) {
      this.clear();
   }

   @Override
   public void onDisable() {
      this.clear();
      super.onDisable();
   }

   private void clear() {
      this.forEach();
      this.landingMarkers.clear();
      this.pearlMarkers.clear();
   }

   private record Entry(String ownerName, Vec3 position, int blockX, int blockY, int blockZ) {

      public String getOwnerName() {
         return this.ownerName;
      }

      public Vec3 getPosition() {
         return this.position;
      }

      public int getBlockX() {
         return this.blockX;
      }

      public int getBlockY() {
         return this.blockY;
      }

      public int getBlockZ() {
         return this.blockZ;
      }
   }

   private final class Inner {
      @SerializedName("points")
      public final List<Vector3d> points = new ArrayList<>();
      @SerializedName("impactFace")
      private Vec3[] impactFace;
      @SerializedName("hitEntity")
      private Entity hitEntity;
      @SerializedName("impactPosition")
      public Vector3d impactPosition;

      public Inner() {
      }

      public void performAction() {
         this.performActionEx();
         int clamped = Mth.clamp(((Number)Trajectories.this.simulationSteps.getValue()).intValue(), 50, 5000);

         for (int i = 0; i < clamped; i++) {
            HitResult hitResult = Trajectories.this.simulator.raycastHit();
            if (hitResult != null) {
               this.performAction(hitResult);
               return;
            }

            this.performActionEx();
         }
      }

      private void performAction(HitResult hitResult) {
         Vec3 pos = hitResult.getLocation();
         this.impactPosition = new Vector3d(pos.x, pos.y, pos.z);
         if (hitResult instanceof BlockHitResult hitResult2 && hitResult.getType() == Type.BLOCK) {
            Axis axis = hitResult2.getDirection().getAxis();
            double d = pos.x - (axis == Axis.X ? 0.0 : 0.25);
            double d2 = pos.y - (axis == Axis.Y ? 0.0 : 0.25);
            double d3 = pos.z - (axis == Axis.Z ? 0.0 : 0.25);
            double d4 = pos.x + (axis == Axis.X ? 0.0 : 0.25);
            double d5 = pos.y + (axis == Axis.Y ? 0.0 : 0.25);
            double d6 = pos.z + (axis == Axis.Z ? 0.0 : 0.25);
            this.impactFace = axis == Axis.Y
               ? new Vec3[]{new Vec3(d, d2, d3), new Vec3(d, d2, d6), new Vec3(d4, d2, d6), new Vec3(d4, d2, d3)}
               : new Vec3[]{new Vec3(d, d2, d3), new Vec3(d, d5, d3), new Vec3(d4, d5, d6), new Vec3(d4, d2, d6)};
            this.points.add(Trajectories.this.vectorPool.getT().set(pos.x, pos.y, pos.z));
         } else if (hitResult instanceof EntityHitResult entityHit) {
            this.hitEntity = entityHit.getEntity();
            this.points.add(Trajectories.this.vectorPool.getT().set(pos.x, pos.y + this.hitEntity.getBbHeight() / 2.0, pos.z));
         }
      }

      private void performActionEx() {
         this.points.add(Trajectories.this.vectorPool.getT().set(Trajectories.this.simulator.position));
      }

      public void setProgress(float f) {
         int n = ((OneColor)Trajectories.this.lineColor.getValue()).fromHsb();

         for (int i = 1; i < this.points.size(); i++) {
            Vector3d vec = this.points.get(i - 1);
            Vector3d vec2 = this.points.get(i);
            BoxMeshRenderer.renderMeshValue
               .performAction(
                  BoxMeshRenderer.renderMeshValue.getMesh(vec.x, vec.y, vec.z).getMesh(n).getHeight(),
                  BoxMeshRenderer.renderMeshValue.getMesh(vec2.x, vec2.y, vec2.z).getMesh(n).getHeight()
               );
         }

         if (this.impactFace != null) {
            this.onKeyTyped(n);
         }

         if (this.hitEntity != null && this.hitEntity != Trajectories.mc2.player) {
            AABB box = this.hitEntity
               .getBoundingBox()
               .move(
                  (this.hitEntity.getX() - this.hitEntity.xo) * f,
                  (this.hitEntity.getY() - this.hitEntity.yo) * f,
                  (this.hitEntity.getZ() - this.hitEntity.zo) * f
               );
            BoxMeshRenderer.renderBox(box, ((OneColor)Trajectories.this.lineColor.getValue()).blendColor());
            BoxMeshRenderer.renderBoxEx(box, ((OneColor)Trajectories.this.sideColor.getValue()).blendColor());
         }
      }

      private void onKeyTyped(int n) {
         int[] values = new int[4];
         int[] values2 = new int[4];
         int n2 = ((OneColor)Trajectories.this.sideColor.getValue()).fromHsb();

         for (int i = 0; i < 4; i++) {
            Vec3 vec = this.impactFace[i];
            values[i] = BoxMeshRenderer.renderMeshValue.getMesh(vec.x, vec.y, vec.z).getMesh(n).getHeight();
            values2[i] = BoxMeshRenderer.renderMesh.getMesh(vec.x, vec.y, vec.z).getMesh(n2).getHeight();
         }

         for (int j = 0; j < 4; j++) {
            BoxMeshRenderer.renderMeshValue.performAction(values[j], values[(j + 1) % 4]);
         }

         BoxMeshRenderer.renderMesh.performAction(values2[0], values2[1], values2[2], values2[3]);
      }

      public void performActionAlt() {
         Trajectories.this.vectorPool.forEach(this.points);
         this.points.clear();
         this.impactFace = null;
         this.hitEntity = null;
         this.impactPosition = null;
      }
   }
}
