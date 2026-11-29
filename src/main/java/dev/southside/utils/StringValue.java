package dev.southside.utils;

import cc.polyfrost.oneconfig.config.data.OptionType;
import dev.southside.module.values.Value;
import org.jetbrains.annotations.NotNull;

public class StringValue extends Value<String> {
   private final String placeholder;
   private final boolean secure;
   private final boolean multiline;
   private final String description;
   private final int size;

   public int getSize() {
      return this.size;
   }

   public boolean isSecure() {
      return this.secure;
   }

   @Override
   public OptionType getOptionType() {
      return OptionType.TEXT;
   }

   public StringValue(@NotNull String text, String text2, boolean flag, boolean flag2, String text3, int n, @NotNull String text4) {
      super(text, text4);
      this.placeholder = text2;
      this.secure = flag;
      this.multiline = flag2;
      this.description = text3;
      this.size = n;
   }

   public String getDescription() {
      return this.description;
   }

   public String getPlaceholder() {
      return this.placeholder;
   }

   public boolean isMultiline() {
      return this.multiline;
   }
}
