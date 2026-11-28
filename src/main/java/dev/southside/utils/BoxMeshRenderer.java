package dev.southside.utils;

import dev.southside.render.pipeline.Mesh;
import java.awt.Color;
import net.minecraft.world.phys.AABB;

public class BoxMeshRenderer {
   public static Mesh renderMesh;
   public static Mesh renderMeshValue;

   public static void renderBox(AABB box, Color color) {
      renderMeshValue.renderBoxEx(box, color);
   }

   public static void renderBoxEx(AABB box, Color color) {
      renderMesh.renderBox(box, color);
   }
}
