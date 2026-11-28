package dev.southside.mixin.misc;

import dev.southside.Southside;
import dev.southside.utils.ChestOpenEvent;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChestBlockEntity.class)
public class MixinChestBlockEntity {
   @Inject(method = "startOpen(Lnet/minecraft/world/entity/ContainerUser;)V", at = @At("HEAD"))
   public void onOnOpenHead(ContainerUser user, CallbackInfo ci) {
      if (user instanceof Player player) {
         Southside.INSTANCE.getEventBus().postEvent(new ChestOpenEvent(player, ((ChestBlockEntity)(Object)this).getBlockPos()));
      }
   }
}
