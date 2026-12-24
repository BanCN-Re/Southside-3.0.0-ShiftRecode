package dev.southside.anticheat.player;

import dev.southside.utils.ClientChat;
import cc.polyfrost.oneconfig.utils.Notifications;
import dev.southside.Southside;
import dev.southside.module.Module;
import dev.southside.module.impl.client.Notification;
import dev.southside.module.impl.misc.HackerDetector;
import dev.southside.utils.EaseInOutCubicAnimation;
import dev.southside.utils.IText;
import dev.southside.utils.OneConfigScreen;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class PlayerData {
   private final Player player;
   private float violationLevel;
   private boolean flagAnnouncementReady = true;
   private Vec3 lastPosition;
   private int blinkCounter;
   private int stutterCounter;
   private int lastBlinkTick = -1000;
   private int fastWebCounter;
   private int lastFastWebFlagTick = -1000;
   private final LinkedList<Float> yawHistory = new LinkedList<>();
   private int rotationSnapCounter;
   private int rotationSumFlags;
   private int rotationVarianceFlags;
   private int rotationSwitchCounter;
   private int towerJumpCount;
   private int towerDecayTicks;
   private int lastTowerRiseTick = -1000;
   private int lastTowerFlagTick = -1000;
   private final List<Long> placementTimestamps = new ArrayList<>();
   private final List<Boolean> placementSneaking = new ArrayList<>();
   private BlockPos targetBlockPos;
   private int lastTargetBlockY = -1;
   private int lastScaffoldSpeedFlagTick = -1000;

   public PlayerData(Player player2) {
      this.player = player2;
      this.lastPosition = player2.position();
   }

   public Player getPlayer() {
      return this.player;
   }

   public float getViolationLevel() {
      return this.violationLevel;
   }

   public void setViolationLevel(float f) {
      this.violationLevel = f;
   }

   public boolean isFlagAnnouncementReady() {
      return this.flagAnnouncementReady;
   }

   public void setFlagAnnouncementReady(boolean flag) {
      this.flagAnnouncementReady = flag;
   }

   public Vec3 getLastPosition() {
      return this.lastPosition;
   }

   public void setLastPosition(Vec3 vec) {
      this.lastPosition = vec;
   }

   public int getBlinkCounter() {
      return this.blinkCounter;
   }

   public void setBlinkCounter(int n) {
      this.blinkCounter = n;
   }

   public int getStutterCounter() {
      return this.stutterCounter;
   }

   public void setStutterCounter(int n) {
      this.stutterCounter = n;
   }

   public int getLastBlinkTick() {
      return this.lastBlinkTick;
   }

   public void setLastBlinkTick(int n) {
      this.lastBlinkTick = n;
   }

   public int getFastWebCounter() {
      return this.fastWebCounter;
   }

   public void setFastWebCounter(int n) {
      this.fastWebCounter = n;
   }

   public int getLastFastWebFlagTick() {
      return this.lastFastWebFlagTick;
   }

   public void setLastFastWebFlagTick(int n) {
      this.lastFastWebFlagTick = n;
   }

   public LinkedList<Float> getYawHistory() {
      return this.yawHistory;
   }

   public int getRotationSnapCounter() {
      return this.rotationSnapCounter;
   }

   public void setRotationSnapCounter(int n) {
      this.rotationSnapCounter = n;
   }

   public int getRotationSumFlags() {
      return this.rotationSumFlags;
   }

   public void setRotationSumFlags(int n) {
      this.rotationSumFlags = n;
   }

   public int getRotationVarianceFlags() {
      return this.rotationVarianceFlags;
   }

   public void setRotationVarianceFlags(int n) {
      this.rotationVarianceFlags = n;
   }

   public int getRotationSwitchCounter() {
      return this.rotationSwitchCounter;
   }

   public void setRotationSwitchCounter(int n) {
      this.rotationSwitchCounter = n;
   }

   public int getTowerJumpCount() {
      return this.towerJumpCount;
   }

   public void setTowerJumpCount(int n) {
      this.towerJumpCount = n;
   }

   public int getTowerDecayTicks() {
      return this.towerDecayTicks;
   }

   public void setTowerDecayTicks(int n) {
      this.towerDecayTicks = n;
   }

   public int getLastTowerRiseTick() {
      return this.lastTowerRiseTick;
   }

   public void setLastTowerRiseTick(int n) {
      this.lastTowerRiseTick = n;
   }

   public int getLastTowerFlagTick() {
      return this.lastTowerFlagTick;
   }

   public void setLastTowerFlagTick(int n) {
      this.lastTowerFlagTick = n;
   }

   public List<Long> getPlacementTimestamps() {
      return this.placementTimestamps;
   }

   public List<Boolean> getPlacementSneaking() {
      return this.placementSneaking;
   }

   public BlockPos getTargetBlockPos() {
      return this.targetBlockPos;
   }

   public void setTargetBlockPos(BlockPos pos) {
      this.targetBlockPos = pos;
   }

   public int getLastTargetBlockY() {
      return this.lastTargetBlockY;
   }

   public void setLastTargetBlockY(int n) {
      this.lastTargetBlockY = n;
   }

   public int getLastScaffoldSpeedFlagTick() {
      return this.lastScaffoldSpeedFlagTick;
   }

   public void setLastScaffoldSpeedFlagTick(int n) {
      this.lastScaffoldSpeedFlagTick = n;
   }

   public void addVl(float f, String text) {
      HackerDetector hackerDetector = Southside.INSTANCE.getModuleManager().getModule(HackerDetector.class);
      this.violationLevel += f;
      if ((Boolean)hackerDetector.log.getValue() && Minecraft.getInstance().gui != null) {
         String formatted = String.format("§7%s §cflagged §7%s §8(+%.1f, VL: %.1f)", this.player.getName().getString(), text, f, this.violationLevel);
         ClientChat.print(Component.empty().append(IText.TEXT).append(Component.literal(formatted)));
      }

      if ((Boolean)hackerDetector.notification.getValue() && (Module.mc.level != null || Module.mc.gui.screen() instanceof OneConfigScreen)) {
         EaseInOutCubicAnimation easeInOutCubicAnimation = new EaseInOutCubicAnimation(3000, 0.0F, 1.0F, false);
         Notifications.INSTANCE
            .send("HackerDetector", this.player.getName().getString() + " → " + text, Notification.iconUtil3, 3000.0F, () -> Notification.computeFloat(easeInOutCubicAnimation));
      }
   }
}
