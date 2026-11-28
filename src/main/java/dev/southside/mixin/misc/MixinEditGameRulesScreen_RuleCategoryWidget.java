package dev.southside.mixin.misc;

import net.minecraft.client.gui.screens.worldselection.EditGameRulesScreen.CategoryRuleEntry;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CategoryRuleEntry.class)
public interface MixinEditGameRulesScreen_RuleCategoryWidget {
   @Accessor("label")
   Component name();
}
