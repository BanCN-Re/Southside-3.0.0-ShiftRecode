package dev.southside.utils.player;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.world.InteractionHand;

/**
 * Arm swings the way the 26.4 client performs them. Attacking and mining animate locally and then
 * send a punch packet; using or placing an item only animates.
 */
public final class Swings {
   private Swings() {
   }

   public static void attack(LocalPlayer player, InteractionHand hand) {
      player.swing(hand, player.getItemInHand(hand).getAttackAnimation(), false);
      // The punch packet carries no hand: the server always reads it as the main hand.
      if (hand == InteractionHand.MAIN_HAND) {
         player.connection.send(ServerboundPunchPacket.INSTANCE);
      }
   }

   public static void use(LocalPlayer player, InteractionHand hand) {
      player.swing(hand, player.getItemInHand(hand).getInteractAnimation(), false);
   }
}
