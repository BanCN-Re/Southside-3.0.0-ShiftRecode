package dev.southside.module.impl.render;

import cc.polyfrost.oneconfig.config.core.OneColor;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.utils.ColorValue;
import dev.southside.utils.StringValue;

public class NameProtect extends Module {
   public final StringValue replacementName = new StringValue("Name", "请输入文本", false, false, "", 1, "Hidden");
   public final ColorValue replacementColor = new ColorValue("Color", new OneColor(-10878977));

   public NameProtect() {
      super(Category.Render, "NameProtect", "Protects your name from being seen by yourself");
   }
}
