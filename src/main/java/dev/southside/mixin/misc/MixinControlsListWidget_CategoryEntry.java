package dev.southside.mixin.misc;

import net.minecraft.client.gui.components.FocusableTextWidget;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList.CategoryEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CategoryEntry.class)
public interface MixinControlsListWidget_CategoryEntry {
   @Accessor("categoryName")
   FocusableTextWidget categoryWidget();
}
