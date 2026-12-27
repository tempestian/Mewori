<p align="center">
  <img src="../assets/mewori_logo.png" alt="Mewori 徽标" width="160" />
</p>

<h1 align="center">Mewori</h1>

<details align="center">
  <summary>🌐 <strong>语言 (13)</strong> — 简体中文 · English · Türkçe · Deutsch · Español · +8</summary>
  <br />
  <p align="center">
    <a href="../../README.md">English</a> ·
    <a href="README.tr.md">Türkçe</a> ·
    <a href="README.de.md">Deutsch</a> ·
    <a href="README.es.md">Español</a> ·
    <a href="README.fr.md">Français</a> ·
    <a href="README.it.md">Italiano</a> ·
    <a href="README.pt-BR.md">Português (Brasil)</a><br />
    <a href="README.id.md">Bahasa Indonesia</a> ·
    <a href="README.ru.md">Русский</a> ·
    <a href="README.ar.md">العربية</a> ·
    <a href="README.ja.md">日本語</a> ·
    <a href="README.ko.md">한국어</a> ·
    <strong>简体中文</strong>
  </p>
</details>

<br />

<p align="center">
  <a href="https://github.com/tempestian/Mewori/releases/latest"><img src="https://img.shields.io/github/v/release/tempestian/Mewori?style=flat-square&color=D67A95&label=Release" alt="最新版本" /></a>
  <a href="https://github.com/tempestian/Mewori/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/tempestian/Mewori/ci.yml?branch=main&style=flat-square&label=Android%20CI" alt="Android CI" /></a>
  <a href="../../LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-7CB69D?style=flat-square" alt="Apache 2.0 许可证" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026–36)-7BA9D9?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Languages-13-9C89C9?style=flat-square" alt="支持 13 种语言" />
</p>

<p align="center">
  采用温暖 Material 3 设计的本地优先 Android <strong>日程手账、习惯追踪、提醒应用与个人回忆日记</strong>。<br />
  无需账号、无广告、无云端同步、无任何追踪 — 你的计划、习惯、闹钟与回忆都只保存在你的设备本地。
</p>

<p align="center">
  <a href="https://github.com/tempestian/Mewori/releases/latest">下载 APK</a> ·
  <a href="https://tempestian.com/mewori">官方网站</a> ·
  <a href="https://github.com/tempestian/Mewori/issues">反馈问题</a> ·
  <a href="https://github.com/tempestian/Mewori/discussions">社区讨论</a>
</p>

---

## 应用截图

<table>
  <tr>
    <td align="center"><img src="../assets/screenshots/zh-CN/01_calendar.webp" alt="日历" width="250" /><br /><sub><b>日历</b></sub></td>
    <td align="center"><img src="../assets/screenshots/zh-CN/02_daily_planner.webp" alt="日程手账" width="250" /><br /><sub><b>日程手账</b></sub></td>
    <td align="center"><img src="../assets/screenshots/zh-CN/03_diary_entry.webp" alt="个人日记" width="250" /><br /><sub><b>个人日记</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="../assets/screenshots/zh-CN/04_planned_upcoming.webp" alt="计划与习惯" width="250" /><br /><sub><b>计划与习惯</b></sub></td>
    <td align="center"><img src="../assets/screenshots/zh-CN/05_sticker_picker.webp" alt="贴纸包" width="250" /><br /><sub><b>7 套贴纸 · 140 枚贴纸</b></sub></td>
    <td align="center"><img src="../assets/screenshots/zh-CN/06_amoled_dark.webp" alt="AMOLED 纯黑模式" width="250" /><br /><sub><b>AMOLED 纯黑模式</b></sub></td>
  </tr>
</table>

## 核心特性

