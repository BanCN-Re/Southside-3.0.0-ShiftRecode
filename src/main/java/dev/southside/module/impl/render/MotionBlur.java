package dev.southside.module.impl.render;

import com.google.gson.JsonObject;
import com.google.gson.annotations.SerializedName;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.render.GlHelper;
import dev.southside.render.MotionBlurRenderer;
import dev.southside.utils.NumberValue;
import java.util.Map;

public final class MotionBlur extends Module {
   @SerializedName("persistence")
   public final NumberValue persistence = new NumberValue("Trail Half-Life (ms)", 35, 10, 100, 5);
   @SerializedName("renderer")
   private final MotionBlurRenderer renderer = new MotionBlurRenderer();

   public MotionBlur() {
      super(Category.Render, "MotionBlur", "动态模糊：为世界画面添加短暂残影，保留 HUD 清晰。");
   }

   @Override
   public void loadFromJson(JsonObject json) {
      this.loadConfigWithAliases(json, Map.of(this.persistence.getLabel(), "残影半衰期 (ms)"));
   }

   public void render() {
      if (this.isEnabled() && mc2.level != null) {
         if (mc2.screen == null && mc2.getOverlay() == null && mc2.isWindowActive()) {
            this.renderer
               .performAction(
                  mc2.getMainRenderTarget(), mc2.level, mc2.getCameraEntity(), mc2.options.getCameraType(), ((Number)this.persistence.getValue()).doubleValue()
               );
         } else {
            this.renderer.performAction();
         }
      } else if (this.renderer.isValid()) {
         GlHelper.bindWrite(mc2.getMainRenderTarget(), true);
      }
   }

   public void renderEx() {
      this.renderer.isValid();
   }

   @Override
   public void onDisable() {
      this.renderer.performAction();
   }
}
