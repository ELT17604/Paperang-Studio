<p align="center">
  <img src="../assets/paperang-studio.svg" alt="Paperang Studio" width="352">
</p>

# Paperang Studio

[English](../README.md) · [下载](https://github.com/ELT17604/Paperang-Studio/releases) · [在线 Wiki](https://paperang-studio-wiki.dependableladybird1.chatgpt.site/zh-CN/) · [仓库文档](INDEX.zh-CN.md)

Paperang Studio 是面向 **Paperang P2 喵喵机**的跨平台打印工具。macOS、Android、Windows 和兼容的浏览器都能在本地排版并直接打印。也可以部署 Relay，从网页向桌面接收端投稿。

**[当前源码与下载](CURRENT.zh-CN.md)** · 最新打包发行 [v0.3.3](RELEASE-v0.3.3.md)

## 选择客户端

| 组件 | 支持的平台与连接 | 使用指南 |
|---|---|---|
| MacClient | macOS 14+ · Paperang P2 蓝牙打印与 Relay 接收 | [安装与使用](USER-GUIDE.zh-CN.md) |
| AndroidClient | Android 13+ · 蓝牙打印、触屏排版与手绘 | [安装与使用](../Android/README.md) |
| WinClient | Windows 10 2004+ / 11 · USB 优先、蓝牙回退与 Relay 接收 | [安装与使用](WINDOWS.zh-CN.md) |
| [WebPrint](https://p2print.patronum.uk/) | 支持 Web Bluetooth 的浏览器 · 本地排版、预览与蓝牙直连 | [运行与使用](WEB.zh-CN.md) |
| LinuxRelayServer | Ubuntu · 自托管网页投稿、打印队列与权限管理 | [部署与配置](../Server/README.md) |

连接 P2 后，先检查黑白预览，再设置浓度与走纸并打印。发布包、源码版本和兼容性见[当前源码与下载](CURRENT.zh-CN.md)。

## 远程打印

浏览器将文字或绘图提交到自建 Relay。MacClient 或 WinClient 领取任务，在本地应用模板、浓度和送纸设置，再发送到 P2。

[部署与接收端配置](REMOTE-PRINTING.zh-CN.md) · [身份与权限](AUTH-v2.zh-CN.md)

WinLite 已暂停功能研发，旧版本说明见[历史指南](WINLITE-LEGACY.zh-CN.md)。

## 文档

- [功能矩阵](FEATURE-MATRIX.zh-CN.md)和[版本规则](VERSIONING.zh-CN.md)
- [中转与本机 HTTP API](API-v2-032.md)、[蓝牙协议](PROTOCOL.zh-CN.md)和 [USB 协议](USB-PROTOCOL.zh-CN.md)
- [历史截图](../assets/screenshots/README.md)、[界面设计](DESIGN.md)和[本地测试](../tests/README.md)
- [构建与架构](ARCHITECTURE.zh-CN.md)、[参与开发](CONTRIBUTING.zh-CN.md)和[变更记录](CHANGELOG.zh-CN.md)

## 许可

[CC BY-NC-SA 4.0](../LICENSE) · [声明与署名](../NOTICE)

© 2026 ELT Group
