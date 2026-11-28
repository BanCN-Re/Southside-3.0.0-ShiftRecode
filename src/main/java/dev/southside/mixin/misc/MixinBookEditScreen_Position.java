package dev.southside.mixin.misc;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.gui.screens.inventory.BookEditScreen$Pos2i")
public interface MixinBookEditScreen_Position {
   @Accessor("x")
   int getCursorX();

   @Accessor("y")
   int getCursorY();
}
