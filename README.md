# Southside 3.0.0 — Minecraft 1.21.11 (NeoForge)

> **文档导航**
> - 当前文档：**Minecraft 1.21.11 NeoForge 新版完整介绍、构建方式与使用指南**
> - 历史归档：[查看旧版 1.21.4 (Fabric) 逆向与破解分析报告 (`docs/LEGACY_CRACK_REPORT.md`)](docs/LEGACY_CRACK_REPORT.md)
> - 原生模块：[C++17 原生认证模块重建文档 (`native/southside_auth/README.md`)](native/southside_auth/README.md)

**Southside 3.0.0 (ShiftRecode)** 是完整迁移并深度适配至 **Minecraft 1.21.11 + NeoForge 21.11.48** 的开源客户端 Mod 源码工程。项目基于原 1.21.4 Fabric 还原工程彻底重构构建体系、Blaze3D/OpenGL 渲染管线、Mixin 注入点与游戏逻辑，内置 OneConfig 风格 ClickGUI、NanoVG 矢量 UI/字体渲染、3D 空岛交互主界面以及 7 大分类共 134 个客户端模块，开箱即编译、无登录验证限制。

---

## 目录

- [环境与版本规格](#环境与版本规格)
- [核心特性](#核心特性)
- [快速安装与使用](#快速安装与使用)
  - [安装到游戏](#安装到游戏)
  - [默认快捷键与界面交互](#默认快捷键与界面交互)
  - [客户端内置命令](#客户端内置命令)
  - [运行期配置与数据目录](#运行期配置与数据目录)
- [源码构建与开发运行](#源码构建与开发运行)
  - [环境准备](#环境准备)
  - [打包正式 Mod JAR](#打包正式-mod-jar)
  - [开发环境一键启动测试客户端](#开发环境一键启动测试客户端)
  - [可选：重建原生认证 DLL](#可选重建原生认证-dll)
- [项目结构与模块总览](#项目结构与模块总览)
  - [工程目录结构](#工程目录结构)
  - [Java 包分布](#java-包分布)
  - [内置模块清单（134 个）](#内置模块清单134-个)
- [1.21.4 (Fabric) → 1.21.11 (NeoForge) 升级改造说明](#1214-fabric--12111-neoforge-升级改造说明)
- [历史文档与归档路由](#历史文档与归档路由)

---

## 环境与版本规格

| 项目 | 版本 / 规格 |
| :--- | :--- |
| **Minecraft** | `1.21.11`（客户端侧 `CLIENT`） |
| **Mod 加载器** | **NeoForge** `21.11.48`（兼容范围 `[21.11,)`） |
| **构建插件** | NeoForged ModDevGradle `2.0.149` + Gradle `9.2.1` |
| **映射表** | Official Mojang Mappings + Parchment `2025.12.20` (MC 1.21.11) |
| **Java 工具链** | **JDK 21**（`JavaLanguageVersion.of(21)`） |
| **图形/UI 运行时** | OpenGL 3.3 Core + LWJGL `3.3.3` + NanoVG（自动内嵌 Jar-in-Jar 与 Windows natives） |
| **Mod ID / 版本** | `southside` / `3.0.0` |

---

## 核心特性

- **3D 交互式自定义主界面 (`SouthsideTitleScreen`)**
  - 内置动态天空渐变、飘动云层、太阳光晕以及可鼠标交互的 3D 浮空岛屿（含树木、植被、方块破坏粒子与坐姿 3D 玩家模型）。
  - 右下角提供 **「加入空岛」** 按钮（`SkyblockPreviewWorld`），一键创建临时本地超平坦空岛世界（自动生成 128 方块空岛与坐姿访客实体，退出后自动清理临时存档）。
  - 支持在 `ClientSettings` 中切换原版/自定义主界面，自动兼容 In-Game Account Switcher (`ias`)。
- **内置 OneConfig 风格 ClickGUI & HUD 编辑器**
  - 按 `Right Shift` 呼出圆角磨砂 ClickGUI，支持全局搜索、分类切换、收藏夹、动画缩放与 **游戏内高斯模糊后处理着色器 (`southside:blur`)**。
  - 点击左下角 **Edit HUD** 可直接拖拽调整 Watermark、ArrayList、TargetHUD、InventoryHUD、ScoreBoard、PaperDoll、Sticker 等 HUD 组件位置与样式。
- **NanoVG 矢量 UI 与自定义渲染管线**
  - 完整适配 MC 1.21.11 Blaze3D 渲染管线（主目标模板缓冲、FBO 解包、延迟 `GuiRenderState` 同步刷新），提供圆角平滑快捷栏、自定义经验条、聊天动画背景、动态模糊 (`MotionBlur`)、2D/3D ESP 与进度条覆层。
  - 原生支持中文显示（内置文泉驿微米黑 + Harmony 字体回退）与 Windows 输入法 (IME) 候选框跟随。
- **7 大分类 134 个内置模块 + Brigadier 命令系统**
  - 覆盖 Client、Combat、Misc、Movement、Player、Render、World 全套模块，支持多套 JSON 方案热切换、按键绑定、好友管理与 GIF/PNG 动态贴纸。
- **无强制认证阻塞**
  - 默认移除启动阶段外部认证阻塞，同时保留完整 JNI 桥接与 C++17 `native/southside_auth` 重建工程以供研究或二次开发。

---

## 快速安装与使用

### 安装到游戏

1. 安装 **Minecraft 1.21.11** 及对应 **NeoForge 21.11.48+**（建议使用 Java 21 启动）。
2. 将构建产物 `build/libs/southside-3.0.0.jar` 复制到游戏目录的 `mods/` 文件夹中。
   > `southside-3.0.0.jar` 已通过 Jar-in-Jar 自动打包 `lwjgl-nanovg`（含 Windows natives）、`jlayer` 与 `httpclient/httpcore`，无需额外安装前置 Mod。
3. 启动游戏，窗口标题显示为 `southside.exe - 3.0.0` 即加载成功。

### 默认快捷键与界面交互

| 操作 | 默认方式 | 说明 |
| :--- | :--- | :--- |
| **打开 ClickGUI** | `Right Shift`（GLFW 键码 `344`） | 开关模块、修改参数、切换主题与模糊强度（可在 `Preferences` 中改键） |
| **编辑 HUD 布局** | ClickGUI 左下角 `Edit HUD` | 拖拽定位所有 HUD 组件并实时预览 |
| **进入空岛测试世界** | 主界面右下角 `加入空岛` | 自动创建临时单人空岛预览世界，退出后自动删除 |
| **执行客户端命令** | 游戏内聊天栏输入 `.` 开头 | 支持 Tab 补全与聊天框点击交互 |

### 客户端内置命令

在游戏内聊天栏输入 `.` 前缀即可调用（支持 Brigadier 自动补全）：

| 命令 | 别名 | 用法示例 | 功能说明 |
| :--- | :--- | :--- | :--- |
| `.toggle` | `.t` | `.t KillAura` | 开关指定模块 |
| `.bind` | — | `.bind KillAura r`<br>`.bind list` | 绑定模块快捷键或列出所有已绑定快捷键 |
| `.config` | `.cfg` | `.cfg list`<br>`.cfg save pvp`<br>`.cfg load pvp`<br>`.cfg remove pvp` | 列出 / 保存 / 加载 / 删除 JSON 配置方案 |
| `.friend` | `.f` | `.f list`<br>`.f add <玩家名>`<br>`.f del <玩家名>` | 管理好友列表（支持聊天栏一键点击添加/删除在线玩家） |
| `.stickers` | `.sticker` | `.stickers list`<br>`.stickers use sweat.gif`<br>`.stickers off`<br>`.stickers reload` | 管理 HUD 动态 GIF/PNG 贴纸 |
| `.fakeplayer` | — | `.fakeplayer` | 在当前位置生成或移除本地假人实体用于测试 |
| `.goto` | — | `.goto <x> <y> <z>`<br>`.goto stop` | 控制 AI 寻路走到目标坐标或停止寻路 |
| `.irc` | — | `.irc users`<br>`.irc chat <消息>` | 查看 IRC 在线用户或发送 IRC 消息（需在 `ClientSettings` 开启） |
| `.test` | — | `.test ...` | 进度条覆层等客户端测试指令 |

### 运行期配置与数据目录

客户端运行后会在游戏目录下自动创建 `<游戏目录>/Southside-nextgen-reborn/`：

```text
<游戏目录>/Southside-nextgen-reborn/
├── configs/        # .config save/load 管理的模块配置方案 (*.json)
├── stickers/       # 自定义 HUD 贴纸 (.png / .gif)，首次启动自动释放默认动图
└── ...             # 好友列表、运行状态与 OneConfig 偏好配置 (Preferences.json 等)
```

---

## 源码构建与开发运行

### 环境准备

- **操作系统**：Windows 10 / 11 (x64)（NanoVG 原生库当前默认内嵌 `natives-windows`）
- **JDK**：**JDK 21**（需配置 `JAVA_HOME`，或由 Gradle Toolchain 自动管理）
- **内存**：建议可用内存 ≥ 4 GB（`gradle.properties` 默认配置 `-Xmx4G`）

> **提示**：`gradle.properties` 中包含一行本地 JDK 路径示例 `org.gradle.java.installations.paths`，若本机 JDK 21 安装在其他路径，请配置环境变量 `JAVA_HOME` 或按需调整该行。

### 打包正式 Mod JAR

在仓库根目录执行（PowerShell）：

```powershell
.\gradlew.bat clean build --no-daemon
```

若需要指定本机 JDK 21 路径：

```powershell
$env:JAVA_HOME = "C:\Path\To\jdk-21"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
.\gradlew.bat clean build --no-daemon
```

构建完成后，可直接放入 `mods/` 的完整成品 JAR 位于：

```text
build/libs/southside-3.0.0.jar
```

### 开发环境一键启动测试客户端

NeoForge ModDevGradle 已预配置 `client` 运行任务，可直接拉起带热加载的 1.21.11 客户端（工作目录位于 `run/`）：

```powershell
.\gradlew.bat runClient
```

### 可选：重建原生认证 DLL

`native/southside_auth/` 为独立 C++17 工程（Win32 + DirectX 11 + Dear ImGui + WSS），默认构建 Mod 时无需重新编译。如需修改重建，确保已设置 `JAVA_HOME` 且环境中可用 Zig 0.14+（加入 `PATH` 或设置 `ZIG` 环境变量）：

```powershell
cd native\southside_auth
.\build.bat
```

也支持使用 MinGW / MSVC 配合 `native/southside_auth/CMakeLists.txt` 构建，详见 [native/southside_auth/README.md](native/southside_auth/README.md)。

---

## 项目结构与模块总览

### 工程目录结构

```text
Southside/
├── README.md                            当前新版项目文档（1.21.11 NeoForge）
├── docs/
│   └── LEGACY_CRACK_REPORT.md           旧版 1.21.4 (Fabric) 逆向与破解分析报告归档
├── build.gradle                         NeoForge ModDevGradle 2.0.149 / MC 1.21.11 构建脚本
├── gradle.properties                    MC / NeoForge / Parchment 版本与 JVM 参数配置
├── settings.gradle                      Gradle 插件仓库与 Foojay Toolchain 配置
├── gradlew.bat & gradle/wrapper/        Gradle 9.2.1 Wrapper
├── libs/                                本地归档依赖（jlayer、lwjgl-nanovg 及 Windows natives）
├── mappings/
│   ├── full-symbol-map.tsv              原版混淆符号到还原符号的完整映射表（10,568 行）
│   └── yarn-1.21.4+build.8-v2.jar       历史 1.21.4 Yarn Tiny v2 映射归档
├── native/
│   └── southside_auth/                  C++17 重建的原生认证模块源码与构建脚本
└── src/main/
    ├── java/
    │   ├── dev/southside/               客户端核心源码（712 个 Java 文件）
    │   └── cc/polyfrost/oneconfig/      内置精简 OneConfig UI / 配置 / HUD 框架（34 个 Java 文件）
    ├── templates/META-INF/
    │   └── neoforge.mods.toml           NeoForge Mod 元数据模板（自动展开版本变量）
    └── resources/
        ├── southside.mixins.json        客户端 Mixin 配置
        ├── oneconfig.mixins.json        OneConfig Mixin 配置
        ├── META-INF/accesstransformer.cfg  NeoForge AccessTransformer 配置
        ├── auth-ca.pem                  认证服务端 CA 证书
        ├── assets/southside/            贴图、字体、着色器 (post_effect/blur.json 等)、贴纸与音频
        └── native/windows-x86_64/       重建版 southside_auth.dll
```

### Java 包分布

当前工程共包含 **746 个 Java 源文件**（`dev.southside` 712 个 + `cc.polyfrost.oneconfig` 34 个）：

- `dev.southside` (1)：NeoForge `@Mod(value = "southside", dist = Dist.CLIENT)` 主入口 `Southside`，负责注册事件监听、主目标模板缓冲与核心管理器生命周期
- `dev.southside.module` (140)：模块基类 `Module`、`Category`、`ModuleManager`、配置值体系与 7 大分类 134 个功能模块
- `dev.southside.mixin` (102)：针对 Minecraft 1.21.11 渲染、移动、发包、交互、实体、界面与 HUD 的全部 Mixin 与 Accessor
- `dev.southside.event` (46)：事件总线 `EventBus` 与游戏周期、渲染、移动、输入、网络事件定义
- `dev.southside.render` (37)：OpenGL 3.3 渲染辅助（`GlHelper`、`GlStateSnapshot`、`MSAA`、`MotionBlurRenderer`、`NanoVGHelperImpl`、`MenuSceneRenderer`、`MenuSkyRenderer`、`ProgressBarOverlay` 等）
- `dev.southside.command` (19)：Brigadier 客户端命令系统与内置命令实现
- `dev.southside.gui` (7)：`SouthsideTitleScreen`、`CustomScreen` 与内置 HUD 渲染组件
- `dev.southside.auth` (6)：`NativeWebsocketClient`（JNI 桥接）、`IrcClient` 及连接状态定义
- `dev.southside.manager` (4)：`ConfigManager`、`FriendManager`、`IRCManager`、`StickerManager`
- `dev.southside.discordipc` (4)：Discord Rich Presence IPC 通信
- `dev.southside.anticheat` (2)：客户端侧反作弊检测辅助
- `dev.southside.nanovg` (1)：`NanoFontRenderer` NanoVG 字体渲染器
- `dev.southside.nel` (1)：NEL 扩展数据结构
- `dev.southside.utils` (342)：转头管理、移动/发包/背包/攻击/床与箱子追踪、空岛预览世界、AI 寻路、OneConfig 桥接等工具类
- `cc.polyfrost.oneconfig` (34)：内置 OneConfig ClickGUI、偏好配置、字体/模糊处理器与 HUD 框架

### 内置模块清单（134 个）

- **Client (9)**：`ArrayList`, `ClientSettings`, `MCF`, `Notification`, `Renders`, `TabGUI`, `Targets`, `Theme`, `Watermark`
- **Combat (20)**：`AntiFireball`, `AutoClicker`, `AutoCrystal`, `AutoKnockBack`, `AutoRod`, `BackTrack`, `BalanceHitSelect`, `BedAura`, `BowAimAssist`, `BowSpammer`, `Criticals`, `FeetCity`, `GrimFull`, `HitBox`, `KBController`, `KillAura`, `SuperKnockBack`, `TimerRange`, `TriggerBot`, `Velocity`
- **Misc (21)**：`AntiBot`, `AntiExploit`, `AntiNick`, `AntiStaff`, `AutoGApple`, `AutoPixelParty`, `AutoPlay`, `BedwarsHelper`, `BlockHunter`, `ChatBypass`, `ClientSpoof`, `Disabler`, `DiscordPresence`, `FakeLag`, `FuckOffHand`, `GodItemDetector`, `HackerDetector`, `KillSay`, `MatchingBypass`, `MurderFinder`, `Teams`
- **Movement (16)**：`FastWeb`, `Flight`, `GrimFly`, `InventoryMove`, `KeepSprint`, `LongJump`, `LongJump2`, `NoJumpDelay`, `NoPush`, `NoSlow`, `Speed`, `Spider`, `Sprint`, `StrafeFix`, `Timer`, `TP2Bed`
- **Player (21)**：`AntiVoid`, `AntiWeb`, `AutoBucket`, `AutoOffhand`, `AutoPot`, `AutoSoup`, `AutoTool`, `AutoTotem`, `AutoTrap`, `Blink`, `BlockIn`, `Eagle`, `GhostHand`, `HealthBypass`, `InvManager`, `KeyPearl`, `NoFall`, `NoteBot`, `QuickbarManager`, `Stealer`, `Stuck`
- **Render (40)**：`BedShow`, `BrokenClouds`, `Chatting`, `ChestESP`, `Compass`, `CriticalParticle`, `CustomFOV`, `Detector`, `ESP2D`, `FakerVSBin`, `FullBright`, `Glow`, `HUD`, `InventoryHUD`, `IronESP`, `Item2D`, `ItemHighlight`, `ItemHud`, `ItemPhysics`, `ItemTag`, `KillEffect`, `LineBreakFormattor`, `MotionBlur`, `MotionCamera`, `NameProtect`, `NameTags`, `NoRender`, `OldHitting`, `PaperDoll`, `PlayerAppearance`, `PotionEffects`, `RainLove`, `RenderTest`, `ScoreBoard`, `TNTips`, `TargetHUD`, `TimerChange`, `Trajectories`, `ViewClip`, `WorldManager`
- **World (7)**：`AntiLiquid`, `ChestAura`, `ChestWreck`, `EntityEditor`, `FastPlace`, `LightningTracker`, `Scaffold`

---

## 1.21.4 (Fabric) → 1.21.11 (NeoForge) 升级改造说明

相较早期 1.21.4 Fabric 基线，当前版本针对 Minecraft 1.21.11 与 NeoForge 21.11 完成了全量适配：

1. **加载器与构建体系迁移**：从 Fabric Loom + Yarn + AccessWidener 全面切换至 NeoForge ModDevGradle (`2.0.149`) + Official/Parchment Mappings + AccessTransformer (`accesstransformer.cfg`) + `jarJar` 依赖封装。
2. **Blaze3D 渲染管线与 NeoForge Validation 包装解包**：
   - 在 `GlHelper` 中解包 NeoForge 1.21.11 的 `ValidationGpuTexture` 与 `ValidationGpuDevice`，修复自定义 FBO、贴图与深度缓冲获取问题；在 NanoVG 与自定义纹理绘制前后正确解绑并恢复 0 号纹理单元的 OpenGL Sampler Object。
   - 通过 `ConfigureMainRenderTargetEvent#enableStencil` 开启主目标模板缓冲，保障 NanoVG 阴影/描边/裁切一致。
   - 适配 1.21.11 延迟 `GuiRenderState` 与 `GuiRenderer` 机制，在主界面 3D 场景、ClickGUI、自定义快捷栏/经验条与聊天背景绘制前精准刷新 `GuiRenderer`，并将 `DrawContextEvent` 注入点对齐至 `Screen` 渲染前，消除 HUD 穿透界面问题。
   - 更新 1.21.11 太阳资源路径（`textures/environment/celestial/sun.png`）、正交投影缓冲与自定义光照 UBO，并补全 `GlStateSnapshot` 完整状态保存/恢复。
3. **实体插值与退出生命周期修复**：
   - 适配 1.21.11 `InterpolationHandler`，在 `MixinEntity`（`moveOrInterpolateTo` / `snapTo`）补回远程玩家 `IEntityInterpolation` 目标跟踪。
   - 将 `NanoVGContext` 释放时机延后至 `Minecraft#close` 并增加关闭守卫，彻底消除退出游戏时的原生悬空指针崩溃。

---

## 历史文档与归档路由

如果你希望了解本项目最初从原版加密 JAR 反混淆、还原符号表以及分析 `southside_auth.dll` 的完整逆向过程，请直接查看归档报告：

- **旧版 1.21.4 逆向与破解分析报告**：[docs/LEGACY_CRACK_REPORT.md](docs/LEGACY_CRACK_REPORT.md)
- **原生认证 DLL 重建说明**：[native/southside_auth/README.md](native/southside_auth/README.md)
- **原版混淆符号全量映射表**：[mappings/full-symbol-map.tsv](mappings/full-symbol-map.tsv)
