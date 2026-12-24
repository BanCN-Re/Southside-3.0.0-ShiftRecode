package dev.southside.module.impl.world;

import net.minecraft.world.entity.EntityTypes;
import dev.southside.Southside;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.values.BooleanValue;
import dev.southside.utils.ModeValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

public class EntityEditor extends Module {
   public final ModeValue model = new ModeValue(
      "Model", "Pig", "Pig", "Sheep", "Wolf", "Camel", "Donkey", "Creeper", "Skeleton", "Zombie", "Blaze", "Iron Golem"
   );
   public final BooleanValue allEntities = new BooleanValue("All Entities", false);
   public final BooleanValue players = new BooleanValue("Players", true);
   public final BooleanValue mobs = new BooleanValue("Mobs", false);

   public EntityEditor() {
      super(Category.World, "EntityEditor", "Replace entity models");
   }

   @Override
   public void postInit() {
      super.postInit();
      this.addListener(this.model.getLabel(), this::initPostRunnable);
      this.hideIf(this.players.getLabel(), this.allEntities::getValue);
      this.hideIf(this.mobs.getLabel(), this.allEntities::getValue);
      this.initPostRunnable();
   }

   private void initPostRunnable() {
      this.setInfoText(this.model.getDisplayTextEx());
   }

   public static EntityEditor getEntityEditor() {
      try {
         return Southside.INSTANCE.getModuleManager().getModule(EntityEditor.class);
      } catch (Exception e) {
         return null;
      }
   }

   public static EntityType<? extends Mob> getEntityType() {
      EntityEditor entityEditor = getEntityEditor();
      if (entityEditor == null) {
         return EntityTypes.PIG;
      }

      return switch (entityEditor.model.getValue()) {
         case 1 -> EntityTypes.SHEEP;
         case 2 -> EntityTypes.WOLF;
         case 3 -> EntityTypes.CAMEL;
         case 4 -> EntityTypes.DONKEY;
         case 5 -> EntityTypes.CREEPER;
         case 6 -> EntityTypes.SKELETON;
         case 7 -> EntityTypes.ZOMBIE;
         case 8 -> EntityTypes.BLAZE;
         case 9 -> EntityTypes.IRON_GOLEM;
         default -> EntityTypes.PIG;
      };
   }

   public static int computeInt() {
      EntityEditor entityEditor = getEntityEditor();
      return entityEditor == null ? 0 : entityEditor.model.getValue();
   }

   public static boolean shouldReplace(Entity entity) {
      if (Module.mc.player != null && entity != Module.mc.player) {
         EntityEditor entityEditor = getEntityEditor();
         if (entityEditor == null || !entityEditor.isEnabled()) {
            return false;
         } else {
            return entityEditor.allEntities.getValue()
               ? entity instanceof LivingEntity
               : (Boolean)entityEditor.players.getValue() && entity instanceof Player || (Boolean)entityEditor.mobs.getValue() && entity instanceof Mob;
         }
      } else {
         return false;
      }
   }
}
