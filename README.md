# 穷哥们电销助手

穷哥们电销助手是一款面向日常客户联系工作的 Android 应用，帮助整理客户资料、跟进任务和联系记录。客户数据保存在设备本地。
今天睡地板，明天做老板！

Copyright © 2026 lightingLion

## v0.3.0 安装与升级

Android 9 及以上的 ARM64 手机请下载 [libreCRM-v0.3.0-arm64-v8a.apk](https://github.com/lightingLion/libreCRM/releases/download/v0.3.0/libreCRM-v0.3.0-arm64-v8a.apk)。新安装和从 GitHub v0.2.0 升级使用同一个 APK。

从 GitHub v0.2.0 升级请直接安装，不要先卸载旧版。如系统提示签名冲突，请停止安装并保留原应用和本机数据。

不需要图片识别时只下载 APK 即可。离线图片识别模型可在 [v0.3.0 发布页](https://github.com/lightingLion/libreCRM/releases/tag/v0.3.0) 单独下载。

## 功能

- 创建任务名单，管理客户和跟进进度。
- 手动联系客户，记录联系状态与备注；可启用自动拨号（默认关闭），拨号间隔默认 5 秒且可调整。
- 拨打同名客户的另一个号码前，提示上次拨号时间和两个号码。手动、自动拨号均可取消，不自动合并。
- 客户卡片显示姓名首字、状态标签和分组号码。拨号卡可一键复制原号码，复制、保存均有反馈。
- 任务显示分段进度；自动拨号倒计时显示剩余秒数和进度环。导入预览可展开核对明细。
- 设置支持跟随系统、浅色、深色和默认拨号卡。可在「设置 → 外观 → 触感反馈」关闭应用触感。
- 可选离线图片识别，默认关闭，模型单独安装。
- 导入 CSV、Excel 名单，设置字段映射并处理重复记录。
- 导出客户资料为 CSV 或 Excel 文件。

## 使用提示

**重复联系提醒**：只比较本应用曾发起的拨号，不读取系统通话记录，也不推断是否接通。姓名忽略空白和大小写，常见手机号写法统一后比较。同名可能是不同的人，请按实际情况选择「继续拨打」或「取消拨打」。取消会停止本轮自动拨号，不切换到下一位。升级前的备注、联系状态不会被当作拨号历史。

**触感反馈**：默认开启，尊重系统触感设置。切换页面、拖选客户和调节拨号间隔时有轻触感；复制号码、保存联系记录和重复联系提醒使用不同类型的系统反馈。应用不为普通滚动、输入或每秒倒计时请求振动，不新增振动权限。具体效果取决于手机和系统设置。

**离线图片识别**：将配套的 `libreCRM-ocr-v1.zip` 保存到手机，无需解压。在「设置 → 导入 → 离线图片识别」打开开关并选中 ZIP。通过校验后显示相册、拍照及重新识别入口。关闭时释放推理会话并删除应用内模型副本（约 38 MB），不改动你选择的 ZIP、草稿、原图或客户资料。CSV、Excel 和手动录入无需模型。

## 企业定制需求

可根据企业业务需求定制：

- WebDAV 数据管理
- 定期自动导出客户数据
- 从企业公池获取电话本

## 技术栈

| 用途 | 项目 |
| --- | --- |
| Android 开发 | [Kotlin](https://github.com/JetBrains/kotlin) |
| 原生界面与动画 | [Jetpack Compose](https://github.com/androidx/androidx)、[Material 3](https://github.com/androidx/androidx) |
| 本地数据与设置 | [Room](https://github.com/androidx/androidx)、[DataStore](https://github.com/androidx/androidx) |
| 中文 OCR | [PaddleOCR PP-OCRv6 Small](https://github.com/PaddlePaddle/PaddleOCR)、[ONNX Runtime Android](https://github.com/microsoft/onnxruntime) |
| 表格识别与图像处理 | [SLANet_plus](https://github.com/PaddlePaddle/PaddleOCR)、[OpenCV](https://github.com/opencv/opencv) |
| 中文姓名识别 | [HanLP](https://github.com/hankcs/HanLP) |
| 中文字体 | [霞鹜文楷](https://github.com/lxgw/LxgwWenKai) |
| 导入字段匹配 | 项目内实现 |

## 环境要求

- Android 9（API 28）或更高版本
- JDK 17
- Android SDK 36

## 构建

在 Windows PowerShell 中运行：

```powershell
.\gradlew.bat --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease :app:ocrModelPack
```

Linux / macOS 使用 `bash gradlew` 替代 `.\gradlew.bat`。可选 OCR 基准测试依赖本地 `benchmark/` 数据，未提供时显示跳过。

输出位置：

- Debug：`app/build/outputs/apk/debug/app-arm64-v8a-debug.apk`
- Release：`app/build/outputs/apk/release/app-arm64-v8a-release.apk`
- 可选模型包：`app/build/outputs/ocr/libreCRM-ocr-v1.zip`（与 APK 分开发送）

当前 Release 构建沿用开发签名，仅供测试。覆盖安装需使用原安装包对应的签名密钥。不要为解决签名冲突而直接卸载存有客户数据的版本。

## 联系

- 作者邮箱：[hjian9792@gmail.com](mailto:hjian9792@gmail.com)
- GitHub：[lightingLion/libreCRM](https://github.com/lightingLion/libreCRM)

## 许可证

本项目采用 [GNU General Public License v3.0（GPL-3.0）](LICENSE)。

## 第三方许可

第三方组件、模型与字体的许可信息见 [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)，完整许可文本位于 `app/src/main/assets/licenses/`。

客户卡片、搜索筛选、主题切换、进度与折叠交互的设计参考：[DawnUI](https://github.com/csuyincs-creator/dawnui)（清晨方白晓）。本项目独立使用 Jetpack Compose 实现，未包含 DawnUI 代码、样式表或素材。详见[参考组件与许可说明](THIRD_PARTY_LICENSES.md#design-reference-only-not-distributed-dawnui)。
