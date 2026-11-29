package dev.southside.patch;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.Resource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

/**
 * In-memory / jar-backed resource provider & native DLL loader for 0-Mixin / hot-inject mode.
 * Supplies both classpath resources (getResourceAsStream) and Minecraft ResourceManager
 * resources for namespaces "southside" and "oneconfig".
 */
public final class PayloadResources {
   private static final Logger LOGGER = LogManager.getLogger("Southside-Resources");
   private static final Map<String, byte[]> MEMORY = new ConcurrentHashMap<>();
   private static volatile Path sourceJarPath;
   private static volatile boolean nativeLoaded = false;

   private static final PackResources VIRTUAL_PACK = new VirtualPackResources();

   static {
      try {
         Path jar = PatchAgent.getAgentJarPath();
         if (jar != null) {
            registerJar(jar);
         }
      } catch (Throwable ignored) {
      }
   }

   private PayloadResources() {
   }

   public static PackResources getVirtualPack() {
      return VIRTUAL_PACK;
   }

   public static synchronized void registerJar(Path jarPath) {
      if (jarPath != null && jarPath.equals(sourceJarPath) && !MEMORY.isEmpty()) {
         return;
      }
      sourceJarPath = jarPath;
      if (jarPath == null || !Files.isRegularFile(jarPath)) {
         return;
      }
      int count = 0;
      try (ZipFile zip = new ZipFile(jarPath.toFile())) {
         var entries = zip.entries();
         while (entries.hasMoreElements()) {
            ZipEntry e = entries.nextElement();
            if (e.isDirectory()) continue;
            String name = normalize(e.getName());
            if (name.endsWith(".class") || name.startsWith("META-INF/")) {
               if (!name.startsWith("META-INF/windows/")) continue;
            }
            try (InputStream is = zip.getInputStream(e)) {
               MEMORY.put(name, is.readAllBytes());
               count++;
            }
         }
         LOGGER.info("Indexed {} payload resources from {}", count, jarPath.getFileName());
      } catch (IOException ex) {
         LOGGER.error("Failed to index payload jar {}", jarPath, ex);
      }
   }

   public static void put(String path, byte[] data) {
      if (path != null && data != null) {
         MEMORY.put(normalize(path), data);
      }
   }

   public static int size() {
      return MEMORY.size();
   }

   private static String normalize(String path) {
      String p = path.replace('\\', '/');
      while (p.startsWith("/")) p = p.substring(1);
      return p;
   }

   public static byte[] getBytes(String path) {
      if (path == null) return null;
      String norm = normalize(path);
      byte[] data = MEMORY.get(norm);
      if (data != null) return data;
      // Fallback: read from classloader (works in dev / -javaagent / jar modes)
      try (InputStream is = PayloadResources.class.getClassLoader().getResourceAsStream(norm)) {
         if (is != null) {
            data = is.readAllBytes();
            MEMORY.put(norm, data);
            return data;
         }
      } catch (IOException ignored) {
      }
      if (sourceJarPath != null && Files.isRegularFile(sourceJarPath)) {
         try (ZipFile zip = new ZipFile(sourceJarPath.toFile())) {
            ZipEntry e = zip.getEntry(norm);
            if (e != null) {
               try (InputStream is = zip.getInputStream(e)) {
                  data = is.readAllBytes();
                  MEMORY.put(norm, data);
                  return data;
               }
            }
         } catch (IOException ignored) {
         }
      }
      return null;
   }

   public static InputStream open(String path) {
      byte[] bytes = getBytes(path);
      if (bytes != null) {
         return new ByteArrayInputStream(bytes);
      }
      return null;
   }

   public static InputStream open(String path, Class<?> fallbackClass) {
      InputStream in = open(path);
      if (in != null) return in;
      if (fallbackClass != null) {
         return fallbackClass.getResourceAsStream(path);
      }
      return null;
   }

   public static Optional<Resource> getMcResource(Identifier id) {
      if (id == null) return Optional.empty();
      String ns = id.getNamespace();
      if (!"southside".equals(ns) && !"oneconfig".equals(ns)) {
         return Optional.empty();
      }
      String assetPath = "assets/" + ns + "/" + id.getPath();
      byte[] bytes = getBytes(assetPath);
      if (bytes == null) {
         return Optional.empty();
      }
      return Optional.of(new Resource(VIRTUAL_PACK, () -> new ByteArrayInputStream(bytes)));
   }

   public static List<Resource> getMcResourceStack(Identifier id) {
      Optional<Resource> res = getMcResource(id);
      if (res.isEmpty()) return List.of();
      List<Resource> list = new ArrayList<>(1);
      list.add(res.get());
      return list;
   }

