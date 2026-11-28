package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import dev.southside.mixin.accessors.ClientChunkManagerAccessor;
import dev.southside.mixin.misc.MixinClientChunkManager_ClientChunkMap;
import java.util.Iterator;
import net.minecraft.client.multiplayer.ClientChunkCache.Storage;
import net.minecraft.world.level.chunk.ChunkAccess;

public class LoadedChunkIterator implements Iterator<ChunkAccess> {
   @SerializedName("chunkMap")
   public final MixinClientChunkManager_ClientChunkMap chunkMap = getMixinClientChunkManager_ClientChunkMap(
      ((ClientChunkManagerAccessor)IMinecraft.mc.level.getChunkSource()).getChunks()
   );
   @SerializedName("requireLoadedNeighbors")
   public final boolean requireLoadedNeighbors;
   @SerializedName("index")
   public int index = 0;
   @SerializedName("currentChunk")
   public ChunkAccess currentChunk;

   public static MixinClientChunkManager_ClientChunkMap getMixinClientChunkManager_ClientChunkMap(Storage clientChunkMap) {
      return (MixinClientChunkManager_ClientChunkMap)(Object)clientChunkMap;
   }

   public ChunkAccess next() {
      return this.getChunk();
   }

   public boolean isValid(ChunkAccess chunk) {
      int x = chunk.getPos().x;
      int z = chunk.getPos().z;
      return IMinecraft.mc.level.getChunkSource().hasChunk(x + 1, z)
         && IMinecraft.mc.level.getChunkSource().hasChunk(x - 1, z)
         && IMinecraft.mc.level.getChunkSource().hasChunk(x, z + 1)
         && IMinecraft.mc.level.getChunkSource().hasChunk(x, z - 1);
   }

   public ChunkAccess getChunk() {
      ChunkAccess currentChunk2 = this.currentChunk;
      this.currentChunk = null;

      while (this.index < this.chunkMap.getChunks().length()) {
         this.currentChunk = (ChunkAccess)this.chunkMap.getChunks().get(this.index++);
         if (this.currentChunk != null && (!this.requireLoadedNeighbors || this.isValid(this.currentChunk))) {
            break;
         }
      }

      return currentChunk2;
   }

   public LoadedChunkIterator(boolean flag) {
      this.requireLoadedNeighbors = flag;
      this.getChunk();
   }

   @Override
   public boolean hasNext() {
      return this.currentChunk != null;
   }
}
