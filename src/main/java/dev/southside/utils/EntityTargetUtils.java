package dev.southside.utils;

import dev.southside.Southside;
import dev.southside.auth.IrcState;
import dev.southside.auth.IrcUser;
import dev.southside.module.impl.client.Targets;
import dev.southside.module.impl.misc.AntiBot;
import dev.southside.module.impl.misc.Teams;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;

public class EntityTargetUtils {
   public static int computeInt(Entity entity, Entity entity2) {
      return (int)(entity.distanceTo(Minecraft.getInstance().player) - entity2.distanceTo(Minecraft.getInstance().player));
   }

   public static List<Entity> collectItems(float f) {
      return collectItems(-1.0F / 0.0F, f);
   }

   public static List<Entity> collectItems(float x, float y) {
      ArrayList<Entity> list = new ArrayList<>();

      for (Entity entity : Minecraft.getInstance().level.entitiesForRendering()) {
         if (isLivingEntity(entity)
            && entity.distanceTo(Minecraft.getInstance().player) >= x
            && entity.distanceTo(Minecraft.getInstance().player) <= y) {
            list.add(entity);
         }
      }

      list.sort(EntityTargetUtils::computeInt);
      return list;
   }

   public static boolean isLivingEntity(Entity entity) {
      if (entity instanceof LivingEntity && entity != Minecraft.getInstance().player && !(entity instanceof FakePlayerEntity) && isValidTarget(entity)) {
         if (entity instanceof Player player) {
            if (Teams.isValidTarget(player)) {
               return false;
            }

            for (IrcUser ircUser : IrcState.ircUsersSet) {
               if (ircUser.getUuids().contains(player.getUUID().toString())) {
                  return false;
               }
            }

            return Southside.INSTANCE.getFriendManager().friends.contains(player.getName().getString()) ? false : !AntiBot.isBot(player);
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean isValidTarget(Entity entity) {
      Targets targets = Targets.INSTANCE;
      if (entity instanceof Player) {
         return (Boolean)targets.players.getValue();
      } else if (entity instanceof Mob && !(entity instanceof Villager) && !(entity instanceof Animal)) {
         return (Boolean)targets.mobs.getValue();
      } else if (entity instanceof Villager) {
         return (Boolean)targets.villagers.getValue();
      } else {
         return entity instanceof Animal ? (Boolean)targets.animals.getValue() : false;
      }
   }
}
