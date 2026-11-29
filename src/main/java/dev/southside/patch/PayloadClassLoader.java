package dev.southside.patch;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Path;
import java.security.CodeSource;
import java.security.Permissions;
import java.security.ProtectionDomain;
import java.security.cert.Certificate;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Child-first isolated ClassLoader for Southside's game-layer classes and shaded
 * libraries (NanoVG, JLayer, Apache HttpClient), wired into NeoForge's
 * ModuleClassLoader fallback chain.
 *
 * Keeps zero net.minecraft.* references so it can be constructed safely on
 * AppClassLoader during both -javaagent (premain) and JDK Attach (agentmain).
 */
public final class PayloadClassLoader extends ClassLoader {
   private final ClassLoader gameLoader;
   private final ClassLoader origFallback;
   private final ClassLoader agentLoader;
   private final URL jarUrl;
   private final ProtectionDomain protectionDomain;
   private final Map<String, byte[]> classBytes = new HashMap<>();
   private final Map<String, byte[]> resources = new HashMap<>();
   private final ThreadLocal<Set<String>> delegatingToGame = ThreadLocal.withInitial(HashSet::new);
   private final ThreadLocal<Set<String>> delegatingResourceToGame = ThreadLocal.withInitial(HashSet::new);

   public PayloadClassLoader(Path jarPath, ClassLoader gameLoader, ClassLoader origFallback) throws IOException {
      super(null);
      this.gameLoader = gameLoader;
      this.origFallback = origFallback != null ? origFallback : ClassLoader.getSystemClassLoader();
      this.agentLoader = PatchAgent.class.getClassLoader();

      this.jarUrl = jarPath.toUri().toURL();
      Permissions perms = new Permissions();
      perms.add(new java.security.AllPermission());
      this.protectionDomain = new ProtectionDomain(new CodeSource(this.jarUrl, (Certificate[]) null), perms, this, null);

      try (ZipFile zip = new ZipFile(jarPath.toFile())) {
         Enumeration<? extends ZipEntry> entries = zip.entries();
         while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            if (entry.isDirectory()) continue;
            String name = entry.getName();
            if (name.equals("module-info.class") || name.endsWith("/module-info.class")) {
               continue;
            }
            if (name.startsWith("META-INF/")) {
               if (!name.startsWith("META-INF/windows/")) {
                  continue;
               }
            }
            byte[] data;
            try (InputStream is = zip.getInputStream(entry)) {
               data = is.readAllBytes();
            }
            if (name.endsWith(".class")) {
               String binaryName = name.substring(0, name.length() - 6).replace('/', '.');
               if (!isAgentCoreClass(binaryName)) {
                  this.classBytes.put(binaryName, data);
               }
            } else {
               this.resources.put(name, data);
            }
         }
      }
   }

   public static boolean isAgentCoreClass(String name) {
      if (name == null) return false;
      return name.equals("dev.southside.patch.PatchAgent")
         || name.startsWith("dev.southside.patch.PatchAgent$")
         || name.equals("dev.southside.patch.PayloadClassLoader")
         || name.startsWith("dev.southside.patch.PayloadClassLoader$")
         || name.equals("dev.southside.patch.AttachLauncher")
         || name.startsWith("dev.southside.patch.AttachLauncher$")
         || name.startsWith("dev.southside.asm.");
   }

   public int getClassCount() {
      return this.classBytes.size();
   }

   public int getResourceCount() {
      return this.resources.size();
   }

   public ClassLoader getGameLoader() {
      return this.gameLoader;
   }

   public ClassLoader getOrigFallback() {
      return this.origFallback;
   }

   @Override
   protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
      synchronized (getClassLoadingLock(name)) {
         Class<?> loaded = findLoadedClass(name);
         if (loaded != null) {
            if (resolve) resolveClass(loaded);
            return loaded;
         }

         // 1. Agent core classes always share the single AppClassLoader definition
         if (isAgentCoreClass(name)) {
            Class<?> c = this.agentLoader.loadClass(name);
            if (resolve) resolveClass(c);
            return c;
         }

         // 2. Southside + OneConfig + shaded libraries are defined directly in this loader
         byte[] bytes = this.classBytes.get(name);
         if (bytes != null) {
            int dot = name.lastIndexOf('.');
            if (dot > 0) {
               String pkg = name.substring(0, dot);
               if (getDefinedPackage(pkg) == null) {
                  try {
                     definePackage(pkg, null, null, null, null, null, null, null);
                  } catch (IllegalArgumentException ignored) {
                  }
               }
            }
            Class<?> defined = defineClass(name, bytes, 0, bytes.length, this.protectionDomain);
            if (resolve) resolveClass(defined);
            return defined;
         }

         // 3. JDK core classes go straight to origFallback / boot loader
         if (name.startsWith("java.") || name.startsWith("jdk.") || name.startsWith("sun.") || name.startsWith("javax.")) {
            Class<?> c = this.origFallback.loadClass(name);
            if (resolve) resolveClass(c);
            return c;
         }

         // 4. Delegate Minecraft / NeoForge / LWJGL / game deps to gameLoader (with re-entrancy guard)
         Set<String> inFlight = this.delegatingToGame.get();
         if (this.gameLoader != null && inFlight.add(name)) {
            try {
               Class<?> c = this.gameLoader.loadClass(name);
               if (resolve) resolveClass(c);
               return c;
            } catch (ClassNotFoundException ignored) {
               // Fall through to origFallback
            } finally {
               inFlight.remove(name);
            }
         }

         // 5. Original fallback (AppClassLoader)
         Class<?> c = this.origFallback.loadClass(name);
         if (resolve) resolveClass(c);
         return c;
      }
   }

   @Override
   public URL getResource(String name) {
      if (name != null) {
         String norm = name.startsWith("/") ? name.substring(1) : name;
         if (this.resources.containsKey(norm)) {
            try {
               return java.net.URI.create("jar:" + this.jarUrl.toExternalForm() + "!/" + norm).toURL();
            } catch (Throwable ignored) {
            }
         }
         Set<String> inFlight = this.delegatingResourceToGame.get();
         if (this.gameLoader != null && inFlight.add(norm)) {
            try {
               URL u = this.gameLoader.getResource(name);
               if (u != null) return u;
            } finally {
               inFlight.remove(norm);
            }
         }
      }
      return this.origFallback.getResource(name);
   }

   @Override
   public InputStream getResourceAsStream(String name) {
      if (name != null) {
         String norm = name.startsWith("/") ? name.substring(1) : name;
         byte[] data = this.resources.get(norm);
         if (data != null) {
            return new ByteArrayInputStream(data);
         }
         Set<String> inFlight = this.delegatingResourceToGame.get();
         if (this.gameLoader != null && inFlight.add(norm)) {
            try {
               InputStream is = this.gameLoader.getResourceAsStream(name);
               if (is != null) return is;
            } finally {
               inFlight.remove(norm);
            }
         }
      }
      return this.origFallback.getResourceAsStream(name);
   }
}
