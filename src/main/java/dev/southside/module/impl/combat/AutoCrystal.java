package dev.southside.module.impl.combat;

import com.google.gson.annotations.SerializedName;
import dev.southside.event.EventTarget;
import dev.southside.event.events.DisableRotationEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.utils.ValuePair;
import dev.southside.utils.BoxRaytraceUtils;
import dev.southside.utils.AimPointUtils;
import dev.southside.utils.PacketUtils;
import dev.southside.utils.NumberValue;
import dev.southside.utils.RotationManager;
import dev.southside.utils.BlockLookUtils;
import dev.southside.utils.Rotation;
import dev.southside.utils.rotation.MoveFixMode;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.Vec3;

public class AutoCrystal extends Module {
   @SerializedName("range")
   public NumberValue range = new NumberValue("Range", 3.0, 1.0, 8.0, 0.01);
   private static final long DEFAULT_LONG_VALUE = -217141941484125708L;

   public AutoCrystal() {
      super(Category.Combat, "AutoCrystal", "自动打水晶(无搜索/放置)");
   }

   @Override
   public int getHeightEx() {
      return (int)DEFAULT_LONG_VALUE;
   }

   @Override
   public int getHeightAlt() {
      return 2 + this.getHeightEx();
   }

   @EventTarget(priority = 200)
   public void onDisableRotation(DisableRotationEvent disableRotationEvent) {
      if (Minecraft.getInstance() != null && Minecraft.getInstance().player != null && Minecraft.getInstance().level != null) {
         for (Entity entity : Module.mc.level.entitiesForRendering()) {
            if (entity instanceof EndCrystal) {
               Vec3 vec = BoxRaytraceUtils.computePosition(Module.mc.player.getEyePosition(), entity.getBoundingBox());
               if (Module.mc.player.getEyePosition().distanceTo(vec) <= this.range.getCurrentValue()) {
                  Rotation rotation = AimPointUtils.computeRotation(AimPointUtils.getInner(Module.mc.player, entity, 1.0F));
                  if (BlockLookUtils.isHovered(rotation.yaw, rotation.pitch, 3.0, entity.getBoundingBox())) {
                     Rotation rotation2 = RotationManager.computeRotation(Module.mc.player.getEyePosition(), vec, false);
                     RotationManager.rotationRequests.add(new ValuePair<>(rotation2, this.getHeightAlt()));
                     RotationManager.moveFixMode = MoveFixMode.Silent;
                     PacketUtils.sendPacketDirect(ServerboundInteractPacket.createAttackPacket(entity, Module.mc.player.isShiftKeyDown()));
                     PacketUtils.sendPacketDirect(new ServerboundSwingPacket(InteractionHand.MAIN_HAND));
                  }
                  break;
               }
            }
         }
      }
   }
}
