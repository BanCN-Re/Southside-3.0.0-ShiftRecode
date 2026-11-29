package dev.southside.module.impl.render;

import dev.southside.event.EventTarget;
import dev.southside.event.events.XEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.values.BooleanValue;
import java.util.ArrayList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;

public class NoRender extends Module {
   public final BooleanValue potions = new BooleanValue("Potions", false);
   public final BooleanValue explosions = new BooleanValue("Explosions", false);
   public final BooleanValue flowerRocket = new BooleanValue("FlowerRocket", false);
   public final BooleanValue hurtCam = new BooleanValue("HurtCam", false);
   public final BooleanValue armor = new BooleanValue("Armor", false);
   public final BooleanValue noArmorStands = new BooleanValue("NoArmorStands", false);
   public final BooleanValue breakParticles = new BooleanValue("BreakParticles", false);
   public final BooleanValue bossbar = new BooleanValue("Bossbar", false);
   public final BooleanValue nausea = new BooleanValue("Nausea", false);
   public final BooleanValue blindness = new BooleanValue("Blindness", false);
   public final BooleanValue vanillaEffects = new BooleanValue("Vanilla Effects", false);
   public final BooleanValue fishingHook = new BooleanValue("Fishing Hook", true);

   @EventTarget
   public void onX(XEvent xevent) {
      boolean flag = (Boolean)this.potions.getValue();
      boolean flag2 = (Boolean)this.noArmorStands.getValue();
      if (mc2.player != null && mc2.level != null && (flag || flag2)) {
         ArrayList<Entity> list = new ArrayList<>();

         for (Entity entity : mc2.level.entitiesForRendering()) {
            if (flag && entity instanceof AbstractThrownPotion || flag2 && entity instanceof ArmorStand) {
               list.add(entity);
            }
         }

         for (Entity entity2 : list) {
            mc2.level.removeEntity(entity2.getId(), RemovalReason.KILLED);
         }
      }
   }

   public NoRender() {
      super(Category.Render, "NoRender", "remove rendering");
   }
}
