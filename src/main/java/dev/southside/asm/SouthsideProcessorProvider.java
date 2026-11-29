package dev.southside.asm;

import net.neoforged.neoforgespi.transformation.ClassProcessorProvider;

/**
 * SPI entry point loaded by NeoForge FML from META-INF/jarjar/southside-processor-3.0.0.jar
 * (FMLModType: LIBRARY) when Southside.jar is installed in mods/.
 */
public final class SouthsideProcessorProvider implements ClassProcessorProvider {
   @Override
   public void createProcessors(Context context, Collector collector) {
      collector.add(new SouthsideClassProcessor());
   }
}
