package dev.southside.mixin;

import dev.southside.Southside;
import dev.southside.event.events.EntityRemoveEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import dev.southside.event.events.EntityAddEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public class MixinClientWorld {
   @Inject(method = "removeEntity(ILnet/minecraft/world/entity/Entity$RemovalReason;)V", at = @At("HEAD"))
   private void onRemoveEntityHead(int n, RemovalReason removalReason, CallbackInfo ci) {
      ClientLevel world = (ClientLevel)(Object)this;
      Entity entityById = world.getEntity(n);
      Southside.INSTANCE.getEventBus().dispatch(new EntityRemoveEvent(entityById, removalReason, world));
   }

   @Inject(method = "addEntity(Lnet/minecraft/world/entity/Entity;)V", at = @At("RETURN"))
   private void onAddEntityReturn(Entity entity, CallbackInfo ci) {
      Southside.INSTANCE.getEventBus().dispatch(new EntityAddEvent(entity, (ClientLevel)(Object)this));
   }
}
