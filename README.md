# Yuyan IME Fork (Baidu-style T9)

A personal fork of [gurecn/YuyanIme-android](https://github.com/gurecn/YuyanIme-android),
licensed under BSD-3-Clause (see [LICENSE](./LICENSE); original copyright notice retained).
This fork is not endorsed by the upstream author.

## Fork changes

- Baidu-style nine-key (T9) layout: left punctuation column / main keys / right column,
  with adjustable column widths and key margins
- Removed a lot, honestly (this is a stripped-down personal build):
  - fancy text （火星文/花漾字）
  - traditional/simplified toggle and the language menu （繁简/语言菜单）
  - all 7 double-pinyin schemes （双拼 7 套：小鹤、智能 ABC、自然码、紫光、微软、搜狗、乱序 17)
  - handwriting input, including the closed-source handwriting library libyuyanwriting.so
    and its character data （手写及字库）
  - five-stroke input （五笔画）
  - physical / external keyboard support （物理/外接键盘）
  - the voice input page （语音页）
  - APK size went from ~54 MB (official) down to ~36.8 MB as a result
- Larger key, punctuation, candidate and composing-pinyin text
- Stronger key-press vibration mapping
- Taller symbol category bar
- Theme fixes: manual light/dark selection persists across IME switches and process
  restarts; light/dark theme choices are written synchronously and materialized in prefs
- Full-display bar off by default
- Candidate bar: left inset so the first candidate is easy to tap; a partially
  visible last candidate is hidden instead of crowding the expand arrow
- Composing pinyin floats above the candidate bar (zero-placeholder overlay);
  candidate bar height is unified so the keyboard does not jump while composing
- Common-character tier switch in keyboard settings (off / tier 1: general-standard level-1 (3500)
  level-1 characters only / tier 2: level 1+2 only / tier 3: all candidates
  sorted level 1 first, level 2 middle, off-table last; each tier described
  in settings; if filtering would leave no candidate, all are shown)
- "My stickers" page: add your own images/GIFs via the system file picker,
  tap to send, manage mode for batch delete, duplicate imports skipped by content hash; emoji categories trimmed to
  recent / hot / smileys plus my stickers. Sticker files stay in app-private
  storage and are not part of this repository
- Decorative keyboard overlay (paw reaches the pressed key center, opacity
  slider, zero-placeholder): the head artwork is NOT distributed in this
  repository; drop your own `usagi_head.webp` into
  `imesdk/src/main/res/drawable-nodpi/` to enable the head, otherwise only
  the arm and paw are drawn

## Notes

- The Rime engine core ships as a prebuilt closed-source native library from upstream
  and is locked to the original package name `com.yuyan.pinyin`; the package name
  therefore cannot be changed.
- Fully offline, no network permission, same as upstream.

---

# 语燕输入法 · Android

这是上游语燕输入法 Android 版的个人 fork，只做 Android，没有官网、没有应用市场上架、没有其他端。基于 Rime 引擎，完全离线运行；九宫格采用百度九键布局，也支持全键。提供候选联想、常用语、剪贴板历史与三档无痕模式，功能以本文说明为准。

不申请网络、存储、位置、辅助功能等权限（清单里只有震动权限），不发起网络请求，不采集、不上传输入内容；用户词频等数据仅保存在本机，敏感场景可开启无痕模式。上游隐私政策原文见 [privacypolicy.md](./privacypolicy.md)，其中开发者信息为上游作者。

| 百度九键 + 装饰层（实拍） | 我的表情（实拍） |
|---|---|
| <img src="images/screenshot-usagi-t9.jpg" width="300" alt="百度九键与装饰层"> | <img src="images/screenshot-stickers.jpg" width="300" alt="我的表情页"> |

| 百度九键（实拍） | 按键效果设置（实拍） |
|---|---|
| <img src="images/screenshot-t9.jpg" width="300" alt="百度九键布局"> | <img src="images/screenshot-settings.jpg" width="300" alt="按键效果设置"> |


## 安装

