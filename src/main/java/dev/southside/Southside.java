package dev.southside;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import dev.southside.command.CommandManager;
import dev.southside.event.EventBus;
import dev.southside.manager.ConfigManager;
import dev.southside.manager.FriendManager;
import dev.southside.manager.StickerManager;
import dev.southside.module.ModuleManager;
import dev.southside.module.impl.misc.AntiNick;
import dev.southside.nanovg.NanoFontRenderer;
import dev.southside.render.GlShader;
import dev.southside.render.NanoVGContext;
import dev.southside.render.ProgressBarOverlay;
import dev.southside.render.ShaderProgram;
import dev.southside.render.pipeline.Mesh;
import dev.southside.render.shader.ShaderFactory;
import dev.southside.render.shader.ShaderType;
import dev.southside.utils.AttackTracker;
import dev.southside.utils.BedTracker;
import dev.southside.utils.BlinkUtils;
import dev.southside.utils.BoxMeshRenderer;
import dev.southside.utils.ChestTracker;
import dev.southside.utils.CustomParticleRenderer;
import dev.southside.utils.FontHelper;
import dev.southside.utils.HiddenItemsKit;
import dev.southside.utils.IMinecraft;
import dev.southside.utils.MovementFreezeManager;
import dev.southside.utils.MovementUtils;
import dev.southside.utils.NanoFontManager;
import dev.southside.utils.OneConfigCore;
import dev.southside.utils.OneConfigEventManager;
import dev.southside.utils.OrbitEventBus;
import dev.southside.utils.RainDropEffect;
import dev.southside.utils.RenderContextHolder;
import dev.southside.utils.RenderDrawBuffer;
import dev.southside.utils.RotationManager;
import dev.southside.utils.SouthsideSounds;
import dev.southside.utils.heypixel.VIPList;
import dev.southside.utils.misc.AIWalkController;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodHandles.Lookup;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ConfigureMainRenderTargetEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL;

@Mod(value = "southside", dist = Dist.CLIENT)
public class Southside implements IMinecraft {
   public static String CLIENT_NAME = "Southside";
   public static String CLIENT_VERSION = "896.3";
   public static String username = "User";
   private static final AtomicBoolean USERNAME_PROMPTED = new AtomicBoolean(false);
   public static Logger LOGGER = LogManager.getLogger(Southside.class);

   static {
      System.setProperty("java.awt.headless", "false");
   }
   public static File FOLDER = resolveGameFolder();
   public static Southside INSTANCE;

   private static File resolveGameFolder() {
      try {
         Minecraft mcInst = Minecraft.getInstance();
         if (mcInst != null && mcInst.gameDirectory != null) {
            return new File(mcInst.gameDirectory, CLIENT_NAME);
         }
      } catch (Throwable ignored) {
      }
      try {
         return new File(net.neoforged.fml.loading.FMLPaths.GAMEDIR.get().toFile(), CLIENT_NAME);
      } catch (Throwable ignored) {
      }
      return new File(".", CLIENT_NAME);
   }
   public static Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public EventBus eventBus = new Southside.Inner(this);
   public ModuleManager moduleManager;
   public CommandManager commandManager;
   public ConfigManager configManager;
   public FriendManager friendManager;
   public ProgressBarOverlay progressBarOverlay;
   public boolean initialized = false;
   private volatile boolean runtimeReady = false;
   public ChestTracker chestTracker;
   public StickerManager stickerManager;
   public ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
   public AtomicBoolean shutdownStarted = new AtomicBoolean(false);

   public void performAction() {
      if (this.shutdownStarted.compareAndSet(false, true)) {
         try {
            if (this.moduleManager != null) {
               this.moduleManager.performActionEx();
            }
         } catch (IOException e) {
            LOGGER.error("Unexpected error in Southside", e);
         }

         this.scheduler.shutdownNow();
         if (RenderSystem.isOnRenderThread()) {
            NanoVGContext.delete();
         }
         OneConfigEventManager.INSTANCE.performActionEx();
      }
   }

   public ChestTracker getChestTracker() {
      return this.chestTracker;
   }