   public static Map<Identifier, Resource> listMcResources(String startingPath, Predicate<Identifier> filter) {
      Map<Identifier, Resource> result = new TreeMap<>();
      String prefix = startingPath.endsWith("/") ? startingPath : startingPath + "/";
      for (Map.Entry<String, byte[]> e : MEMORY.entrySet()) {
         String key = e.getKey();
         if (!key.startsWith("assets/")) continue;
         int slash = key.indexOf('/', 7);
         if (slash < 0) continue;
         String ns = key.substring(7, slash);
         if (!"southside".equals(ns) && !"oneconfig".equals(ns)) continue;
         String rel = key.substring(slash + 1);
         if (!rel.startsWith(prefix)) continue;
         Identifier id = Identifier.tryBuild(ns, rel);
         if (id != null && filter.test(id)) {
            byte[] data = e.getValue();
            result.put(id, new Resource(VIRTUAL_PACK, () -> new ByteArrayInputStream(data)));
         }
      }
      return result;
   }

   /**
    * Ensures lwjgl_nanovg.dll is extracted to a temp folder and registered via
    * org.lwjgl.librarypath + System.load before NanoVGGL3.nvgCreate is called.
    */
   public static synchronized void ensureNanoVgNativeLoaded() {
      if (nativeLoaded) return;
      String resPath = "windows/x64/org/lwjgl/nanovg/lwjgl_nanovg.dll";
      byte[] dll = getBytes(resPath);
      if (dll == null) {
         LOGGER.warn("Embedded {} not found in payload; relying on default LWJGL loader", resPath);
         nativeLoaded = true;
         return;
      }
      try {
         Path dir = Path.of(System.getProperty("java.io.tmpdir"), "southside-natives-" + ProcessHandle.current().pid());
         Files.createDirectories(dir);
         Path target = dir.resolve("lwjgl_nanovg.dll");
         Files.copy(new ByteArrayInputStream(dll), target, StandardCopyOption.REPLACE_EXISTING);
         target.toFile().deleteOnExit();
         dir.toFile().deleteOnExit();
         String dirStr = dir.toAbsolutePath().toString();
         String curLibPath = System.getProperty("org.lwjgl.librarypath");
         String newLibPath;
         if (curLibPath == null || curLibPath.isEmpty()) {
            newLibPath = dirStr;
         } else if (!curLibPath.contains(dirStr)) {
            newLibPath = dirStr + File.pathSeparator + curLibPath;
         } else {
            newLibPath = curLibPath;
         }
         System.setProperty("org.lwjgl.librarypath", newLibPath);
         try {
            String cfgCur = org.lwjgl.system.Configuration.LIBRARY_PATH.get();
            if (cfgCur == null || cfgCur.isEmpty()) {
               org.lwjgl.system.Configuration.LIBRARY_PATH.set(dirStr);
            } else if (!cfgCur.contains(dirStr)) {
               org.lwjgl.system.Configuration.LIBRARY_PATH.set(dirStr + File.pathSeparator + cfgCur);
            }
         } catch (Throwable ignored) {
         }
         System.load(target.toAbsolutePath().toString());
         nativeLoaded = true;
         LOGGER.info("Loaded embedded lwjgl_nanovg.dll from {}", target);
      } catch (Throwable t) {
         LOGGER.error("Failed to load embedded lwjgl_nanovg.dll", t);
      }
   }

   private static final class VirtualPackResources implements PackResources {
      private final PackLocationInfo info = new PackLocationInfo(
         "southside_payload",
         Component.literal("Southside Payload"),
         PackSource.BUILT_IN,
         Optional.empty()
      );

      @Override
      public @Nullable IoSupplier<InputStream> getRootResource(String... elements) {
         String path = String.join("/", elements);
         byte[] bytes = getBytes(path);
         return bytes == null ? null : () -> new ByteArrayInputStream(bytes);
      }

      @Override
      public @Nullable IoSupplier<InputStream> getResource(PackType type, Identifier location) {
         String path = type.getDirectory() + "/" + location.getNamespace() + "/" + location.getPath();
         byte[] bytes = getBytes(path);
         return bytes == null ? null : () -> new ByteArrayInputStream(bytes);
      }

      @Override
      public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
         String prefix = type.getDirectory() + "/" + namespace + "/" + path;
         for (Map.Entry<String, byte[]> e : MEMORY.entrySet()) {
            if (e.getKey().startsWith(prefix)) {
               String rel = e.getKey().substring(type.getDirectory().length() + 2 + namespace.length());
               Identifier id = Identifier.tryBuild(namespace, rel);
               if (id != null) {
                  byte[] bytes = e.getValue();
                  output.accept(id, () -> new ByteArrayInputStream(bytes));
               }
            }
         }
      }

      @Override
      public java.util.Set<String> getNamespaces(PackType type) {
         return type == PackType.CLIENT_RESOURCES ? java.util.Set.of("southside", "oneconfig") : java.util.Set.of();
      }

      @Override
      public @Nullable <T> T getMetadataSection(MetadataSectionType<T> deserializer) {
         return null;
      }

      @Override
      public PackLocationInfo location() {
         return this.info;
      }

      @Override
      public void close() {
      }
   }
}
