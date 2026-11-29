package dev.southside.patch;

import com.sun.tools.attach.VirtualMachine;
import com.sun.tools.attach.VirtualMachineDescriptor;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/**
 * Pure-Java GUI + CLI launcher using the standard JDK 21 Attach API (jdk.attach)
 * to hot-attach Southside into a running Minecraft 1.21.11 NeoForge JVM.
 *
 * Modes:
 *   1. Double-click / GUI:  Southside-Launcher.exe  OR  java -jar Southside-Launcher.jar [--gui]
 *   2. CLI list JVMs:       java -jar Southside-Launcher.jar --list
 *   3. CLI attach by PID:   java -jar Southside-Launcher.jar --pid <PID>
 *   4. CLI auto-attach:     java -jar Southside-Launcher.jar --auto
 *   5. Startup -javaagent:  java -javaagent:Southside-Launcher.jar ...
 */
public final class AttachLauncher {
   private AttachLauncher() {
   }

   public static void main(String[] args) {
      boolean listOnly = false;
      boolean forceGui = false;
      boolean autoCli = false;
      String targetPid = null;

      for (int i = 0; i < args.length; i++) {
         String a = args[i];
         if ("--list".equals(a) || "-l".equals(a)) {
            listOnly = true;
         } else if ("--gui".equals(a)) {
            forceGui = true;
         } else if ("--auto".equals(a)) {
            autoCli = true;
         } else if (("--pid".equals(a) || "-p".equals(a)) && i + 1 < args.length) {
            targetPid = args[++i];
         } else if ("--help".equals(a) || "-h".equals(a)) {
            printUsage();
            return;
         } else if (a.matches("\\d+")) {
            targetPid = a;
         }
      }

      boolean guiMode = (args.length == 0 || forceGui) && !listOnly && targetPid == null && !autoCli;
      if (guiMode) {
         if (GraphicsEnvironment.isHeadless()) {
            System.err.println("[Southside-Attach] Headless environment; use --list, --auto, or --pid <PID>.");
            System.exit(1);
            return;
         }
         SwingUtilities.invokeLater(() -> {
            try {
               showGui();
            } catch (Throwable t) {
               JOptionPane.showMessageDialog(
                  null,
                  "启动界面失败：\n" + t,
                  "Southside Launcher 错误",
                  JOptionPane.ERROR_MESSAGE
               );
            }
         });
         return;
      }

      runCli(listOnly, targetPid);
   }

   private static void runCli(boolean listOnly, String targetPid) {
      List<VirtualMachineDescriptor> vms = listOtherVms();
      List<VirtualMachineDescriptor> mcCandidates = filterMinecraftVms(vms);

      if (listOnly) {
         System.out.println("=== Running JVMs ===");
         for (VirtualMachineDescriptor desc : vms) {
            String tag = isMinecraftVm(desc.displayName()) ? "[MINECRAFT]" : "           ";
            System.out.printf("  PID %-7s %s %s%n", desc.id(), tag, desc.displayName());
         }
         return;
      }

      if (targetPid == null) {
         if (mcCandidates.isEmpty()) {
            System.err.println("[Southside-Attach] No running Minecraft NeoForge JVM found. Use --list or --pid <pid>.");
            System.exit(1);
         }
         if (mcCandidates.size() > 1) {
            System.err.println("[Southside-Attach] Multiple Minecraft JVMs found; please specify --pid <pid>:");
            for (VirtualMachineDescriptor desc : mcCandidates) {
               System.err.printf("  PID %-7s %s%n", desc.id(), desc.displayName());
            }
            System.exit(1);
         }
         targetPid = mcCandidates.get(0).id();
         System.out.println("[Southside-Attach] Auto-selected Minecraft JVM PID " + targetPid + " (" + mcCandidates.get(0).displayName() + ")");
      }

      try {
         Path jarPath = resolveSelfJar();
         System.out.println("[Southside-Attach] Attaching agent " + jarPath + " to PID " + targetPid + "...");
         attachPid(targetPid, jarPath);
         System.out.println("[Southside-Attach] Agent loaded cleanly into PID " + targetPid + ".");
      } catch (Throwable t) {
         System.err.println("[Southside-Attach] Attach failed: " + t);
         t.printStackTrace(System.err);
         System.exit(1);
      }
   }

