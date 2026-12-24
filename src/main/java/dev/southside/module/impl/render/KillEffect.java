package dev.southside.module.impl.render;

import net.minecraft.world.entity.EntityTypes;
import dev.southside.event.EventTarget;
import dev.southside.event.Stage;
import dev.southside.event.events.ClientWorldEvent;
import dev.southside.event.events.DirectionEvent;
import dev.southside.event.events.EntityEvent;
import dev.southside.event.events.EntityRemoveEvent;
import dev.southside.event.events.StateEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.impl.misc.AntiBot;
import dev.southside.module.values.BooleanValue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import dev.southside.utils.FakePlayerEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class KillEffect extends Module {
   private static final long DEFAULT_LONG_VALUE = 15000L;
   private static final long DEFAULT_LONG_DATA = 5000L;
   public final BooleanValue all = new BooleanValue("All", false);
   public final BooleanValue mobs = new BooleanValue("Mobs", false);
   private final ConcurrentMap<Integer, Long> attackedTimestamps = new ConcurrentHashMap<>();
   private final ConcurrentMap<Integer, Long> lightningTimestamps = new ConcurrentHashMap<>();

   public KillEffect() {
      super(Category.Render, "KillEffect", "Kill special effects");
   }

   @Override
   public void postInit() {
      super.postInit();
      this.addListener(this.all.getLabel(), this::initPostRunnable);
      this.initPostRunnable();
   }

   private void initPostRunnable() {
      this.setInfoText(this.all.getValue() ? "All" : "Attacked");
   }

   @Override
   public void onDisable() {
      this.clear();
   }

   @EventTarget
   public void onClientWorld(ClientWorldEvent clientWorldEvent) {
      this.clear();
   }

   private void clear() {
      this.attackedTimestamps.clear();
      this.lightningTimestamps.clear();
   }

   @EventTarget
   public void onState(StateEvent stateEvent) {
      if (stateEvent.getState() == Stage.POST && mc2.level != null && mc2.player != null) {
         long now = System.currentTimeMillis();
         this.attackedTimestamps.entrySet().removeIf(entry -> now - entry.getValue() > 15000L);
         this.lightningTimestamps.entrySet().removeIf(entry2 -> now - entry2.getValue() > 5000L);
      }
   }

   @EventTarget
   public void onEntity(EntityEvent entityEvent) {
      if (entityEvent.phase == Stage.POST && this.isValidTarget(entityEvent.entity)) {
         this.attackedTimestamps.put(entityEvent.entity.getId(), System.currentTimeMillis());
      }
   }

   @EventTarget
   public void onDirection(DirectionEvent directionEvent) {
      if (mc2.level != null && directionEvent.getPacket() instanceof ClientboundEntityEventPacket entityStatusS2CPacket && entityStatusS2CPacket.getEventId() == 3) {
         this.updateEntity(entityStatusS2CPacket.getEntity(mc2.level));
      }
   }

   @EventTarget
   public void onEntityEvent2(EntityRemoveEvent entityRemoveEvent) {
      this.updateEntity(entityRemoveEvent.entity);
   }

   private boolean isValidTarget(Entity entity) {
      return mc2.level != null
         && mc2.player != null
         && entity instanceof LivingEntity
         && entity != mc2.player
         && ((Boolean)this.mobs.getValue() || entity instanceof Player)
         && (!(entity instanceof Player) || !AntiBot.isBot(entity));
   }

   private void updateEntity(Entity entity) {
      if (this.isValidTarget(entity) && ((Boolean)this.all.getValue() || this.attackedTimestamps.containsKey(entity.getId()))) {
         if (this.lightningTimestamps.putIfAbsent(entity.getId(), System.currentTimeMillis()) == null) {
            ClientLevel world = mc2.level;
            Vec3 pos = entity.position();
            mc2.execute(() -> {
               if (this.isEnabled() && mc2.level == world) {
                  LightningBolt lightningEntity = new LightningBolt(EntityTypes.LIGHTNING_BOLT, world);
                  lightningEntity.setId(FakePlayerEntity.nextClientId());
                  lightningEntity.snapTo(pos.x, pos.y, pos.z);
                  world.addEntity(lightningEntity);
               }
            });
         }
      }
   }
}
