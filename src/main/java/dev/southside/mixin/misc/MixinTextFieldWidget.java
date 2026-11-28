package dev.southside.mixin.misc;

import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EditBox.class)
public interface MixinTextFieldWidget {
   @Accessor("highlightPos")
   int selectionEnd();

   @Accessor("isEditable")
   boolean editable();
}
