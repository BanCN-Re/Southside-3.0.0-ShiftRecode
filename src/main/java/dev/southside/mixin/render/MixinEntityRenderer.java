package dev.southside.mixin.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.southside.Southside;
import dev.southside.module.ModuleManager;
import dev.southside.module.impl.render.LineBreakFormattor;
import dev.southside.module.impl.render.NameTags;
import dev.southside.module.impl.render.NoRender;
import dev.southside.utils.IEntityStateHolder;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class MixinEntityRenderer<T extends Entity, S extends EntityRenderState> {
   @Shadow
   @Final
   protected EntityRenderDispatcher entityRenderDispatcher;

   @Inject(
      method = "renderNameTag(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lnet/minecraft/network/chat/Component;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void onRenderLabelIfPresentHead(S val, Component text, PoseStack matrices, MultiBufferSource vertexConsumers, int n, CallbackInfo ci) {
      ModuleManager moduleManager = Southside.INSTANCE.getModuleManager();
      Entity entity = null;
      if (val instanceof IEntityStateHolder ientitystateholder) {
         entity = ientitystateholder.getEntity();
      }

      NoRender noRender = moduleManager.getModule(NoRender.class);
      if (entity instanceof ArmorStand && noRender.isEnabled() && noRender.noArmorStands.getValue()) {
         ci.cancel();
      } else {
         NameTags nameTags = moduleManager.getModule(NameTags.class);
         if (nameTags.isEnabled() && nameTags.hideVanillaName.getValue() && entity instanceof Player) {
            ci.cancel();
         } else {
            LineBreakFormattor lineBreakFormattor = moduleManager.getModule(LineBreakFormattor.class);
            if (lineBreakFormattor.renderMultilineLabel(val, text, matrices, vertexConsumers, n)) {
               ci.cancel();
            }
         }
      }
   }

   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V",
      at = @At("TAIL")
   )
   private void onUpdateRenderStateTail(T val, S val2, float f, CallbackInfo ci) {
      if (val2 instanceof IEntityStateHolder ientitystateholder) {
         ientitystateholder.setEntity(val);
      }
   }
}
