package dev.southside.mixin.misc;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.southside.Southside;
import dev.southside.render.ImeOverlayManager;
import dev.southside.utils.CustomMenuController;
import dev.southside.utils.IText;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
public class MixinScreen {
   @Inject(method = "renderWithTooltip", at = @At("TAIL"))
   private void renderPreedit(GuiGraphics context, int n, int n2, float f, CallbackInfo ci) {
      if (!CustomMenuController.isActive()) {
         ImeOverlayManager.INSTANCE.render(context);
      }
   }

   @Inject(method = "handleComponentClicked(Lnet/minecraft/network/chat/Style;)Z", at = @At("HEAD"), cancellable = true)
   private void onHandleTextClickHead(Style style, CallbackInfoReturnable<Boolean> cir) {
      if (style != null && style.getClickEvent() != null) {
         ClickEvent clickEvent = style.getClickEvent();
         if (clickEvent.getAction() == Action.RUN_COMMAND && clickEvent.getValue().startsWith(".")) {
            try {
               Southside.INSTANCE.getCommandManager().applyText(clickEvent.getValue().substring(1));
            } catch (CommandSyntaxException e) {
               String message = e.getMessage();
               if (message != null && Minecraft.getInstance().gui != null) {
                  Minecraft.getInstance()
                     .gui
                     .getChat()
                     .addMessage(Component.empty().append(IText.TEXT).append(Component.literal(message).setStyle(Style.EMPTY.withColor(ChatFormatting.RED))));
               }
            }

            cir.setReturnValue(true);
         }
      }
   }
}
