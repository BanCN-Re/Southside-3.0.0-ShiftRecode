# Southside 3.0.0 · Minecraft 26.4 Fabric

Southside 是运行在 **Minecraft 26.4 (Fabric)** 上的开源客户端工程，带有 ClickGUI、可拖拽的 HUD、NanoVG 矢量界面、聊天栏命令，以及 7 个分类共 120 个模块。

它既可以作为普通 Fabric Mod 放进 `mods/`，也可以热注入到正在运行的 26.4 Fabric 客户端。

> **声明**：本项目仅供学习与参考，用于研究 Java 字节码、Fabric 加载机制和 OpenGL 界面渲染。项目不提供绕过任何反作弊或安全检测的保证，请勿用于违反服务器规则的场景，使用后果由使用者自行承担。

## 运行环境

| 项目 | 要求 |
| :--- | :--- |
| Minecraft | 26.4.x（在 26.4.1 上开发） |
| Fabric Loader | 0.20.1 或更高 |
| Fabric API | 0.170.1+26.4.1 |
| Java | 25 |
| 图形 API | OpenGL |
| 系统 | Windows 10 / 11 x64 |

## 安装

把 `Southside.jar` 和 Fabric API 放进 26.4 Fabric 实例的 `mods/` 文件夹，启动游戏即可。以 Mod 方式加载时会自动使用 OpenGL，无需改设置。

加载成功后，窗口标题会变成“杀不死我的 只会让我更强大”。

## 热注入

热注入让客户端在不放入 `mods/`、不改启动参数的情况下，加载进一个已经启动的游戏。

> **仅供学习参考。** 热注入使用 JDK 公开的 Attach API 和 Instrumentation，过程不做任何隐藏，**不会绕过任何检测**。

### 目标进程

只支持 **Minecraft 26.4 的 Fabric 客户端进程**，并且：

- 游戏运行在 Java 25 上；
- 已安装 Fabric API；
- 视频设置中的图形 API 为 **OpenGL**。26.4 默认可能使用 Vulkan，此时需要先切换并重启游戏，否则注入会被拒绝并提示原因；
- `mods/` 中没有 `Southside.jar`。

### 使用方法

启动游戏后双击 `Southside-Launcher.exe`，在列表里选中 26.4 的游戏进程并注入。本机需要安装 JDK 25，启动器会自动查找。

也可以使用命令行：

```powershell
.\Southside-Launcher.exe --list
```

```powershell
.\Southside-Launcher.exe --auto
```

```powershell
.\Southside-Launcher.exe --pid <PID>
```

`--list` 列出可注入的进程，`--auto` 自动选择，`--pid` 指定进程。没有 exe 时可以用 `java -jar Southside-Launcher.jar`，参数相同。

### 工作原理

1. 启动器通过 Attach API 把 `Southside-Launcher.jar` 作为 Java Agent 载入目标进程。
2. Agent 确认图形后端是 OpenGL，再把客户端加入 Fabric 的类路径。
3. 已加载的游戏类经 `retransformClasses` 重新转换，在方法体内插入对客户端的调用；补丁不增删字段、方法或接口。
4. 客户端在渲染线程上初始化，并重新加载一次资源包。

### 限制

- 注入后不能卸载，重启游戏即恢复原状。
- 游戏注册表此时已经冻结，因此没有客户端自带的创造模式物品栏分页。

### 启动时加载

同一个 jar 也可以写进 JVM 参数，随游戏一起启动：

```text
-javaagent:D:\Path\To\Southside-Launcher.jar
```

## 使用

| 操作 | 方式 |
| :--- | :--- |
| 打开 ClickGUI | `Right Shift`，可在 Preferences 中修改 |
| 调整 HUD | ClickGUI 左下角的 `Edit HUD` |
| 执行命令 | 聊天栏输入以 `.` 开头的命令，支持 Tab 补全 |

