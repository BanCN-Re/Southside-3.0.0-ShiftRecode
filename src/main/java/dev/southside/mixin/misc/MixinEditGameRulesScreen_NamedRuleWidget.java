package dev.southside.mixin.misc;

import java.util.List;
import net.minecraft.client.gui.screens.worldselection.EditGameRulesScreen.GameRuleEntry;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameRuleEntry.class)
public interface MixinEditGameRulesScreen_NamedRuleWidget {
   @Accessor("label")
   List<FormattedCharSequence> name();
}
