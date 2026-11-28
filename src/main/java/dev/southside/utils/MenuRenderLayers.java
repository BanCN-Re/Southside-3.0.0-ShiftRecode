package dev.southside.utils;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;

public final class MenuRenderLayers {
   public static final RenderType MENU_BLOCKS;
   public static final RenderType MENU_BLOCK_OUTLINE;
   public static final RenderType MENU_BLOCK_PARTICLES;
   public static final RenderType MENU_SHADOW;

   private MenuRenderLayers() {
   }

   static {
      MENU_BLOCKS = RenderType.create(
         "southside_menu_blocks",
         RenderSetup.builder(RenderPipelines.ENTITY_CUTOUT_NO_CULL)
            .bufferSize(262144)
            .withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS)
            .useLightmap()
            .useOverlay()
            .createRenderSetup()
      );
      MENU_BLOCK_OUTLINE = RenderTypes.linesTranslucent();
      MENU_BLOCK_PARTICLES = RenderType.create(
         "southside_menu_block_particles",
         RenderSetup.builder(RenderPipelines.TRANSLUCENT_PARTICLE)
            .bufferSize(65536)
            .sortOnUpload()
            .withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS)
            .useLightmap()
            .createRenderSetup()
      );
      MENU_SHADOW = RenderTypes.debugQuads();
   }
}
