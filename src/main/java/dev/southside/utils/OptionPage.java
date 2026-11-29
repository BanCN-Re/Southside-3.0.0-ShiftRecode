package dev.southside.utils;

import java.util.LinkedHashMap;

public class OptionPage {
   public final String name;
   public final ModData owner;
   public final LinkedHashMap<String, OptionCategory> categories = new LinkedHashMap<>();

   public OptionPage(String text, ModData modData) {
      this.name = text;
      this.owner = modData;
   }
}