- **一体化日程、习惯与提醒引擎：** 将 **日历**、**日程手账**、**计划中心** 以及 **5 款桌面小组件** 无缝串联同步：
  - **习惯追踪与数据分析：** 支持是/否型及可计数型（带单位的 `≥` / `≤` 目标）习惯，支持固定或灵活的每周/每月目标、自定义每日状态、每日备注、归档管理、连续打卡记录、30 天统计、交互式 8 周热力图、6 个月及按星期维度的坚持度图表，并支持一键导入 **Loop Habit Tracker** 数据（`.db`、`.zip`、`.csv`）。
  - **待办任务：** 始终支持完成勾选（`✓`），配备精准闹钟（`setAlarmClock`）、全屏提醒、默认或按任务自定义的提醒铃声（系统铃声或本地音频），以及灵活的重复规则（每天、工作日、周末、指定星期、每月、每年），且每一天的完成状态相互独立。
  - **提醒事项：** 专为账单、房租、预约与日常事务打造 — 既可设置为付款或处理后勾选完成，也可设为纯提醒模式，并支持自动重新排期与响铃中/已关闭/已错过闹钟的实时记录。
  - **纪念日与生理周期：** 集中管理生日、纪念日与重要节点，提供倒计时（*“还有 X 天”*）和提前提醒；同时提供可选的 **生理周期** 追踪功能，支持各阶段预测与多条周期历史记录。
- **两本风格迥异的多页手账本：**
  - **日程手账（`Ajanda`）：** 支持多页书写的每日计划本，内置横线、点阵、方格、薰衣草与樱花纸张模板，支持贴合横线的文字排版、自由手绘画布（钢笔、铅笔、荧光笔、像素擦与整笔擦、撤销/重做）、语音笔记、长按即可预览的拍立得媒体卡片、可选链接预览，以及 3D 翻页或纵向滚动浏览。
  - **个人日记（`Hatıra Defteri`）：** 宁静舒缓的时间轴回忆流，提供 6 种心情记录与按心情筛选、*往年今日* 回忆闪回、多页日记正文、横线/点阵/空白日记纸张、贴纸、图片与语音附件，以及串联相关日期的 **双向反向链接**。
- **多历法系统与时间格式：** 可在 **公历（格里高利历）**、**伊朗太阳历（贾拉利历）** 与 **伊斯兰太阴历** 之间自由切换，支持自定义一周起始日（周一/周日）、原生中日韩（CJK）日期格式以及 12 小时/24 小时制。
- **7 套贴纸包 · 140 枚定制矢量贴纸：** 用 140 枚专为浅色纸张与 AMOLED 深色纸张精心设计的模切风格矢量贴纸装点你的日程手账和日记（*Mewori Cats、Memories & Mood、Planner & Washi、Seasonal & Sakura、Cafe & Cups、Cookie Buddies、Cake Faces*）— 支持拖拽、缩放、旋转、翻转、最近使用贴纸以及防止误触的严格只读锁定模式。
- **主题配色、纸张色调、应用图标与 5 款桌面小组件：** 可在 **经典手账纸**（默认）与 **跟随主题纸张** 之间选择，内置 7 套手工调色主题并支持 Android 12+ 壁纸动态取色，全面覆盖浅色、深色与纯黑 AMOLED 模式；另提供可选边角猫咪贴纸、14 款自适应应用图标，以及 **5 款自适应主题的桌面小组件**（**Mewori 今日**、**Mewori 计划**、**Mewori 习惯**、**Mewori 日记与每周心情**、**Mewori 生理周期**）。
- **隐私安全、即时搜索与校验备份：** 支持跨任务、习惯、提醒、日记、图片说明、语音笔记与 `#标签` 的即时全文搜索；可选生物识别/PIN 应用锁（附带最近任务截屏保护与锁定状态下的小组件隐私隐藏）；支持本地存储与临时缓存清理；提供本地 `.mewori` 备份与恢复，具备 SHA-256 完整性校验、可选 **AES-256-GCM** 加密（600,000 次 PBKDF2 迭代）、**自动备份同步文件夹** 支持以及数据库降级恢复（同时向下兼容 `.zip` 备份）。
- **13 种语言与完整 RTL 支持：** 内置应用内语言切换器，支持 **English**、**Türkçe**、**Deutsch**、**Español**、**Français**、**Italiano**、**Português (Brasil)**、**Bahasa Indonesia**、**Русский**、**العربية**（完整从右到左排版）、**日本語**、**한국어** 与 **简体中文**。

