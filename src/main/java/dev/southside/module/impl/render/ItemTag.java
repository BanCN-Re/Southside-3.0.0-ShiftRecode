package dev.southside.module.impl.render;

import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.southside.event.EventTarget;
import dev.southside.event.events.DrawContextEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.render.ProjectionUtils;
import dev.southside.utils.EnchantmentUtils;
import dev.southside.utils.NumberValue;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;

public class ItemTag extends Module {
   @SerializedName("scale")
   public final NumberValue scale = new NumberValue("Scale", 0.8F, 0.2F, 3.0F, 0.1F);
   @SerializedName("mergeRadius")
   public final NumberValue mergeRadius = new NumberValue("Merge Radius", 1.0F, 0.0F, 5.0F, 0.5F);
   @SerializedName("backgroundAlpha")
   public final NumberValue backgroundAlpha = new NumberValue("Background Alpha", 0.15F, 0.05F, 1.0F, 0.05F);

   public ItemTag() {
      super(Category.Render, "ItemTag", "Display dropped item name tags");
   }

   @EventTarget
   public void onDrawContext(DrawContextEvent drawContextEvent) {
      if (mc2.level != null && mc2.player != null) {
         for (ItemTag.Inner2 inner2 : this.collectItems(drawContextEvent.getTickDelta())) {
            Vec3 vec = inner2.computePosition().add(0.0, 0.5, 0.0);
            Vec2 vec2f = ProjectionUtils.getVec2f(vec.x, vec.y, vec.z, 0.0, 0.0);
            if (vec2f != null) {
               this.renderTag(drawContextEvent.getDrawContext(), vec2f, inner2);
            }
         }
      }
   }

   private List<ItemTag.Inner2> collectItems(float f) {
      ArrayList list = new ArrayList();
      double d = ((Number)this.mergeRadius.getValue()).doubleValue();

      for (Entity entity : mc2.level.entitiesForRendering()) {
         if (entity instanceof ItemEntity itemEntity && !itemEntity.isRemoved() && !itemEntity.getItem().isEmpty()) {
            Vec3 lerpedPos = itemEntity.getPosition(f);
            ItemTag.Inner2 inner2 = null;
            if (d > 0.0) {
               for (Object obj : list) {
                  ItemTag.Inner2 inner22 = (ItemTag.Inner2)obj;
                  if (inner22.computePosition().distanceToSqr(lerpedPos) <= d * d) {
                     inner2 = inner22;
                     break;
                  }
               }
            }

            if (inner2 == null) {
               inner2 = new ItemTag.Inner2();
               list.add(inner2);
            }

            inner2.performAction(itemEntity.getItem(), lerpedPos);
         }
      }

      return list;
   }

   private void renderTag(GuiGraphics context, Vec2 vec2, ItemTag.Inner2 inner2) {
      List list = inner2.collectItems();
      int n = 0;

      for (Object obj : list) {
         ItemTag.Entry entry = (ItemTag.Entry)obj;
         n = Math.max(n, mc2.font.width(entry.getText()));
      }

      if (n > 0) {
         int n2 = n + 8;
         int n3 = 11 * list.size() + 4;
         int n4 = -n2 / 2;
         int n5 = -(n3 + 2);
         Matrix3x2fStack matrices = context.pose();
         matrices.pushMatrix();

         try {
            matrices.translate(vec2.x, vec2.y);
            float f = ((Number)this.scale.getValue()).floatValue();
            matrices.scale(f, f);
            int n6 = (int)(Mth.clamp(((Number)this.backgroundAlpha.getValue()).floatValue(), 0.0F, 1.0F) * 255.0F);
            context.fill(n4, n5, n4 + n2, n5 + n3, n6 << 24);
            int n7 = n5 + 2;

            for (Object obj2 : list) {
               ItemTag.Entry entry2 = (ItemTag.Entry)obj2;
               int n8 = n4 + (n2 - mc2.font.width(entry2.getText())) / 2;
               context.drawString(mc2.font, entry2.getText(), n8, n7, entry2.getColor(), true);
               n7 += 11;
            }
         } finally {
            matrices.popMatrix();
         }
      }
   }

   public static int getHighlightColor(ItemStack stack) {
      if (stack.is(Items.DIAMOND)) {
         return -10308865;
      }

      if (!stack.is(Items.EMERALD) && !stack.is(Items.SLIME_BALL)) {
         boolean flag = stack.getHoverName().getString().contains("一刀")
            || stack.getComponents().toString().contains("一刀")
            || stack.is(Items.GOLDEN_AXE) && EnchantmentUtils.computeInt(Enchantments.SHARPNESS, stack) > 100;
         if (!flag && !stack.is(Items.ENCHANTED_GOLDEN_APPLE)) {
            return stack.is(Items.END_CRYSTAL) ? -4027393 : -1;
         } else {
            return -9101;
         }
      } else {
         return -10099826;
      }
   }

   private record Entry(String text, int color) {
      public String getText() {
         return this.text;
      }

      public int getColor() {
         return this.color;
      }
   }

   private static final class Inner {
      @SerializedName("name")
      public final String name;
      @SerializedName("count")
      public int count;
      @SerializedName("color")
      public int color;

      public Inner(String text, int n) {
         this.name = text;
         this.color = n;
      }
   }

   private static final class Inner2 {
      @SerializedName("sumX")
      private double sumX;
      @SerializedName("sumY")
      private double sumY;
      @SerializedName("sumZ")
      private double sumZ;
      @SerializedName("sampleCount")
      private int sampleCount;
      @SerializedName("entries")
      private final Map<String, ItemTag.Inner> entries = new LinkedHashMap<>();

      public Inner2() {
      }

      public void performAction(ItemStack stack, Vec3 vec) {
         this.sumX = this.sumX + vec.x;
         this.sumY = this.sumY + vec.y;
         this.sumZ = this.sumZ + vec.z;
         this.sampleCount++;
         String string = stack.getHoverName().getString();
         int highlightColor = ItemTag.getHighlightColor(stack);
         ItemTag.Inner inner = this.entries.computeIfAbsent(string, text -> new ItemTag.Inner(string, highlightColor));
         inner.count = inner.count + stack.getCount();
         if (inner.color == -1 && highlightColor != -1) {
            inner.color = highlightColor;
         }
      }

      public Vec3 computePosition() {
         return this.sampleCount == 0 ? Vec3.ZERO : new Vec3(this.sumX / this.sampleCount, this.sumY / this.sampleCount, this.sumZ / this.sampleCount);
      }

      public List<ItemTag.Entry> collectItems() {
         ArrayList list = new ArrayList();

         for (ItemTag.Inner inner : this.entries.values()) {
            list.add(new ItemTag.Entry(inner.count + "x " + inner.name, inner.color));
         }

         return list;
      }
   }
}
