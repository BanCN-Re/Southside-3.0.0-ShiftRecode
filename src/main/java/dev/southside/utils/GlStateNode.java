package dev.southside.utils;

public class GlStateNode {
   public boolean depthTestEnabled;
   public boolean blendEnabled;
   public boolean cullEnabled;
   public boolean scissorEnabled;
   public GlStateNode next;
   public GlStateNode previous;
}
