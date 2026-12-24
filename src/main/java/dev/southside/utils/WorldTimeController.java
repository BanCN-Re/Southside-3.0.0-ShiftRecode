package dev.southside.utils;

import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.world.clock.ClockInstance;
import net.minecraft.world.clock.ClockNetworkState;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;

/** Overrides the overworld clock on the client and restores the server's value afterwards. */
public final class WorldTimeController {
   private ClientLevel world;
   private ClockNetworkState serverClock;
   private long fastTime;
   private long lastFastTickMillis;
   private boolean fastMode;
   private boolean active;

   public void performAction(ClientLevel world2) {
      this.world = world2;
      this.active = false;
      this.fastMode = false;
      this.lastFastTickMillis = System.currentTimeMillis();
      if (world2 != null) {
         ClockInstance clock = world2.clockManager().getInstance(overworldClock(world2));
         this.serverClock = new ClockNetworkState(clock.totalTicks(), clock.partialTick(), clock.rate());
         this.fastTime = clock.totalTicks();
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
         apply(world2, new ClockNetworkState(l, 0.0F, 0.0F));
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
            this.fastTime = world2.clockManager().getInstance(overworldClock(world2)).totalTicks();
            this.lastFastTickMillis = now;
            this.fastMode = true;
         }

         long l = Math.max(0L, now - this.lastFastTickMillis);
         this.lastFastTickMillis = now;
         this.fastTime += (long)(l / 50.0 * d * 20.0);
         this.active = true;
         apply(world2, new ClockNetworkState(this.fastTime, 0.0F, 0.0F));
      }
   }

   public void update(ClientLevel world2, ClientboundSetTimePacket worldTimeUpdateS2CPacket) {
      this.performActionEx(world2);
      if (world2 != null) {
         ClockNetworkState update = worldTimeUpdateS2CPacket.clockUpdates().get(overworldClock(world2));
         if (update != null) {
            this.serverClock = update;
         }

         world2.setTimeFromServer(worldTimeUpdateS2CPacket.gameTime());
         if (!this.active && update != null) {
            apply(world2, update);
         }
      }
   }

   public void performActionAlt(ClientLevel world2) {
      if (this.active && this.world != null && this.world == world2 && this.serverClock != null) {
         apply(this.world, this.serverClock);
      }

      this.active = false;
      this.fastMode = false;
      this.world = null;
   }

   private static Holder<WorldClock> overworldClock(ClientLevel level) {
      return level.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(WorldClocks.OVERWORLD);
   }

   private static void apply(ClientLevel level, ClockNetworkState state) {
      level.clockManager().handleUpdates(level.getGameTime(), Map.of(overworldClock(level), state));
   }
}
