package dev.southside.module.impl.misc;

import cc.polyfrost.oneconfig.config.core.OneColor;
import com.google.gson.annotations.SerializedName;
import dev.southside.event.EventTarget;
import dev.southside.event.TransferOrigin;
import dev.southside.event.events.CameraEvent;
import dev.southside.event.events.ClientWorldEvent;
import dev.southside.event.events.DirectionEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.utils.ColorValue;
import dev.southside.utils.BoxMeshRenderer;
import dev.southside.utils.IText;
import java.awt.Color;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class BlockHunter extends Module {
   @SerializedName("sideColor")
   public final ColorValue sideColor = new ColorValue("Side Color", true, new OneColor(255, 120, 40, 60));
   @SerializedName("lineColor")
   public final ColorValue lineColor = new ColorValue("Line Color", true, new OneColor(255, 120, 40, 160));
   @SerializedName("hiddenBlocks")
   private final Set<BlockPos> hiddenBlocks = ConcurrentHashMap.newKeySet();

   public BlockHunter() {
      super(Category.Misc, "BlockHunter");
   }

   private void markIfAir(BlockPos pos, BlockState state) {
      if (pos != null && state != null && mc2.level != null) {
         if (state.isAir()) {
            this.hiddenBlocks.remove(pos);
         } else if (mc2.level.getBlockState(pos).isAir()) {
            BlockPos pos2 = pos.immutable();
            if (this.hiddenBlocks.add(pos2)) {
               mc2.execute(() -> {
                  short s = 25136;
                  int x = pos2.getX();
                  int z = pos2.getZ();
                  int y = pos2.getY();
                  int n = x;
                  short s2 = 345;
                  IText.applyText("Detected a hider! (" + n + ", " + y + ", " + z + ")");
               });
            }
         }
      }
   }

   @EventTarget
   public void onDirection(DirectionEvent directionEvent) {
      if (directionEvent.getDirection() == TransferOrigin.RECEIVE && mc2.level != null) {
         if (directionEvent.getPacket() instanceof ClientboundBlockUpdatePacket blockUpdateS2CPacket) {
            this.markIfAir(blockUpdateS2CPacket.getPos(), blockUpdateS2CPacket.getBlockState());
         } else if (directionEvent.getPacket() instanceof ClientboundSectionBlocksUpdatePacket chunkDeltaUpdateS2CPacket) {
            chunkDeltaUpdateS2CPacket.runUpdates(this::markIfAir);
         }
      }
   }

   @EventTarget
   public void onCamera(CameraEvent cameraEvent) {
      if (mc2.level != null && !this.hiddenBlocks.isEmpty()) {
         Color color = ((OneColor)this.sideColor.getValue()).blendColor();
         Color color2 = ((OneColor)this.lineColor.getValue()).blendColor();

         for (BlockPos pos : this.hiddenBlocks) {
            AABB box = new AABB(pos);
            BoxMeshRenderer.renderBoxEx(box, color);
            BoxMeshRenderer.renderBox(box, color2);
         }
      }
   }

   @Override
   public void onDisable() {
      this.hiddenBlocks.clear();
      super.onDisable();
   }

   @EventTarget
   public void onClientWorld(ClientWorldEvent clientWorldEvent) {
      this.hiddenBlocks.clear();
   }
}
