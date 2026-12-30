# img2bin · Google Play 上架文案与信息包

## 应用基础信息
- **应用名称（Title，≤30 字符）**：`img2bin - 图片转BIN` （16 字符）
- **英文备选标题**：`img2bin - Image to BGRA BIN`
- **应用包名（Application ID）**：`cc.eu.iamcwt.img2bin`
- **版本号**：`versionName 1.0.0` / `versionCode 1`
- **分类**：工具（Tools）
- **标签**：图片转换 / 像素数据 / 离线工具 / BGRA / 二进制
- **默认语言**：简体中文（可额外提供英文）
- **价格**：免费

## 简短描述（Short Description，≤80 字符）
`离线将图片转换为 BGRA .bin，支持旋转、翻转、336×480 裁切与反向校验。`

## 完整描述（Full Description）
```text
img2bin 是一款轻量、纯本地离线的图片转二进制（.bin）工具，严格兼容 lite-image2bin.js 的 BGRA 像素与 8 字节头部格式，适合嵌入式屏幕、单片机、图像算法与硬件开发场景。

核心功能：
• 图片旋转与翻转：支持 -90° / +90° 步进旋转、水平/垂直翻转、-45° 至 +45° 自由角度微调，每张图独立记录变换状态。
• 灵活尺寸适配：支持保留原始尺寸、336×480 预设（一键横竖对调）及自定义像素尺寸（1–65535，可锁定宽高比）。
• 智能裁切与缩放：支持 Cover 裁切填充（九宫格对齐 + 画布单指拖拽微调位置）、Contain 完整缩放（透明/黑/白/深灰背景）与 Stretch 拉伸铺满。
• 批量处理与分享：通过系统 Photo Picker 多选图片，支持单张保存 .bin、系统一键分享及导出 .zip 批量包。
• 文件头与 Hex 检视：直观查看 Magic、尺寸字、总字节数以及前 32 字节彩色标注 Hex Dump，支持一键复制。
• .bin 反向预览校验：导入任意 .bin 文件校验文件头与像素长度，棋盘格还原预览，并支持导出/分享为 PNG。

二进制格式规范：
• 偏移 0..3：Uint32 LE，固定 Magic = 256 (0x00000100)
• 偏移 4..7：Uint32 LE，(width << 0) + (height << 16)
• 偏移 8.. ：W × H × 4 字节行优先 BGRA 像素数据

隐私与安全：
完全不联网、不申请存储权限、不收集任何个人信息，所有转换均在设备本地完成。

开源地址：https://github.com/chenwentao123456/img2bin-android
```

## 本次版本更新说明（Release Notes，≤500 字符）
```text
img2bin 1.0.0 首次发布：
• 支持图片离线转换为 BGRA .bin（兼容 lite-image2bin.js 格式）
• 支持 -90°/+90°、自由角度旋转及水平/垂直翻转
• 支持原始/336×480/自定义尺寸与 Cover/Contain/Stretch 裁切缩放
• 支持批量 ZIP 导出、Hex 检视与 .bin 反向预览校验
```

## Google Play Console 表单填写建议
- **隐私政策 URL**：`https://github.com/chenwentao123456/img2bin-android/blob/main/PRIVACY_POLICY.md`
- **数据安全（Data Safety）**：
  - 是否收集或分享用户数据：**否**（不收集，不分享）
  - 数据传输是否加密：不适用 / 是（无外部传输）
  - 用户是否可请求删除数据：不适用（应用不存储、不收集用户数据）
- **广告**：本应用不包含广告
- **内容分级**：面向所有年龄段 / 工具类（完成简短问卷即可）
- **目标受众与声明**：非儿童向应用，不包含广告与内购
- **权限声明**：Manifest 未声明 `INTERNET` 与存储权限，采用系统 Photo Picker 与 SAF

## 素材文件（位于 `store/`）
- `store/icon-512.png`：512 × 512 px（高分辨率图标）
- `store/feature-graphic-1024x500.png`：1024 × 500 px（置顶大图 / Feature Graphic）

## 发布前提醒（个人开发者账号）
1. Google Play 要求首次上架使用 **Android App Bundle（.aab）**，上传 `app/build/outputs/bundle/release/app-release.aab`。
2. 2023 年后新注册的**个人开发者账号**需先在 Play Console 完成 **12 名测试人员、连续 14 天封闭测试**后才能申请正式发布上架。
3. 妥善备份项目外部的签名密钥（`img2bin-android-keystore/img2bin-release.jks` 及 `keystore-info.txt`），切勿上传至公开仓库；若开启 Google Play App Signing，请将 `.jks` 作为 **Upload key** 上传或首次上传 `app-release.aab` 时选择由 Google 生成/托管应用签名密钥。
