package dev.southside.utils;

import java.io.InputStream;

public class FontResourceLoader {
   public static InputStream getInputStream(String text) {
      try {
         String text2 = "/assets/southside/fonts/ui/" + text;
         return dev.southside.patch.PayloadResources.open(text2, FontResourceLoader.class);
      } catch (Exception e) {
         return null;
      }
   }
}
