package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import dev.southside.patch.McAccess;
import java.util.Iterator;
import java.util.concurrent.atomic.AtomicReferenceArray;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;

public class LoadedChunkIterator implements Iterator<ChunkAccess> {
   @SerializedName("chunks")
   public final AtomicReferenceArray<LevelChunk> chunks = resolveChunks();
   @SerializedName("requireLoadedNeighbors")
   public final boolean requireLoadedNeighbors;
   @SerializedName("index")
   public int index = 0;
   @SerializedName("currentChunk")
   public ChunkAccess currentChunk;

   private static AtomicReferenceArray<LevelChunk> resolveChunks() {
      Object storage = McAccess.getObject(ClientChunkCache.class, IMinecraft.mc.level.getChunkSource(), "storage");
      return McAccess.getObject(storage, "chunks");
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

      while (this.index < this.chunks.length()) {
         this.currentChunk = this.chunks.get(this.index++);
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
