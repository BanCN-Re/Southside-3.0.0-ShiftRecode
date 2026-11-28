package dev.southside.mixin.misc;

import net.minecraft.client.gui.screens.options.controls.KeyBindsList.KeyEntry;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyEntry.class)
public interface MixinControlsListWidget_KeyBindingEntry {
   @Accessor("name")
   Component bindingName();
}
