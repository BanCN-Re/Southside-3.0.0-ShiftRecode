package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;

public final class WorldTimeController {
   @SerializedName("world")
   private ClientLevel world;
   @SerializedName("serverTimeOfDay")
   private long serverTimeOfDay;
   @SerializedName("serverTicksTimeOfDay")
   private boolean serverTicksTimeOfDay;
   @SerializedName("fastTime")
   private long fastTime;
   @SerializedName("lastFastTickMillis")
   private long lastFastTickMillis;
   @SerializedName("fastMode")
   private boolean fastMode;
   @SerializedName("active")
   private boolean active;

   public void performAction(ClientLevel world2) {
      this.world = world2;
      this.active = false;
      this.fastMode = false;
      this.lastFastTickMillis = System.currentTimeMillis();
      if (world2 != null) {
         this.serverTimeOfDay = world2.getDayTime();
         this.serverTicksTimeOfDay = dev.southside.patch.McAccess.getTickDayTime(world2);
         this.fastTime = this.serverTimeOfDay;
      }
   }

   private void performActionEx(ClientLevel world2) {
      if (this.world != world2) {
         this.performAction(world2);
      }
   }

   public void performAction(ClientLevel world2, long l) {
      this.performActionEx(world2);
      if (world2 != null) {
         if (!this.active) {
            this.performAction(world2);
         }

         this.active = true;
         this.fastMode = false;
         world2.setTimeFromServer(world2.getGameTime(), l, false);
      }
   }

   public void performAction(ClientLevel world2, double d) {
      this.performActionEx(world2);
      if (world2 != null) {
         if (!this.active) {
            this.performAction(world2);
         }

         long now = System.currentTimeMillis();
         if (!this.fastMode) {
            this.fastTime = world2.getDayTime();
            this.lastFastTickMillis = now;
            this.fastMode = true;
         }

         long l = Math.max(0L, now - this.lastFastTickMillis);
         this.lastFastTickMillis = now;
         this.fastTime += (long)(l / 50.0 * d * 20.0);
         this.active = true;
         world2.setTimeFromServer(world2.getGameTime(), this.fastTime, false);
      }
   }

   public void update(ClientLevel world2, ClientboundSetTimePacket worldTimeUpdateS2CPacket) {
      this.performActionEx(world2);
      if (world2 != null) {
         this.serverTimeOfDay = worldTimeUpdateS2CPacket.dayTime();
         this.serverTicksTimeOfDay = worldTimeUpdateS2CPacket.tickDayTime();
         world2.setTimeFromServer(worldTimeUpdateS2CPacket.gameTime(), this.active ? world2.getDayTime() : this.serverTimeOfDay, !this.active && this.serverTicksTimeOfDay);
      }
   }

   public void performActionAlt(ClientLevel world2) {
      if (this.active && this.world != null && this.world == world2) {
         this.world.setTimeFromServer(this.world.getGameTime(), this.serverTimeOfDay, this.serverTicksTimeOfDay);
      }

      this.active = false;
      this.fastMode = false;
      this.world = null;
   }
}
