package dev.southside.mixin.misc;

import dev.southside.Southside;
import dev.southside.module.impl.player.Stealer;
import dev.southside.render.ProjectionUtils;
import dev.southside.utils.ChestTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ContainerScreen.class)
public abstract class MixinGenericContainerScreen
   extends AbstractContainerScreen<ChestMenu>
   implements MenuAccess<ChestMenu> {
   @Unique
   private void renderContainerOverlay(GuiGraphics context) {
      if (this.menu != null && Southside.INSTANCE.getModuleManager() != null) {
         ChestTracker chestTracker = Southside.INSTANCE.getChestTracker();
         BlockPos pos = chestTracker.findBlockPos();
         if (pos != null) {
            Vec3 vec = pos.getCenter();
            Vec2 vec2f = ProjectionUtils.getVec2f(vec.x, vec.y, vec.z, 0.0, 0.0);
            if (vec2f != null) {
               int x = (int)vec2f.x;
               int y = (int)vec2f.y;
               int n = (((ChestMenu)(Object)this.menu).slots.size() / 9 + 1) * 18 + 10;
               context.fill(x, y, x + 172, y + n, Integer.MIN_VALUE);
               context.drawString(this.font, "Container Contents", x + 5, y + 5, 16777215);
               int n2 = y + 20 + ((ChestMenu)(Object)this.menu).getRowCount() * 18;
               context.fill(x + 5, n2, x + 5 + 162, n2 + 1, -1);

               for (int i = 0; i < ((ChestMenu)(Object)this.menu).slots.size(); i++) {
                  Slot slot = (Slot)((ChestMenu)(Object)this.menu).slots.get(i);
                  ItemStack stack = slot.getItem();
                  if (!stack.isEmpty()) {
                     int n3 = i / 9;
                     int n4 = i % 9;
                     int n5 = x + 5 + n4 * 18;
                     int n6 = y + 20 + n3 * 18;
                     context.renderItem(stack, n5, n6);
                     context.renderItemDecorations(this.font, stack, n5, n6);
                  }
               }
            }
         }
      }
   }

   protected MixinGenericContainerScreen(ChestMenu genericContainerScreenHandler, Inventory inventory, Component text) {
      super(genericContainerScreenHandler, inventory, text);
   }

   @Inject(
      method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void onRenderHead(GuiGraphics context, int n, int n2, float f, CallbackInfo ci) {
      Stealer stealer = Southside.INSTANCE.getModuleManager().getModule(Stealer.class);
      if (stealer.isEnabled() && stealer.silentlyStealing.getValue()) {
         ci.cancel();
         this.renderContainerOverlay(context);
      }
   }
}
