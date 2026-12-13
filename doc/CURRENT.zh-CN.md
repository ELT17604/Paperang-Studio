# 当前源码与下载

[English](CURRENT.md) · [功能矩阵](FEATURE-MATRIX.zh-CN.md) · [版本登记](../VERSIONS.json)

当前源码包含 EFDS 1.0.2-fix1 界面更新。GitHub 最新打包发行仍为 [v0.3.3](RELEASE-v0.3.3.md)。要使用下表中的新版本，请从 `main` 构建。发行页提供的校验和适用于该发行的附件。

| 组件 | `main` 的运行时版本 | 最新统一发行附件 |
|---|---|---|
| MacClient | `0.3.4-macclient`，构建号 3401 | `0.3.3-macclient-opt2`，macOS arm64 包 |
| AndroidClient | `0.3.4-androidclient`，versionCode 13 | `0.3.3-androidclient-opt2`，Android APK |
| WinClient | `0.3.4-winclient-dev1` | `0.3.3-winclient-dev5`，Windows x64 安装程序 |
| WebPrint | `0.3.4-web` | [Web/](../Web/) 下的独立静态源码 |
| LinuxRelayServer | `0.3.3-linuxrelayserver` | `0.3.2-linuxrelayserver-opt1`，Relay 源码包 |

## 两种浏览器界面

[WebPrint 蓝牙直连](https://p2print.patronum.uk/) 在浏览器内排版、预览，通过 Web Bluetooth 直连 P2。[LinuxRelayServer](../Server/README.md) 以无桌面 HTTP 服务运行，在根路径提供投稿、手绘和查询状态的网页。MacClient 或 WinClient 领取任务并发送给打印机。服务可从本机终端管理。

MacClient 在“设置”中选择界面语言。AndroidClient 断开打印机后，从应用设置进入系统的应用语言页面。WinClient 在“设置与关于”中选择界面语言，重启后生效。切换语言不会改写保存的打印内容。

Relay 投稿页在页脚切换语言，WebPrint 在偏好设置中切换。两者均支持跟随浏览器、简体中文、英语、日语和瑞典语。Relay HTTP API v2、本机 HTTP API v2 和 raster1 schema 1 各自独立版本化。

## 本次界面更新的验证范围

WebPrint 和 Relay 网页完成本地浏览器检查。MacClient 完成构建、隔离桌面检查和本机 API 测试。AndroidClient 完成构建和模拟器测试。更新后的 WinClient XAML 构建与 Windows 桌面布局仍需 Windows 环境。本次使用模拟打印状态检查界面，未进行实体打印。部分原生高级页面仍保留中文文案。

[构建与打包](ARCHITECTURE.zh-CN.md) · [本地测试](../tests/README.md) · [维护状态](PAUSED-BRANCHES.zh-CN.md)
