package dev.southside.utils.render;

import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Textures built from images at runtime. The image is kept so the texture survives a resource
 * reload, so free these with {@link #release}, not through the texture manager. Render thread only.
 */
public final class Textures {
   private static final Map<Identifier, NativeImage> IMAGES = new HashMap<>();

   private Textures() {
   }

   public static void register(Identifier id, NativeImage image) {
      Minecraft.getInstance().getTextureManager().registerProvider(id, new ImageProvider(image));
      NativeImage previous = IMAGES.put(id, image);
      if (previous != null && previous != image) {
         previous.close();
      }
   }

   public static void release(Identifier id) {
      Minecraft.getInstance().getTextureManager().release(id);
      NativeImage image = IMAGES.remove(id);
      if (image != null) {
         image.close();
      }
   }

   private record Loaded() implements TextureProvider.IntermediaryResources {
      @Override
      public void close() {
      }
   }

   private record ImageProvider(NativeImage image) implements TextureProvider<Loaded, TextureResources> {
      @Override
      public Loaded prepareState(ResourceManager resourceManager, Identifier id) {
         return new Loaded();
      }

      @Override
      public Loaded missingState() {
         return new Loaded();
      }

      @Override
      public TextureResources createTexture(Loaded state, Identifier id) {
         return TextureResources.from2dImage(id::toString, this.image);
      }

      @Override
      public void dumpContents(Identifier id, Path directory, TextureResources texture) {
      }

      @Override
      public void releaseTexture(TextureResources texture) {
         texture.close();
      }
   }
}
