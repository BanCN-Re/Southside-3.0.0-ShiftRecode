package dev.southside.mixin.accessors;

import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.inventory.HorseInventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(HorseInventoryMenu.class)
public interface IHorseScreenHandler {
   @Accessor("horse")
   AbstractHorse getEntity();
}