## 安装方式

前往 [GitHub Releases](https://github.com/tempestian/Mewori/releases/latest) 下载最新签名 APK，并直接安装到 Android 8.0 及以上设备。官方发布版本均使用永久发布密钥签名，后续升级可直接覆盖安装，无需卸载旧版。

## 技术细节

- **应用包名：** `com.tempestian.mewori`
- **技术栈：** Kotlin、Jetpack Compose、Material 3、Hilt、Room（`v19`）、DataStore、Coroutines/Flow — 100% 采用开源 AndroidX 依赖，零专有 SDK，零分析统计组件。
- **系统兼容性：** Android 8.0 及以上（`minSdk 26`，`targetSdk 36`）。
- **架构说明：** 请参阅 [docs/ARCHITECTURE.md](../ARCHITECTURE.md)。

## 从源码构建

### 环境要求

Mewori 使用现代 Android 工具链 — 大多数本地构建失败源于 JDK 版本过旧、缺少 SDK 36 或 IDE/Gradle 版本过低：

- **JDK 17**（例如 Eclipse Temurin 17）— 请将 `JAVA_HOME` 指向 JDK 17。
- **Android SDK Platform 36** 与 **Build-Tools 36**（`compileSdk 36`，`targetSdk 36`）— 将 `ANDROID_HOME` 指向你的 Android SDK 目录，或在本地创建包含 `sdk.dir=/path/to/Android/Sdk` 的 `local.properties` 文件。
- **Gradle Wrapper（`./gradlew`）：** 请始终使用项目自带的 `./gradlew`（`Gradle 9.6.0`、`AGP 9.5.3`、`Kotlin 2.4.10`、`KSP 2.3.12`），不要使用系统全局安装的 Gradle。如使用 Android Studio 打开项目，请选用支持 `AGP 9.5+` 的版本。

### 构建命令

构建调试版（Debug）APK：

```bash
./gradlew assembleDebug
```

运行单元测试与 Lint 检查：

```bash
./gradlew testDebugUnitTest lintDebug
```

构建未签名、适用于 F-Droid 的发布版 APK（已禁用 `dependenciesInfo` 与 `vcsInfo` 以满足可复现构建要求）：

```bash
./gradlew assembleRelease -PmeworiVersionName=0.6.2 -PmeworiVersionCode=32
```

> **关于可复现构建与 SHA-256 校验的说明：** `local.properties` 或签名密钥库等本地文件绝不会作为源码构建输入（`local.properties` 仅用于告知 Gradle Android SDK 的位置）。官方 GitHub Release APK 使用项目私有发布密钥签名，因此其原始文件哈希值与本地未签名构建产物不同；如需与官方 Release APK 进行逐比特可复现性验证，请比对未签名构建产物，或使用 `apksigcopier`（与 F-Droid Reproducible Builds 相同的方法）将官方发布签名复制到你本地构建的未签名 APK 上再进行校验。

如需在 GitHub Releases 发布签名版 APK，请手动触发 **Actions → Build & Publish APK Release → Run workflow** 并填写 `version_name` 与 `version_code`。

## 参与贡献、隐私与安全

- **参与贡献：** 提交 Pull Request 前请先阅读 [CONTRIBUTING.md](../../CONTRIBUTING.md)。
- **隐私政策：** 请查看 [PRIVACY_POLICY.md](../../PRIVACY_POLICY.md)。
- **安全政策：** 如发现安全漏洞，请遵循 [SECURITY.md](../../SECURITY.md) 中的指引私下报告。

## 致谢

- 特别感谢 **[mkkurisu](https://github.com/mkkurisu)** 提供的漏洞反馈与细致的功能建议。
- 特别感谢 **Elif ❤️** 提供的贴纸包灵感与创意点子。

## 许可证

Apache License 2.0 — 详见 [LICENSE](../../LICENSE)。