- 直接下载安装包：[GitHub Releases](https://github.com/genhao3-3/yuyan-ime-fork/releases)。

扫码下载：

| GitHub |
|---|
| <img src="images/download/github.png" width="160" alt="github"> |

## 功能概览

全拼（九宫格 / 全键，百度九键布局：左列标点、右列退格/回车/表情/123、底行中英/空格/符号）、智能英文；
单手键盘、悬浮键盘、键盘尺寸与位置调节、九键列宽调节、空格滑动移动光标、键盘数字行、按键音效与振动、候选字号五档、深色主题自动切换；
主题与皮肤、剪贴板联想、常用语、符号、用户数据导出 / 导入、全面屏导航栏优化、隐藏输入法图标；
候选栏首选左移易点、末候选不完整时隐藏不挤展开箭头、组字拼音悬浮不顶键盘、常用字档位开关（《通用规范汉字表》8105字；关闭/一档仅一级3500字/二档一级+二级6500字/三档全显且一级前二级中三级后表外最后，每档带描述；过滤后无候选时回退全显）、
「我的表情」自定义图片/GIF 表情包（系统相册多选批量添加、重复图按内容哈希去重跳过、点按发送、管理模式批量删除、最近页混排已发自定义表情；表情文件只存本机私有目录，不进本仓库）、
emoji 分类精简为最近/热门/笑脸+我的表情、表情页签顺序可调、键盘装饰层（9 只角色可切换：乌萨奇/黑猫/吉伊/小八/柴犬/仓鼠/企鹅/熊猫/狐狸，爪子精准落键心、透明度滑杆、零占位悬浮；角色素材不随仓库分发，
自备素材图放 `imesdk/src/main/res/drawable-nodpi/` 即启用，无素材只画手臂与爪子）。

本 fork 已删除：火星文/花漾字、繁简转换与语言菜单、双拼、手写、五笔画、物理/外接键盘支持、语音设置页。


## 目录结构

```
yuyan-ime-fork/
├── app/          应用壳：Application、输入法声明、method.xml
├── imesdk/       输入法核心：键盘 UI、候选与方案管理、词库与预编译库
│   ├── libs/                         libyuyanime.so
│   └── src/main/assets/rime/         编译好的词库（build/*.bin）与 opencc 映射
├── images/       实拍截图与下载二维码
└── keystore/     签名材料（已 gitignore，不入库）
```

Gradle 侧两个模块：`:app` 依赖 `:imesdk`（见 `settings.gradle`）。

## 编译构建

### 环境要求

| 项 | 值 |
|---|---|
| JDK | OpenJDK 17 或 21（本 fork 以 21 编译验证） |
| Gradle | 8.13（wrapper 自带，无需本机安装） |
| Android Gradle Plugin | 8.12.2 |
| Kotlin | 2.3.0 |
| compileSdk / targetSdk / minSdk | 36 / 36 / 23 |

### 命令行

```sh
git clone https://github.com/genhao3-3/yuyan-ime-fork.git
cd yuyan-ime-fork
export ANDROID_HOME=~/android-sdk   # 改成自己的 SDK 路径
./gradlew assembleDebug
```

产物在 `app/build/outputs/apk/debug/yuyanIme_<versionCode>_debug.apk`。未配置签名材料时，debug 变体使用 AGP 自带的调试证书，可直接安装调试。

### Android Studio

导入根目录即可，IDE 会自动配置 Android 开发环境；选择目标设备后运行，设备会自动安装并启动语燕输入法。

### 发布签名

发布签名需自备证书。在项目根目录新建 `keystore/`，放入 `*.jks` 与 `keystore.properties`：

```properties
storeFile=keystore/your-release.jks
storePassword=<your-store-password>
keyAlias=testalias
keyPassword=<your-key-password>
```

`keystore/` 整个目录已在 `.gitignore` 中，**不要提交任何密钥材料**。

## 已知问题

- **小米手机键盘菜单点击设置无反应**：跳转应用界面需借助`后台弹出界面`权限，请手动开启：设置 → 应用管理 → 语燕输入法 → 权限管理 → 允许`后台弹出界面`。
- **三星手机按键音量调节无效**：本应用以系统`通知`音量作为按键音量基准，三星则跟随`系统`音量；手机静音时无按键音。

## 许可证与授权声明

上游源码依据 [BSD-3-Clause License](./LICENSE) 开源（含商用），上游采用双授权模式，本 fork 沿用其声明：

**一、开源代码（BSD 3-Clause）** — 可自由使用、研究、修改、分发本仓库公开源码，分发时需保留版权声明与免责声明。

**二、预编译库（`.so`）不适用 BSD** — 内置技术保护措施：

- *未获商业授权*：可集成调试、测试、试用；**不得擅自修改或更换应用包名**，否则核心验证失败，输入功能无法初始化。
- *获得商业授权*：为你指定的包名提供专属预编译库，解除试用期与包名绑定限制。

上述限制**仅针对上游分发的闭源 `.so`**。本仓库公开的是上层调用框架与接口层代码，**不含**对 librime 核心的优化与修改；若需不受包名限制的核心库，可自行改造上游 [librime](https://github.com/rime/librime)（同为 BSD 3-Clause），或联系上游作者获取商业授权版本。

上游 librime 的完整版权声明见 [NOTICE](./NOTICE)。

## 鸣谢

感谢以下优秀的开源社区贡献：
- [RIME](http://rime.im)
- [同文输入法](https://github.com/osfans)
- [小企鹅输入法](https://github.com/fcitx5-android/fcitx5-android)
- [雾凇拼音](https://github.com/iDvel/rime-ice)
- [白霜拼音](https://github.com/gaboolic/rime-frost)

## 反馈与联系

本 fork 的问题提 [issue](https://github.com/genhao3-3/yuyan-ime-fork/issues)。上游问题请去上游仓库反馈。
