package dev.southside.mixin.misc;

import net.minecraft.client.gui.components.MultilineTextField.StringView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(StringView.class)
public interface MixinEditBox_Substring {
   @Accessor("beginIndex")
   int getBeginIndex();
}
