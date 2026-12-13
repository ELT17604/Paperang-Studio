# 第一次打印

连接 Paperang P2，编辑一张短纸条，检查黑白预览后发送打印。

## 1. 选择客户端

| 平台 | 安装 | 连接打印机 |
| --- | --- | --- |
| macOS 14 及以上（Apple 芯片） | 从 [GitHub Releases](https://github.com/ELT17604/Paperang-Studio/releases/tag/v0.3.3) 下载 MacClient | 在「打印机」页通过蓝牙扫描 P2 |
| Android 13 及以上 | [安装 AndroidClient](/zh-CN/android/) | 在「打印机」页授权附近设备权限，再扫描 P2 |
| Windows 10 2004 及以上或 Windows 11 | [安装 WinClient](/zh-CN/windows/) | 打开打印机页面，通过 USB 或蓝牙连接 |
| 支持 Web Bluetooth 的浏览器 | [打开 WebPrint](https://p2print.patronum.uk/) | 使用浏览器的设备选择器连接 P2 |

## 2. 编辑并预览

输入一行简短文字，或导入一张图片。检查黑白预览，再根据纸张调整浓度和送纸。P2 工作台的可打印宽度为 576 点。

## 3. 发送打印

选中已连接的 P2，发送预览内容。扫描不到设备时，检查打印机是否开机以及蓝牙是否启用。WinClient 也可通过 USB 连接。各平台的连接选项和打印控制见客户端指南。

## 接下来

- [查看功能矩阵](/zh-CN/feature-matrix/)，按图片、排版或模板需求选择客户端。
- [部署远程打印](/zh-CN/remote-printing/)，通过自托管 Relay 接收浏览器提交的任务。
- [查阅 API v2 契约](/zh-CN/api-v2-032/)，将应用接入本机 API 或 Relay。
- [比较当前源码版本与已发布安装包](/zh-CN/current/)，下载后核对校验和。
