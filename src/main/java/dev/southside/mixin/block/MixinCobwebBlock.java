package dev.southside.mixin.block;

import dev.southside.Southside;
import dev.southside.event.events.BlockStateEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WebBlock.class)
public class MixinCobwebBlock {
   @Inject(
      method = "entityInside(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/InsideBlockEffectApplier;Z)V",
      at = @At("HEAD"),
      cancellable = true
   )
   public void onOnEntityCollisionHead(BlockState state, Level world, BlockPos pos, Entity entity, InsideBlockEffectApplier applier, boolean flag, CallbackInfo ci) {
      BlockStateEvent blockStateEvent = new BlockStateEvent(state, world, pos, entity);
      Southside.INSTANCE.getEventBus().postCancellableEvent(blockStateEvent);
      if (blockStateEvent.isCancelled()) {
         ci.cancel();
      }
   }
}
