package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.southside.Southside;
import dev.southside.module.impl.render.PlayerAppearance;
import dev.southside.utils.render.WingsModel;
import java.awt.Color;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

public class WingsFeatureRenderer extends RenderLayer<AvatarRenderState, PlayerModel> {
   @SerializedName("wingsModel")
   public final WingsModel wingsModel = new WingsModel();
   public static final Identifier TEXTURE_ID;

   public void render(PoseStack matrices, SubmitNodeCollector nodeCollector, int light, AvatarRenderState renderState) {
      Color hsbcolor = Color.getHSBColor((float)(System.currentTimeMillis() % 1000L) / 1000.0F, 0.8F, 1.0F);
      RenderType renderType = RenderTypes.entityCutoutNoCull(TEXTURE_ID);
      float f = (float)(System.currentTimeMillis() % 1000L) / 1000.0F * (float) Math.PI * 2.0F;
      this.wingsModel.setProgress(f);
      int color = hsbcolor.getRGB();
      matrices.pushPose();
      nodeCollector.submitModel(this.wingsModel, renderState, matrices, renderType, light, OverlayTexture.NO_OVERLAY, color, null, renderState.outlineColor, null);
      matrices.popPose();
      matrices.pushPose();
      matrices.scale(-1.0F, 1.0F, 1.0F);
      nodeCollector.submitModel(this.wingsModel, renderState, matrices, renderType, light, OverlayTexture.NO_OVERLAY, color, null, renderState.outlineColor, null);
      matrices.popPose();
   }

   public WingsFeatureRenderer(RenderLayerParent<AvatarRenderState, PlayerModel> featureRendererContext) {
      super(featureRendererContext);
   }

   @Override
   public void submit(PoseStack matrices, SubmitNodeCollector nodeCollector, int n, AvatarRenderState renderState, float f, float f2) {
      PlayerAppearance playerAppearance = Southside.INSTANCE.getModuleManager().getModule(PlayerAppearance.class);
      if ((Boolean)playerAppearance.dragonWings.getValue() && playerAppearance.isEnabled() && !renderState.isInvisible && renderState.id == Minecraft.getInstance().player.getId()) {
         matrices.pushPose();
         ((PlayerModel)this.getParentModel()).body.translateAndRotate(matrices);
         matrices.translate(0.0, 0.1F, 0.125);
         float f3 = 1.2F;
         matrices.scale(f3, f3, f3);
         this.render(matrices, nodeCollector, n, renderState);
         matrices.popPose();
      }
   }

   public void render(PoseStack matrices, Player player, float f) {
      double d = 1.4;
      float interpolated = Mth.rotLerp(f, player.yBodyRotO, player.yBodyRot);
      matrices.scale((float)(-d), (float)(-d), (float)d);
      matrices.mulPose(Axis.YP.rotationDegrees(180.0F + interpolated));
      matrices.translate(0.0, -1.25 / d, 0.0);
      matrices.translate(0.0, 0.0, 0.2 / d);
      if (player.isCrouching()) {
         matrices.translate(0.0, 0.125 / d, 0.0);
      }
   }

   static {
      TEXTURE_ID = Identifier.fromNamespaceAndPath(Southside.CLIENT_NAME.toLowerCase(), "textures/wings/wings.png");
   }
}
