package dev.southside.mixin.misc;

import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.OnlineServerEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(OnlineServerEntry.class)
public interface MixinMultiplayerServerListWidget_ServerEntry {
   @Invoker("refreshStatus")
   void updateStatus();

   @Invoker("method_20138")
   void ping();
}
