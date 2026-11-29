package dev.southside.module.impl.world;

import com.google.gson.annotations.SerializedName;
import dev.southside.Southside;
import dev.southside.event.EventTarget;
import dev.southside.event.events.DirectionEvent;
import dev.southside.event.events.DisableRotationEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.ModuleManager;
import dev.southside.module.impl.combat.KillAura;
import dev.southside.module.impl.movement.StrafeFix;
import dev.southside.module.impl.player.Blink;
import dev.southside.module.values.BooleanValue;
import dev.southside.utils.ValuePair;
import dev.southside.utils.RaytraceUtils;
import dev.southside.utils.SlotIndexMapper;
import dev.southside.utils.MillisTimer;
import dev.southside.utils.NumberValue;
import dev.southside.utils.ChestTracker;
import dev.southside.utils.RotationManager;
import dev.southside.utils.Rotation;
import dev.southside.utils.math.RandomUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ChestWreck extends Module {
   private static final List<Block> invalidBlocks = Arrays.asList(
      Blocks.ENCHANTING_TABLE,
      Blocks.CHEST,
      Blocks.ENDER_CHEST,
      Blocks.TRAPPED_CHEST,
      Blocks.TORCH,
      Blocks.STONE_PRESSURE_PLATE,
      Blocks.BAMBOO_PRESSURE_PLATE,
      Blocks.TNT,
      Blocks.REDSTONE_TORCH
   );
   @SerializedName("range")
   public final NumberValue range = new NumberValue("Range", 4.0, 1.0, 8.0, 0.1);
   @SerializedName("minDelay")
   public final NumberValue minDelay = new NumberValue("Min Delay", 50, 0, 1000, 10);
   @SerializedName("maxDelay")
   public final NumberValue maxDelay = new NumberValue("Max Delay", 150, 0, 1000, 10);
   @SerializedName("blockAllOpened")
   public final BooleanValue blockAllOpened = new BooleanValue("Block All Opened", false);
   @SerializedName("delayTimer")
   private final MillisTimer delayTimer = new MillisTimer();
   @SerializedName("observedOpenedChests")
   private final List<BlockPos> observedOpenedChests = new ArrayList<>();
   @SerializedName("placementSlot")
   private ChestWreck.Entry placementSlot;
   @SerializedName("previousSneakState")
   private boolean previousSneakState;
   @SerializedName("placingPending")
   private boolean placingPending;
   @SerializedName("pendingChest")
   private BlockPos pendingChest;
   @SerializedName("previousSlot")
   private int previousSlot = -1;
   @SerializedName("nextDelay")
   private long nextDelay;

   public ChestWreck() {
      super(Category.World, "ChestWreck", "esu");
   }

   @Override
   public void onEnable() {
      this.placingPending = false;
      this.previousSneakState = false;
      this.observedOpenedChests.clear();
      this.pendingChest = null;
      this.previousSlot = -1;
      this.placementSlot = null;
      this.performActionImpl();
   }

   @EventTarget
   public void onDisableRotation(DisableRotationEvent disableRotationEvent) {
      if (Module.mc.screen != null) {
         this.delayTimer.reset();
      } else if (this.delayTimer.hasElapsed(this.nextDelay) && Module.mc.player != null && Module.mc.level != null && Module.mc.gameMode != null
         )
       {
         ModuleManager moduleManager = Southside.INSTANCE.getModuleManager();
         if ((KillAura.target == null || !moduleManager.getModule(KillAura.class).isEnabled())
            && !Module.mc.player.isUsingItem()
            && !moduleManager.getModule(Scaffold.class).isEnabled()
            && !moduleManager.getModule(Blink.class).isEnabled()
            && Module.mc.player.hurtTime == 0) {
            if (this.placingPending && Module.mc.player.isShiftKeyDown()) {
               this.performActionAlt();
            } else {
               BlockPos pos = this.findBlockPos();
               if (pos == null) {
                  this.delayTimer.reset();
               } else {
                  this.updateBlock(pos);
               }
            }
         } else {
            this.delayTimer.reset();
         }
      }
   }

   private void performActionAlt() {
      if (!(this.pendingChest.getY() + 1 > Module.mc.player.getY() + Module.mc.player.getEyeHeight(Module.mc.player.getPose()))) {
         BlockHitResult hitResult = new BlockHitResult(Scaffold.computePosition(this.pendingChest, Direction.UP), Direction.UP, this.pendingChest, false);
         InteractionResult actionResult = Module.mc.gameMode.useItemOn(Module.mc.player, this.placementSlot.getHand(), hitResult);
         if (actionResult == InteractionResult.SUCCESS) {
            Module.mc.player.swing(this.placementSlot.getHand());
         }

         if (this.placementSlot.getHand() != InteractionHand.OFF_HAND) {
            dev.southside.patch.McAccess.setSelectedSlot(Module.mc.player.getInventory(), this.previousSlot);
         }
      }

      this.delayTimer.reset();
      this.performActionImpl();
      Module.mc.options.keyShift.setDown(this.previousSneakState);
      Module.mc.player.setShiftKeyDown(this.previousSneakState);
      this.placingPending = false;
   }

   private void updateBlock(BlockPos pos) {
      this.previousSlot = dev.southside.patch.McAccess.getSelectedSlot(Module.mc.player.getInventory());
      this.placementSlot = null;
      this.placementSlot = this.getEntry();
      if (this.placementSlot != null && this.placementSlot.isValid()) {
         if (pos.getY() + 1 < Module.mc.player.getY() + Module.mc.player.getEyeHeight(Module.mc.player.getPose())) {
            Vec3 vec = this.computePosition(pos);
            if (vec != null) {
               Rotation rotationToPos = RotationManager.getRotationToPos(vec);
               BlockHitResult hitResult = this.raycast(rotationToPos);
               if (hitResult != null && hitResult.getBlockPos().equals(pos)) {
                  RotationManager.rotationRequests.add(new ValuePair<>(rotationToPos, 0));
                  RotationManager.moveFixMode = Southside.INSTANCE.getModuleManager().getModule(StrafeFix.class).getMoveFixMode();
                  if (this.placementSlot.getHand() != InteractionHand.OFF_HAND) {
                     dev.southside.patch.McAccess.setSelectedSlot(Module.mc.player.getInventory(), this.placementSlot.getInventorySlot());
                  }

                  this.pendingChest = pos;
                  this.placingPending = true;
                  this.previousSneakState = Module.mc.options.keyShift.isDown();
                  Module.mc.options.keyShift.setDown(true);
                  Module.mc.player.setShiftKeyDown(true);
               }
            }
         }
      }
   }

   private ChestWreck.Entry getEntry() {
      ItemStack offHandStack = Module.mc.player.getOffhandItem();
      if (offHandStack.getItem() instanceof BlockItem && isValid(Module.mc.player.getOffhandItem().getItem())) {
         return new ChestWreck.Entry(45, InteractionHand.OFF_HAND);
      }

      ItemStack mainHandStack = Module.mc.player.getMainHandItem();
      if (mainHandStack.getItem() instanceof BlockItem && isValid(Module.mc.player.getMainHandItem().getItem())) {
         return new ChestWreck.Entry(dev.southside.patch.McAccess.getSelectedSlot(Module.mc.player.getInventory()), InteractionHand.MAIN_HAND);
      }

      ChestWreck.Entry entry = null;

      for (int i = 0; i < 9; i++) {
         ItemStack stack = Module.mc.player.getInventory().getItem(i);
         if (stack.getItem() instanceof BlockItem && isValid(stack.getItem())) {
            entry = new ChestWreck.Entry(i, InteractionHand.MAIN_HAND);
         }
      }

      return entry;
   }

   private Vec3 computePosition(BlockPos pos) {
      Vec3 vec = null;
      double max_value = Double.MAX_VALUE;

      for (double i = 0.1; i <= 0.9; i += 0.1) {
         for (double j = 0.1; j <= 0.9; j += 0.1) {
            Vec3 vec2 = new Vec3(pos.getX() + i, pos.getY() + 1, pos.getZ() + j);
            double dist = Module.mc.player.getEyePosition(1.0F).distanceToSqr(vec2);
            if (dist < max_value) {
               vec = vec2;
               max_value = dist;
            }
         }
      }

      return vec;
   }

   private BlockHitResult raycast(Rotation rotation) {
      Entity cameraEntity = dev.southside.patch.McAccess.getCameraEntity(RaytraceUtils.mc);
      if (cameraEntity == null) {
         return null;
      }

      Vec3 cameraPosVec = RaytraceUtils.mc.player.getEyePosition(1.0F);
      Vec3 vec = RaytraceUtils.computePosition(rotation.pitch, rotation.yaw);
      Vec3 vec2 = cameraPosVec.add(vec.x * 4.5, vec.y * 4.5, vec.z * 4.5);
      return RaytraceUtils.mc.level.clip(new ClipContext(cameraPosVec, vec2, net.minecraft.world.level.ClipContext.Block.OUTLINE, Fluid.NONE, cameraEntity));
   }

   private BlockPos findBlockPos() {
      if (Module.mc.player != null && Module.mc.level != null) {
         BlockPos blockPos = Module.mc.player.blockPosition();
         Vec3 pos = Module.mc.player.position();
         int n = (int)Math.ceil(((Number)this.range.getValue()).floatValue());
         BlockPos pos2 = null;
         double max_value = Double.MAX_VALUE;
         ChestTracker chestTracker = Southside.INSTANCE.getChestTracker();

         for (int i = -n; i <= n; i++) {
            for (int j = -n; j <= n; j++) {
               for (int k = -n; k <= n; k++) {
                  BlockPos pos3 = blockPos.offset(i, j, k);
                  double dist = pos.distanceTo(Vec3.atCenterOf(pos3));
                  if (!(dist > ((Number)this.range.getValue()).floatValue())
                     && (this.blockAllOpened.getValue() ? chestTracker.chestPositions.contains(pos3) : chestTracker.openedChestHistory.contains(pos3))
                     && this.observedOpenedChests.contains(pos3)
                     && this.isValidBlockAlt(pos3)
                     && !isValidBlockEx(pos3)
                     && this.isValidBlock(pos3.above())
                     && dist < max_value) {
                     pos2 = pos3;
                     max_value = dist;
                  }
               }
            }
         }

         return pos2;
      } else {
         return null;
      }
   }

   private boolean isValidBlock(BlockPos pos) {
      return Module.mc.level != null && Module.mc.level.noCollision(Module.mc.player, new AABB(pos));
   }

   public static boolean isValidBlockEx(BlockPos pos) {
      return Module.mc.level != null && isValidBlock(Module.mc.level.getBlockState(pos.above()).getBlock());
   }

   @EventTarget
   public void onDirection(DirectionEvent directionEvent) {
      if (Module.mc.level != null && directionEvent.getPacket() instanceof ClientboundBlockEventPacket blockEventS2CPacket) {
         BlockState blockState = Module.mc.level.getBlockState(blockEventS2CPacket.getPos());
         if (blockState.getBlock() instanceof ChestBlock && blockEventS2CPacket.getB0() == 1 && blockEventS2CPacket.getB1() == 1) {
            this.observedOpenedChests.add(blockEventS2CPacket.getPos());
         }
      }
   }

   private boolean isValidBlockAlt(BlockPos pos) {
      if (Module.mc.level == null) {
         return false;
      }

      BlockState blockState = Module.mc.level.getBlockState(pos);
      return blockState.getBlock() instanceof ChestBlock || blockState.getBlock() instanceof EnderChestBlock || blockState.getBlock() instanceof ShulkerBoxBlock;
   }

   private static boolean isValidBlock(Block block) {
      return !invalidBlocks.contains(block) && SlotIndexMapper.isValidBlock(block);
   }

   private static boolean isValid(Item item) {
      return item instanceof BlockItem blockItem && !invalidBlocks.contains(blockItem.getBlock()) && SlotIndexMapper.isValid(item);
   }

   private void performActionImpl() {
      int n = ((Number)this.minDelay.getValue()).intValue();
      int n2 = ((Number)this.maxDelay.getValue()).intValue();
      if (n > n2) {
         this.nextDelay = n;
      } else {
         int n3 = n2 - n + 1;
         int n4 = n3 <= 1 ? 0 : RandomUtils.RAND.nextInt(1, n3);
         this.nextDelay = n + n4;
      }
   }

   private record Entry(int inventorySlot, InteractionHand hand) {
      private static boolean isValidBlock(Block block) {
         BlockState defaultState = block.defaultBlockState();
         VoxelShape outlineShape = defaultState.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
         return Block.isFaceFull(outlineShape, Direction.DOWN);
      }

      public boolean isValid() {
         if (this.hand == InteractionHand.OFF_HAND) {
            ItemStack offHandStack = Module.mc.player.getOffhandItem();
            if (!offHandStack.isEmpty() && offHandStack.getItem() instanceof BlockItem) {
               return isValidBlock(Block.byItem(offHandStack.getItem()));
            }
         }

         ItemStack stack = Module.mc.player.getInventory().getItem(this.inventorySlot);
         return !stack.isEmpty() && stack.getItem() instanceof BlockItem && isValidBlock(Block.byItem(stack.getItem()));
      }

      public int getInventorySlot() {
         return this.inventorySlot;
      }

      public InteractionHand getHand() {
         return this.hand;
      }
   }
}
