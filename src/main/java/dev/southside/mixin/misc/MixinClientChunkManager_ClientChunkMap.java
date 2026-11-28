package dev.southside.mixin.misc;

import java.util.concurrent.atomic.AtomicReferenceArray;
import net.minecraft.client.multiplayer.ClientChunkCache.Storage;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Storage.class)
public interface MixinClientChunkManager_ClientChunkMap {
   @Accessor("chunks")
   AtomicReferenceArray<LevelChunk> getChunks();
}
