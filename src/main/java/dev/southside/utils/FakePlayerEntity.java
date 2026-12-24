package dev.southside.utils;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.player.Player;

public class FakePlayerEntity extends RemotePlayer {
   // Negative, so it can never collide with an id sent by the server
   private static final AtomicInteger NEXT_ID = new AtomicInteger(-1000);
   public boolean spawned;
   public boolean targeted;

   public FakePlayerEntity(Player player, String text, float f, boolean flag) {
      super(IMinecraft.mc.level, new GameProfile(UUID.randomUUID(), text));
      this.setId(nextClientId());
      this.copyPosition(player);
      this.yRotO = this.getYRot();
      this.xRotO = this.getXRot();
      this.yHeadRot = player.yHeadRot;
      this.yHeadRotO = this.yHeadRot;
      this.yBodyRot = player.yBodyRot;
      this.yBodyRotO = this.yBodyRot;
      Byte val = (Byte)player.getEntityData().get(Player.DATA_PLAYER_MODE_CUSTOMISATION);
      this.entityData.set(Player.DATA_PLAYER_MODE_CUSTOMISATION, val);
      this.getAttributes().assignAllValues(player.getAttributes());
      this.setPose(player.getPose());
      if (f <= 20.0F) {
         this.setHealth(f);
      } else {
         this.setHealth(f);
         this.setAbsorptionAmount(f - 20.0F);
      }

      if (flag) {
         this.getInventory().replaceWith(player.getInventory());
      }
   }

   public static int nextClientId() {
      return NEXT_ID.getAndDecrement();
   }

   public void addEntity() {
      if (IMinecraft.mc.level != null) {
         this.unsetRemoved();
         IMinecraft.mc.level.addEntity(this);
      }
   }

   public void performAction() {
      if (IMinecraft.mc.level != null) {
         IMinecraft.mc.level.removeEntity(this.getId(), RemovalReason.DISCARDED);
         this.setRemoved(RemovalReason.DISCARDED);
      }
   }
}
