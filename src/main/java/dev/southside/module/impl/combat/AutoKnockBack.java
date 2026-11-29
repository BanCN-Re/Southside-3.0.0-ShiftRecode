package dev.southside.module.impl.combat;

import com.google.gson.annotations.SerializedName;
import dev.southside.Southside;
import dev.southside.event.EventTarget;
import dev.southside.event.Stage;
import dev.southside.event.events.DisableRotationEvent;
import dev.southside.event.events.MinecraftClientEvent;
import dev.southside.event.events.StateEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.impl.movement.StrafeFix;
import dev.southside.module.impl.player.KeyPearl;
import dev.southside.module.impl.world.Scaffold;
import dev.southside.module.values.BooleanValue;
import dev.southside.utils.ValuePair;
import dev.southside.utils.EntityTargetUtils;
import dev.southside.utils.EntityPositionHistory;
import dev.southside.utils.NumberValue;
import dev.southside.utils.RotationManager;
import dev.southside.utils.NanoTimer;
import dev.southside.utils.Rotation;
import java.util.Optional;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class AutoKnockBack extends Module {
   @SerializedName("minRange")
   public NumberValue minRange = new NumberValue("Min Range", 3, 2, 10, 0.1F);
   @SerializedName("maxRange")
   public NumberValue maxRange = new NumberValue("Max Range", 8, 2, 16, 0.1F);
   @SerializedName("delay")
   public NumberValue delay = new NumberValue("Delay", 500, 0, 1000, 50);
   @SerializedName("autoSwitchOnlyMainHand")
   public BooleanValue autoSwitchOnlyMainHand = new BooleanValue("AutoSwitch(OnlyMainHand)", true);
   @SerializedName("noSpecialItems")
   public BooleanValue noSpecialItems = new BooleanValue("No Special Items", true);
   @SerializedName("prediction")
   public BooleanValue prediction = new BooleanValue("Prediction", true);
   @SerializedName("predictTicks")
   public NumberValue predictTicks = new NumberValue("Predict Ticks", 4, 1, 10, 1);
   @SerializedName("wallCheck")
   public BooleanValue wallCheck = new BooleanValue("Wall Check", true);
   @SerializedName("throwTimer")
   public NanoTimer throwTimer = new NanoTimer();
   @SerializedName("target")
   public Player target;
   @SerializedName("previousSlot")
   public int previousSlot = -1;
   @SerializedName("throwQueued")
   public boolean throwQueued;

   public AutoKnockBack() {
      super(Category.Combat, "AutoKnockBack", "test");
   }

   public static Optional<Player> getTarget(float x, float y) {
      double d = x * x;
      double d2 = y * y;
      Player player = null;
      double max_value = Double.MAX_VALUE;

      for (Entity entity : Module.mc.level.entitiesForRendering()) {
         if (entity instanceof Player player2 && player2.isAlive() && EntityTargetUtils.isLivingEntity(player2)) {
            double dist = Module.mc.player.distanceToSqr(player2);
            if (dist <= d2 && dist >= d && dist < max_value) {
               max_value = dist;
               player = player2;
            }
         }
      }

      return Optional.ofNullable(player);
   }

   @EventTarget
   public void onState(StateEvent stateEvent) {
      if (stateEvent.getState() == Stage.PRE && Module.mc.player != null && Module.mc.level != null && (Boolean)this.prediction.getValue()) {
         for (Entity entity : Module.mc.level.entitiesForRendering()) {
            if (entity instanceof Player player && player.isAlive() && EntityTargetUtils.isLivingEntity(player)) {
               double dist = Module.mc.player.distanceToSqr(player);
               double d = ((Number)this.maxRange.getValue()).floatValue();
               if (dist <= d * d) {
                  EntityPositionHistory.updateEntity(player);
               }
            }
         }
      }
   }

   @EventTarget
   public void onDisableRotation(DisableRotationEvent disableRotationEvent) {
      if (Module.mc.player != null && Module.mc.level != null && !Module.mc.player.isUsingItem()) {
         if (!Southside.INSTANCE.getModuleManager().getModule(Scaffold.class).isEnabled()
            && Module.mc.screen == null
            && !Module.mc.options.keyAttack.isDown()) {
            if (!BowSpammer.activeValue && !KeyPearl.isWorking()) {
               Optional target2 = getTarget(((Number)this.minRange.getValue()).floatValue(), ((Number)this.maxRange.getValue()).floatValue());
               this.target = null;
               if (!target2.isEmpty()) {
                  Player player = (Player)target2.get();
                  this.target = player;
                  Rotation rotation;
                  if ((Boolean)this.prediction.getValue()) {
                     int n = ((Number)this.predictTicks.getValue()).intValue();
                     Vec3 vec = EntityPositionHistory.computePosition(player, n, (Boolean)this.wallCheck.getValue());
                     rotation = EntityPositionHistory.computeRotation(vec);
                  } else {
                     rotation = RotationManager.getBowRotationToEntity(player);
                  }

                  if (Module.mc.player.hasLineOfSight(player)) {
                     if (this.throwTimer.hasTimePassedDouble((double)((Number)this.delay.getValue()).longValue())) {
                        boolean flag = (Boolean)this.autoSwitchOnlyMainHand.getValue() && this.computeInt() != -1;
                        if (flag || this.isValidEx()) {
                           RotationManager.rotationRequests.add(new ValuePair<>(rotation, 0));
                           RotationManager.moveFixMode = Southside.INSTANCE.getModuleManager().getModule(StrafeFix.class).getMoveFixMode();
                           this.throwQueued = true;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean isValidItem(ItemStack stack) {
      return stack.getItem() == Items.SNOWBALL || stack.getItem() == Items.EGG;
   }

   private boolean isValidItemEx(ItemStack stack) {
      return isValidItem(stack) && (!(Boolean)this.noSpecialItems.getValue() || !stack.has(DataComponents.CUSTOM_NAME));
   }

   public boolean isValidEx() {
      return this.isValidItemEx(Module.mc.player.getOffhandItem());
   }

   private int computeInt() {
      if (!(Module.mc.player.getInventory().getSelectedItem().getItem() instanceof EnderpearlItem)
         && !(Module.mc.player.getInventory().getSelectedItem().getItem() instanceof BowItem)
         && !(Module.mc.player.getInventory().getSelectedItem().getItem() instanceof CrossbowItem)) {
         for (int i = 0; i < 9; i++) {
            if (this.isValidItemEx(Module.mc.player.getInventory().getItem(i))) {
               return i;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   @EventTarget
   public void onMinecraftClient(MinecraftClientEvent minecraftClientEvent) {
      if (Module.mc.player != null) {
         if (this.previousSlot != -1) {
            dev.southside.patch.McAccess.setSelectedSlot(Module.mc.player.getInventory(), this.previousSlot);
            this.previousSlot = -1;
         }

         if (this.throwQueued && !dev.southside.patch.McAccess.getStartedUsingItem(Module.mc.player)) {
            if (this.throwTimer.hasTimePassedDouble((double)((Number)this.delay.getValue()).longValue())
               && this.isValidEx()
               && !(Boolean)this.autoSwitchOnlyMainHand.getValue()) {
               this.performAction(InteractionHand.OFF_HAND);
            }

            if (this.throwTimer.hasTimePassedDouble((double)((Number)this.delay.getValue()).longValue())) {
               int n = this.computeInt();
               if (n != -1 && (Boolean)this.autoSwitchOnlyMainHand.getValue()) {
                  if (KillAura.targets.isEmpty() && Module.mc.player.getInventory().getSelectedItem().getItem() != Items.BOW) {
                     int n2 = this.computeInt();
                     if (n2 != -1) {
                        this.previousSlot = dev.southside.patch.McAccess.getSelectedSlot(Module.mc.player.getInventory());
                        dev.southside.patch.McAccess.setSelectedSlot(Module.mc.player.getInventory(), n2);
                     }
                  }

                  if (isValidItem(Module.mc.player.getMainHandItem())) {
                     this.performAction(InteractionHand.MAIN_HAND);
                  }
               }
            }
         }
      }
   }

   private void performAction(InteractionHand hand) {
      LocalPlayer player = Module.mc.player;
      InteractionResult actionResult = Module.mc.gameMode != null ? Module.mc.gameMode.useItem(player, hand) : InteractionResult.FAIL;
      if (actionResult.consumesAction()) {
         Module.mc.player.swing(hand);
         this.throwTimer.reset();
         this.throwQueued = false;
      }
   }

   @Override
   public void onDisable() {
      super.onDisable();
      EntityPositionHistory.clear();
   }

   @Override
   public void postInit() {
      this.addRangedValueRestrict(this.minRange, this.maxRange);
      this.hideIf(this.predictTicks.getLabel(), () -> !(Boolean)this.prediction.getValue());
      this.hideIf(this.wallCheck.getLabel(), () -> !(Boolean)this.prediction.getValue());
   }
}
