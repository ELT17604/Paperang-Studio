# 远程打印与部署

打开 Relay 的 HTTPS 根地址即可投稿或查询任务。MacClient 或 WinClient 接收端会领取已受理的任务并发送到打印机。[WebPrint](WEB.zh-CN.md) 则通过 Web Bluetooth 直连打印机。详见 [Relay 安装](../Server/README.md)、[托管部署升级与回滚](UPGRADE-v0.3.2.md)和[鉴权](AUTH-v2.zh-CN.md)。

Windows：WinClient「远程打印」保存中转地址与配对私钥或 M 执行凭证；「打印机」选择设备，「访问与任务管理」独立使用 C 凭证/私钥登录。详见 [Windows 指南](WINDOWS.zh-CN.md)。Mac：远程打印页选择配对所有者文件或 M 设备凭证；C 面板用于完整历史、预览与管理。后台按设备向外轮询，无需给客户端开放公网端口。模板/浓度/送纸仍在客户端本地控制，支持 text 和 raster1。

网页使用持久安全 Cookie，匿名浏览器注册成功后才可投稿。显式 A 凭证仅收到受理结果，匿名浏览器和 B 可查询各自的任务状态。C 可查看完整历史和投递信息。M 认领任务后通过当前认领密钥获取正文。遇到 `unknown` 时先核对纸面再决定是否重打。打印结果由 C 核对纸面后手动确认。
