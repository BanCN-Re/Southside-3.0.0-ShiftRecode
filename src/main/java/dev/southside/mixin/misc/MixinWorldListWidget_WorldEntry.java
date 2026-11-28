package dev.southside.mixin.misc;

import net.minecraft.client.gui.screens.worldselection.WorldSelectionList.WorldListEntry;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(WorldListEntry.class)
public interface MixinWorldListWidget_WorldEntry {
   @Accessor("summary")
   LevelSummary summary();
}
