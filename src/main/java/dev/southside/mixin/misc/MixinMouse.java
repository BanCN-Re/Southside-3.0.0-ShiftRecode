package dev.southside.mixin.misc;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.ScrollWheelHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MouseHandler.class)
public interface MixinMouse {
   @Accessor("accumulatedDY")
   double getCursorDeltaY();

   @Accessor("accumulatedDX")
   double getCursorDeltaX();

   @Accessor("scrollWheelHandler")
   ScrollWheelHandler getScroller();
}
