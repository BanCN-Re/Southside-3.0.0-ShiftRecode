package dev.southside.module.impl.render;

import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.southside.event.EventTarget;
import dev.southside.event.Stage;
import dev.southside.event.events.ClientWorldEvent;
import dev.southside.event.events.DrawContextEvent;
import dev.southside.event.events.StateEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.values.BooleanValue;
import dev.southside.render.ProjectionUtils;
import dev.southside.utils.NumberValue;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;

public class TNTips extends Module {
   private static final int DEFAULT_INT = 40;
   @SerializedName("tntWarning")
   public final BooleanValue tntWarning = new BooleanValue("TNT Warning", true);
   @SerializedName("warningRange")
   public final NumberValue warningRange = new NumberValue("Warning Range", 30.0F, 1.0F, 10.0F, 1.0F);
   @SerializedName("warningSound")
   public final BooleanValue warningSound = new BooleanValue("Warning Sound", true);
   @SerializedName("tntCountdown")
   public final BooleanValue tntCountdown = new BooleanValue("TNT Countdown", true);
   @SerializedName("countdownScale")
   public final NumberValue countdownScale = new NumberValue("Countdown Scale", 1.5F, 0.5F, 5.0F, 0.1F);
   @SerializedName("warningTicks")
   private int warningTicks;
   @SerializedName("warnedTntIds")
   private final Set<Integer> warnedTntIds = new HashSet<>();

   public TNTips() {
      super(Category.Render, "TNTips", "TNT warning & countdown");
   }

   @Override
   public void postInit() {
      super.postInit();
      this.addDependency(this.warningRange.getLabel(), this.tntWarning.getLabel());
      this.addDependency(this.warningSound.getLabel(), this.tntWarning.getLabel());
      this.addDependency(this.countdownScale.getLabel(), this.tntCountdown.getLabel());
   }

   @Override
   public void onEnable() {
      this.initPostRunnable();
   }

   @EventTarget
   public void onClientWorld(ClientWorldEvent clientWorldEvent) {
      this.initPostRunnable();
   }

   private void initPostRunnable() {
      this.warningTicks = 0;
      this.warnedTntIds.clear();
   }

   @EventTarget
   public void onState(StateEvent stateEvent) {
      if (stateEvent.getState() == Stage.PRE && mc2.level != null && mc2.player != null) {
         if (this.warningTicks > 0) {
            this.warningTicks--;
         }

         if ((Boolean)this.tntWarning.getValue()) {
            double d = ((Number)this.warningRange.getValue()).doubleValue();
            this.warnedTntIds.removeIf(integer -> mc2.level.getEntity(integer) == null);

            for (Entity entity : mc2.level.entitiesForRendering()) {
               if (entity instanceof PrimedTnt && mc2.player.distanceToSqr(entity) <= d * d && this.warnedTntIds.add(entity.getId())) {
                  this.warningTicks = 40;
                  if ((Boolean)this.warningSound.getValue()) {
                     mc2.player.playSound(SoundEvents.BELL_BLOCK, 1.0F, 1.0F);
                  }
               }
            }
         }
      }
   }

   @EventTarget
   public void onDrawContext(DrawContextEvent drawContextEvent) {
      if (mc2.level != null && mc2.player != null) {
         GuiGraphics drawContext = drawContextEvent.getDrawContext();
         if ((Boolean)this.tntWarning.getValue() && this.warningTicks > 0) {
            this.render(drawContext);
         }

         if ((Boolean)this.tntCountdown.getValue()) {
            for (Entity entity : mc2.level.entitiesForRendering()) {
               if (entity instanceof PrimedTnt tntEntity) {
                  this.render(drawContext, drawContextEvent.getTickDelta(), tntEntity);
               }
            }
         }
      }
   }

   private void render(GuiGraphics context, float f, PrimedTnt tntEntity) {
      Vec3 vec = tntEntity.getPosition(f).add(0.0, tntEntity.getBbHeight() + 0.5, 0.0);
      Vec2 vec2f = ProjectionUtils.getVec2f(vec.x, vec.y, vec.z, 0.0, 0.0);
      if (vec2f != null) {
         float f2 = tntEntity.getFuse() / 20.0F;
         String formatted = String.format("%.1fs", f2);
         int n = f2 > 2.0F ? -11141291 : (f2 > 1.0F ? -171 : -43691);
         Matrix3x2fStack matrices = context.pose();
         matrices.pushMatrix();

         try {
            matrices.translate(vec2f.x, vec2f.y);
            float f3 = ((Number)this.countdownScale.getValue()).floatValue();
            matrices.scale(f3, f3);
            int width = mc2.font.width(formatted);
            int n2 = -width / 2;
            context.fill(n2 - 3, -11, n2 + width + 3, 2, Integer.MIN_VALUE);
            context.drawString(mc2.font, formatted, n2, -9, n, true);
         } finally {
            matrices.popMatrix();
         }
      }
   }

   private void render(GuiGraphics context) {
      String text = "TNT is coming!!!";
      int n = (int)(Math.min(1.0F, this.warningTicks / 10.0F) * 255.0F);
      Matrix3x2fStack matrices = context.pose();
      matrices.pushMatrix();

      try {
         matrices.translate(mc2.getWindow().getGuiScaledWidth() / 2.0F, mc2.getWindow().getGuiScaledHeight() / 4.0F);
         short s = 6563;
         matrices.scale(4.0F, 4.0F);
         long l = 6291525062726666896L;
         int n2 = -mc2.font.width(text) / 2;
         byte b = -4;
         context.drawString(mc2.font, text, n2 + 1, b + 1, n << 24 | 4134165, false);
         context.drawString(mc2.font, text, n2, b, n << 24 | 16733525, false);
      } finally {
         matrices.popMatrix();
      }
   }
}
