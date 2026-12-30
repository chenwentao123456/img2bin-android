# img2bin-android

基于 **Kotlin + Jetpack Compose + Material 3 Expressive (MD3E)** 的原生安卓版 `img2bin` 图片转 `.bin` 工具，二进制格式与 Web 版及 `lite-image2bin.js` 逐字节一致。

- Web 版仓库：https://github.com/chenwentao123456/img2bin
- 全程离线本地处理，使用系统 Photo Picker 与 SAF（免存储权限）。

## 功能特性

- **图片旋转与翻转**：支持 `-90°` / `+90°` 步进旋转、水平/垂直翻转、`-45° ~ +45°` 自由角度微调与一键重置（每张图独立保存变换状态）。
- **单张与批量转换**：通过 Photo Picker 多选图片，支持单张保存 `.bin`、系统 Share Sheet 分享及一键导出 `.zip` 批量包。
- **尺寸预设与自定义**：
  - 原始尺寸（默认，与 `lite-image2bin.js` 逐字节一致；若旋转 90°/270° 则自动交换宽高）。
  - `336 × 480` 预设（一键横竖对调 `480 × 336`）。
  - 自定义宽高（`1–65535`，支持比例锁定）。
- **裁切与缩放**：
  - `Cover`（裁切填充）：支持九宫格默认对齐与预览画布单指拖拽微调裁切位置。
  - `Contain`（完整缩放）：支持透明 / 黑 / 白 / 深灰留边底色与九宫格对齐。
  - `Stretch`（拉伸铺满）。
- **Header / Hex 检视**：底部抽屉展示 Magic、`Size Word`、输出分辨率、字节拆分及前 32 字节彩色标注 Hex Dump，支持一键复制。
- **`.bin` 反向预览与校验**：校验 8 字节头部与 BGRA 像素长度，在棋盘格上还原图像（适应 / 1:1 像素），支持导出与分享 `.png`。
- **MD3E 设计语言**：`MaterialExpressiveTheme` + `MotionScheme.expressive()`，Android 12+ 动态取色（Material You），跟随系统/浅色/深色主题切换。

## 二进制格式规范

| 偏移 (Byte) | 长度 | 类型 | 说明 |
| :--- | :--- | :--- | :--- |
| `0..3` | 4 | `Uint32` (LE) | 固定标识 `256`（`0x00000100`，字节序 `00 01 00 00`） |
| `4..7` | 4 | `Uint32` (LE) | 打包尺寸 `(width << 0) + (height << 16)` |
| `8..` | `W × H × 4` | `Uint8[]` | 行优先像素数据，通道顺序为 **`BGRA`** |

## 构建与测试

环境要求：JDK 17+、Android SDK 36。

```powershell
# 运行 JVM 单元测试
.\gradlew.bat testDebugUnitTest

# 构建 Debug APK
.\gradlew.bat assembleDebug

# 构建签名 Release AAB（Google Play 上传）与 Release APK
.\gradlew.bat bundleRelease assembleRelease
```

- 产物位置：
  - Debug APK：`app/build/outputs/apk/debug/app-debug.apk`
  - Release AAB：`app/build/outputs/bundle/release/app-release.aab`
  - Release APK：`app/build/outputs/apk/release/app-release.apk`
- Release 签名通过项目根目录（已 `.gitignore` 忽略）的 `keystore.properties` 读取，未提供该文件时仍可正常构建 Debug 版本与未签名 Release 包。
- Google Play 上架文案与素材见 [PRIVACY_POLICY.md](PRIVACY_POLICY.md) 及 [store/play-store-listing.md](store/play-store-listing.md)。

## 许可证

本项目采用 **MIT + No Capture License (MITNC-1.1)**（`LicenseRef-MITNC-1.1`，Source-Available License, Not OSI Open Source），完整条款见 [LICENSE](LICENSE)。