| 命令 | 作用 |
| :--- | :--- |
| `.toggle <模块>`、`.t` | 开关模块 |
| `.bind <模块> <按键>`、`.bind list` | 绑定按键、查看绑定 |
| `.config list / save / load / remove <名称>`、`.cfg` | 管理配置 |
| `.friend list / add / del <玩家>`、`.f` | 管理好友 |
| `.stickers list / use <文件> / off / reload`、`.sticker` | HUD 贴纸 |
| `.goto <x> <y> <z>`、`.goto stop` | 走到指定坐标、停止 |
| `.fakeplayer` | 生成或移除本地假人 |

配置、贴纸和好友列表保存在 `<游戏目录>/Southside/`。

## 模块

- **Client**：ArrayList、ClientSettings、MCF、Notification、Renders、TabGUI、Targets、Theme、Watermark
- **Combat**：AntiFireball、AutoClicker、AutoCrystal、AutoKnockBack、AutoRod、BackTrack、BedAura、BowAimAssist、BowSpammer、Criticals、HitBox、KBController、KillAura、SuperKnockBack、TimerRange、TriggerBot、Velocity
- **Misc**：AntiBot、AntiExploit、AntiNick、AntiStaff、AutoPixelParty、AutoPlay、BlockHunter、ChatBypass、Disabler、DiscordPresence、FakeLag、FuckOffHand、GodItemDetector、HackerDetector、KillSay、MurderFinder、Teams
- **Movement**：FastWeb、InventoryMove、KeepSprint、LongJump、NoJumpDelay、NoPush、NoSlow、Speed、Spider、Sprint、StrafeFix、Timer、TP2Bed
- **Player**：AntiVoid、AntiWeb、AutoBucket、AutoOffhand、AutoPot、AutoSoup、AutoTool、AutoTotem、AutoTrap、Blink、BlockIn、GhostHand、HealthBypass、InvManager、KeyPearl、NoFall、NoteBot、Stealer、Stuck
- **Render**：BedShow、BrokenClouds、Chatting、ChestESP、Compass、CriticalParticle、CustomFOV、Detector、ESP2D、FakerVSBin、FullBright、Glow、HUD、InventoryHUD、IronESP、Item2D、ItemHighlight、ItemHud、ItemPhysics、ItemTag、KillEffect、LineBreakFormattor、MotionBlur、MotionCamera、NameProtect、NameTags、NoRender、OldHitting、PaperDoll、PlayerAppearance、PotionEffects、Projectile、RainLove、ScoreBoard、TNTips、TargetHUD、ViewClip、WorldManager
- **World**：AntiLiquid、ChestAura、ChestWreck、EntityEditor、FastPlace、LightningTracker、Scaffold

## 构建

需要 JDK 25，并让 `JAVA_HOME` 指向它。生成 exe 还需要 MinGW-w64（`g++` 和 `windres`）。

```powershell
.\gradlew.bat dist
```

产物在 `build/dist/`：

| 文件 | 用途 |
| :--- | :--- |
| `Southside.jar` | Fabric Mod |
| `Southside-Launcher.jar` | 热注入启动器，也是 Java Agent |
| `Southside-Launcher.exe` | 启动器的 Windows 单文件版 |

`.\gradlew.bat runClient` 启动开发客户端，`.\gradlew.bat test` 检查所有补丁点和反射成员是否与当前游戏版本匹配。

## 目录结构

```text
native/launcher/             Southside-Launcher.exe 源码
src/main/java/
  dev/southside/asm/         字节码补丁
  dev/southside/patch/       Java Agent、启动器与补丁回调
  dev/southside/fabric/      Fabric 接入
  dev/southside/module/      模块
  dev/southside/             事件、命令、渲染、界面与工具
  cc/polyfrost/oneconfig/    界面与配置框架
src/main/resources/          Mod 元数据、字体、着色器、贴图、音效
src/test/                    补丁校验
```

## 许可

[MIT](LICENSE)
