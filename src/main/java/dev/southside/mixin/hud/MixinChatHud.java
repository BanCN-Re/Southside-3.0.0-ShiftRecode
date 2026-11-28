package dev.southside.mixin.hud;

import dev.southside.Southside;
import dev.southside.module.impl.render.Chatting;
import dev.southside.utils.IMinecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import dev.southside.utils.ChatAnimationRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public abstract class MixinChatHud {
   @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIZZ)V", at = @At("HEAD"), cancellable = true)
   public void onRenderHead(GuiGraphics context, Font font, int n, int n2, int n3, boolean flag, boolean changeCursor, CallbackInfo ci) {
      if (IMinecraft.mc.level != null) {
         Chatting chatting = Southside.INSTANCE.getModuleManager().getModule(Chatting.class);
         if (chatting.isEnabled()) {
            ci.cancel();
            ChatAnimationRenderer.render(context, n, n2, n3);
         }
      }
   }

   @Shadow
   public abstract int getWidth();
}