   private static void showGui() {
      Color bg = new Color(20, 22, 28);
      Color panelBg = new Color(28, 31, 40);
      Color accent = new Color(88, 130, 246);
      Color fg = new Color(235, 238, 245);
      Color muted = new Color(152, 160, 178);

      JFrame frame = new JFrame("Southside 3.0.0 — MC 1.21.11 NeoForge 热附加加载器");
      frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
      frame.setSize(700, 460);
      frame.setMinimumSize(new Dimension(560, 380));
      frame.setLocationRelativeTo(null);

      JPanel root = new JPanel(new BorderLayout(12, 12));
      root.setBackground(bg);
      root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

      JPanel header = new JPanel(new BorderLayout(4, 4));
      header.setBackground(bg);
      JLabel title = new JLabel("Southside 3.0.0 — 0-Mixin 热附加加载器");
      title.setForeground(fg);
      title.setFont(new Font("Microsoft YaHei UI", Font.BOLD, 17));
      JLabel subtitle = new JLabel("选择运行中的纯净 Minecraft 1.21.11 NeoForge 进程（双击条目或点击右下角按钮立即热附加）");
      subtitle.setForeground(muted);
      subtitle.setFont(new Font("Microsoft YaHei UI", Font.PLAIN, 12));
      header.add(title, BorderLayout.NORTH);
      header.add(subtitle, BorderLayout.SOUTH);
      root.add(header, BorderLayout.NORTH);

      DefaultListModel<VmItem> listModel = new DefaultListModel<>();
      JList<VmItem> vmList = new JList<>(listModel);
      vmList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
      vmList.setBackground(panelBg);
      vmList.setForeground(fg);
      vmList.setSelectionBackground(accent);
      vmList.setSelectionForeground(Color.WHITE);
      vmList.setFont(new Font("Consolas", Font.PLAIN, 12));
      vmList.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

      JScrollPane listScroll = new JScrollPane(vmList);
      listScroll.setBorder(BorderFactory.createLineBorder(new Color(48, 53, 68)));
      listScroll.setPreferredSize(new Dimension(650, 180));

      JTextArea logArea = new JTextArea(7, 40);
      logArea.setEditable(false);
      logArea.setBackground(new Color(15, 17, 22));
      logArea.setForeground(new Color(190, 225, 195));
      logArea.setFont(new Font("Consolas", Font.PLAIN, 12));
      logArea.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
      JScrollPane logScroll = new JScrollPane(logArea);
      logScroll.setBorder(BorderFactory.createLineBorder(new Color(48, 53, 68)));

      JPanel center = new JPanel(new BorderLayout(0, 10));
      center.setBackground(bg);
      center.add(listScroll, BorderLayout.CENTER);
      center.add(logScroll, BorderLayout.SOUTH);
      root.add(center, BorderLayout.CENTER);

      JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
      buttons.setBackground(bg);
      JButton refreshBtn = new JButton("刷新进程");
      JButton attachBtn = new JButton("热附加 Southside");
      refreshBtn.setFont(new Font("Microsoft YaHei UI", Font.PLAIN, 12));
      attachBtn.setFont(new Font("Microsoft YaHei UI", Font.BOLD, 12));
      refreshBtn.setBackground(panelBg);
      refreshBtn.setForeground(fg);
      refreshBtn.setFocusPainted(false);
      attachBtn.setBackground(accent);
      attachBtn.setForeground(Color.WHITE);
      attachBtn.setFocusPainted(false);
      buttons.add(refreshBtn);
      buttons.add(attachBtn);
      root.add(buttons, BorderLayout.SOUTH);

      Runnable refreshAction = () -> {
         listModel.clear();
         List<VirtualMachineDescriptor> all = listOtherVms();
         int firstMcIdx = -1;
         for (VirtualMachineDescriptor desc : all) {
            boolean mc = isMinecraftVm(desc.displayName());
            if (mc && firstMcIdx < 0) firstMcIdx = listModel.size();
            listModel.addElement(new VmItem(desc.id(), desc.displayName(), mc));
         }
         if (firstMcIdx >= 0) {
            vmList.setSelectedIndex(firstMcIdx);
            logArea.append("[就绪] 检测到 Minecraft 进程 PID " + listModel.get(firstMcIdx).pid + "\n");
         } else {
            logArea.append("[提示] 当前发现 " + listModel.size() + " 个 Java 进程；请先启动 MC 1.21.11 NeoForge 后点击“刷新进程”。\n");
         }
         logArea.setCaretPosition(logArea.getDocument().getLength());
      };

      Runnable doAttach = () -> {
         VmItem selected = vmList.getSelectedValue();
         if (selected == null) {
            logArea.append("[警告] 请先选择一个目标 JVM 进程。\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
            return;
         }
         attachBtn.setEnabled(false);
         logArea.append("[附加] 正在热附加 Southside 到 PID " + selected.pid + "...\n");
         logArea.setCaretPosition(logArea.getDocument().getLength());
         new SwingWorker<Void, Void>() {
            private Throwable err;

            @Override
            protected Void doInBackground() {
               try {
                  attachPid(selected.pid, resolveSelfJar());
               } catch (Throwable t) {
                  this.err = t;
               }
               return null;
            }

            @Override
            protected void done() {
               attachBtn.setEnabled(true);
               if (this.err == null) {
                  logArea.append("[成功] Southside 已热附加到 PID " + selected.pid + "（切回游戏按 Right Shift 打开 ClickGUI）！\n");
               } else {
                  logArea.append("[失败] 附加异常: " + this.err + "\n");
               }
               logArea.setCaretPosition(logArea.getDocument().getLength());
            }
         }.execute();
      };

      refreshBtn.addActionListener(e -> refreshAction.run());
      attachBtn.addActionListener(e -> doAttach.run());
      vmList.addMouseListener(new MouseAdapter() {
         @Override
         public void mouseClicked(MouseEvent e) {
            if (e.getClickCount() == 2 && attachBtn.isEnabled()) {
               doAttach.run();
            }
         }
      });

      frame.setContentPane(root);
      frame.setVisible(true);
      frame.toFront();
      refreshAction.run();
   }

   private record VmItem(String pid, String displayName, boolean minecraft) {
      @Override
      public String toString() {
         String tag = minecraft ? "[MINECRAFT] " : "            ";
         String name = displayName == null || displayName.isBlank() ? "<unnamed>" : displayName;
         if (name.length() > 80) name = name.substring(0, 77) + "...";
         return String.format("PID %-7s %s%s", pid, tag, name);
      }
   }

   private static List<VirtualMachineDescriptor> listOtherVms() {
      String selfPid = String.valueOf(ProcessHandle.current().pid());
      List<VirtualMachineDescriptor> out = new ArrayList<>();
      for (VirtualMachineDescriptor desc : VirtualMachine.list()) {
         if (!selfPid.equals(desc.id())) {
            out.add(desc);
         }
      }
      return out;
   }

   private static List<VirtualMachineDescriptor> filterMinecraftVms(List<VirtualMachineDescriptor> vms) {
      List<VirtualMachineDescriptor> out = new ArrayList<>();
      for (VirtualMachineDescriptor desc : vms) {
         if (isMinecraftVm(desc.displayName())) {
            out.add(desc);
         }
      }
      return out;
   }

   private static Path resolveSelfJar() throws Exception {
      Path jarPath = Path.of(AttachLauncher.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toAbsolutePath();
      if (!Files.isRegularFile(jarPath)) {
         throw new IllegalStateException("Not running from a JAR file: " + jarPath);
      }
      return jarPath;
   }

   private static void attachPid(String pid, Path jarPath) throws Exception {
      VirtualMachine vm = null;
      try {
         vm = VirtualMachine.attach(pid);
         vm.loadAgent(jarPath.toString(), jarPath.toString());
      } finally {
         if (vm != null) {
            try {
               vm.detach();
            } catch (Exception ignored) {
            }
         }
      }
   }

   private static boolean isMinecraftVm(String displayName) {
      if (displayName == null) return false;
      return displayName.contains("net.neoforged.fml.startup.Client")
         || displayName.contains("net.minecraft.client.main.Main")
         || displayName.contains("cpw.mods.bootstraplauncher")
         || displayName.contains("DevLaunch")
         || displayName.contains("fml.mcVersion");
   }

   private static void printUsage() {
      System.out.println("Southside 3.0.0 (0-Mixin / 0-AT) Hot-Attach Launcher");
      System.out.println("  GUI mode:      Southside-Launcher.exe  OR  java -jar Southside-Launcher.jar [--gui]");
      System.out.println("  CLI attach:    java -jar Southside-Launcher.jar [--list | --auto | --pid <PID>]");
      System.out.println("  Startup mode:  java -javaagent:Southside-Launcher.jar ...");
   }
}