   public FriendManager getFriendManager() {
      return this.friendManager;
   }

   private void registerClientSystems() {
      info("Loading Southside");
      AntiNick.register();
      CustomParticleRenderer.register();
      RainDropEffect.register();
   }

   public static boolean isRuntimeReady() {
      Southside inst = INSTANCE;
      return inst != null && inst.runtimeReady && inst.eventBus != null && inst.moduleManager != null;
   }

   public synchronized void bootstrapRuntime() {
      if (this.runtimeReady) {
         return;
      }
      if (!FOLDER.exists()) {
         FOLDER.mkdirs();
      }
      promptUsername();
      info("Username: " + username);
      this.performActionEx();
      this.registerClientSystems();
      this.runtimeReady = true;
   }

   public static void promptUsername() {
      if (!USERNAME_PROMPTED.compareAndSet(false, true)) {
         return;
      }
      System.setProperty("java.awt.headless", "false");
      if (GraphicsEnvironment.isHeadless()) {
         LOGGER.warn("AWT headless mode is active; using default username '{}'", username);
         return;
      }

      Runnable task = () -> {
         try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
         } catch (Throwable ignored) {
         }

         JDialog dialog = new JDialog((Window) null, "Southside - 用户名", Dialog.ModalityType.APPLICATION_MODAL);
         dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
         dialog.setResizable(false);
         try {
            dialog.setAlwaysOnTop(true);
         } catch (Throwable ignored) {
         }

         JPanel root = new JPanel(new BorderLayout(10, 10));
         root.setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));

         JLabel label = new JLabel("请输入用户名（留空或取消默认 User）：");
         JTextField inputField = new JTextField(username, 22);

         JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
         JButton cancelBtn = new JButton("取消");
         JButton okBtn = new JButton("确定");
         buttons.add(cancelBtn);
         buttons.add(okBtn);

         root.add(label, BorderLayout.NORTH);
         root.add(inputField, BorderLayout.CENTER);
         root.add(buttons, BorderLayout.SOUTH);
         dialog.setContentPane(root);
         dialog.getRootPane().setDefaultButton(okBtn);

         final boolean[] confirmed = { false };
         okBtn.addActionListener(e -> {
            confirmed[0] = true;
            dialog.dispose();
         });
         cancelBtn.addActionListener(e -> dialog.dispose());
         dialog.getRootPane().registerKeyboardAction(
            e -> dialog.dispose(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW
         );

         dialog.pack();
         dialog.setLocationRelativeTo(null);
         dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
               try {
                  dialog.setAlwaysOnTop(false);
                  dialog.setAlwaysOnTop(true);
               } catch (Throwable ignored) {
               }
               dialog.toFront();
               dialog.requestFocus();
               inputField.requestFocusInWindow();
               inputField.selectAll();
            }
         });
         dialog.setVisible(true);

         if (confirmed[0]) {
            String trimmed = inputField.getText() != null ? inputField.getText().trim() : "";
            username = trimmed.isEmpty() ? "User" : trimmed;
         } else {
            username = "User";
         }
      };

      try {
         if (SwingUtilities.isEventDispatchThread()) {
            task.run();
         } else {
            SwingUtilities.invokeAndWait(task);
         }
      } catch (Throwable t) {
         LOGGER.warn("Failed to prompt username via Swing; using default '{}'", username, t);
      }
   }

   public StickerManager getStickerManager() {
      return this.stickerManager;
   }

   public ProgressBarOverlay getProgressBarOverlay() {
      return this.progressBarOverlay;
   }

   public ScheduledExecutorService getScheduler() {
      return this.scheduler;
   }

   public ModuleManager getModuleManager() {
      return this.moduleManager;
   }

   public void performActionEx() {
      info("Start Initializing");
      this.update();
      this.performActionAlt();
      this.performActionImpl();
      this.performActionDirect();
      info("Finish Initializing");
      Runtime.getRuntime().addShutdownHook(new Thread(this::performAction));
   }

   private void update() {
      this.eventBus.subscribeTarget(this);
      performAction(this.eventBus, BedTracker.INSTANCE);
      performAction(this.eventBus, MovementFreezeManager.INSTANCE);
      performAction(this.eventBus, BlinkUtils.INSTANCE);
      performAction(this.eventBus, AIWalkController.INSTANCE);
      performAction(this.eventBus, AttackTracker.INSTANCE);
      this.chestTracker = new ChestTracker();
      performAction(this.eventBus, this.chestTracker);
      this.stickerManager = new StickerManager();
      this.progressBarOverlay = new ProgressBarOverlay();
      performAction(this.eventBus, this.progressBarOverlay);
   }

   private void performActionAlt() {
      GlShader glShader = ShaderFactory.getGlShader(Identifier.fromNamespaceAndPath("southside", "g/pos_color.vert"), "v_pos_color", ShaderType.VERTEX);
      GlShader glShader2 = ShaderFactory.getGlShader(Identifier.fromNamespaceAndPath("southside", "g/pos_color.frag"), "f_pos_color", ShaderType.FRAGMENT);
      ShaderProgram shaderProgram = ShaderFactory.getShaderProgram(glShader, glShader2);
      BoxMeshRenderer.renderMesh = new Mesh(shaderProgram, DefaultVertexFormat.POSITION_COLOR, Mode.TRIANGLES);
      BoxMeshRenderer.renderMeshValue = new Mesh(shaderProgram, DefaultVertexFormat.POSITION_COLOR, Mode.DEBUG_LINES);
      NanoVGContext.timestamp = NanoVGGL3.nvgCreate(3);
      NanoVG.nvgShapeAntiAlias(NanoVGContext.timestamp, true);
      GL.createCapabilities();
      FontHelper.INSTANCE.initialize(NanoVGContext.timestamp);
      NanoFontManager.nanoFontRenderer = new NanoFontRenderer("harmony", "wqy_microhei");
      NanoFontManager.nanoFontRenderers.add(NanoFontManager.nanoFontRenderer);
      info("Initializing GUI vertex buffer");
      RenderContextHolder.renderDrawBufferValue = new RenderDrawBuffer(16384);
      info("Initializing text vertex buffer");
      RenderContextHolder.renderDrawBuffer = new RenderDrawBuffer(2097152);
   }

   private void performActionImpl() {
      this.moduleManager = new ModuleManager();
      this.moduleManager.performAction();
      this.configManager = new ConfigManager();
      this.configManager.performAction();
      this.commandManager = new CommandManager();
      this.commandManager.update();
      this.friendManager = new FriendManager();
   }

   private void performActionDirect() {
      new RotationManager();
      new MovementUtils().performActionEx();
      VIPList.performAction();
      OneConfigEventManager.INSTANCE.performAction();
      OneConfigCore.INSTANCE.performAction();
   }

   public boolean isInitialized() {
      return this.initialized;
   }

   public Southside(IEventBus modEventBus) {
      INSTANCE = this;
      if (!FOLDER.exists()) {
         FOLDER.mkdirs();
      }
      if (modEventBus != null) {
         modEventBus.addListener((ConfigureMainRenderTargetEvent event) -> event.enableStencil());
         modEventBus.addListener(SouthsideSounds::onRegister);
      }
   }

   public void setInitialized(boolean flag) {
      this.initialized = flag;
   }

   public CommandManager getCommandManager() {
      return this.commandManager;
   }

   public ConfigManager getConfigManager() {
      return this.configManager;
   }

   public AtomicBoolean getShutdownStarted() {
      return this.shutdownStarted;
   }

   public EventBus getEventBus() {
      return this.eventBus;
   }

   private static void info(String text) {
      LOGGER.info(text);
   }

   private static void performAction(EventBus eventBus2, Object obj) {
      eventBus2.subscribe(obj);
   }

   public static class Inner extends OrbitEventBus {
      public static Lookup getLookup(Class<?> clazz) throws IllegalAccessException {
         return MethodHandles.privateLookupIn(clazz, MethodHandles.lookup());
      }

      public Inner(Southside southside) {
         this.registerLambdaFactory(Southside.Inner::getLookup);
      }
   }
}
