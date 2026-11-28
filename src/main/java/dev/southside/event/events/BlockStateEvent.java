package dev.southside.event.events;

import com.google.gson.annotations.SerializedName;
import dev.southside.utils.CancellableEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class BlockStateEvent extends CancellableEvent {
   @SerializedName("blockState")
   public BlockState blockState;
   @SerializedName("world")
   public Level world;
   @SerializedName("blockPos")
   public BlockPos blockPos;
   @SerializedName("entity")
   public Entity entity;

   public void setBlockState(BlockState state) {
      this.blockState = state;
   }

   public BlockStateEvent(BlockState state, Level world2, BlockPos pos, Entity entity2) {
      this.blockState = state;
      this.world = world2;
      this.blockPos = pos;
      this.entity = entity2;
   }

   public Entity getEntity() {
      return this.entity;
   }

   public void setBlockPos(BlockPos pos) {
      this.blockPos = pos;
   }

   public void setWorld(Level world2) {
      this.world = world2;
   }

   public BlockState getBlockState() {
      return this.blockState;
   }

   public BlockPos getBlockPos() {
      return this.blockPos;
   }

   public void setEntity(Entity entity2) {
      this.entity = entity2;
   }

   public Level getWorld() {
      return this.world;
   }
}
