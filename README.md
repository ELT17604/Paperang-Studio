<p align="center">
  <img src="assets/paperang-studio.svg" alt="Paperang Studio" width="352">
</p>

# Paperang Studio

[简体中文](doc/README.zh-CN.md) · [Releases](https://github.com/ELT17604/Paperang-Studio/releases) · [Online Wiki](https://paperang-studio-wiki.dependableladybird1.chatgpt.site/en/) · [Repository docs](doc/README.md)

Paperang Studio is a cross-platform printing toolkit for the **Paperang P2**. Compose and print from macOS, Android, Windows or a compatible browser. A self-hosted Relay can accept browser submissions for a desktop receiver.

**[Current source and downloads](doc/CURRENT.md)** · Latest packaged release [v0.3.3](doc/RELEASE-v0.3.3.md)

## Choose a client

| Component | Platform and connection | Guide |
|---|---|---|
| MacClient | macOS 14+ · Paperang P2 Bluetooth printing and Relay reception | [Install and use](doc/USER-GUIDE.md) |
| AndroidClient | Android 13+ · Bluetooth printing, touch layout and drawing | [Install and use](Android/README.md) |
| WinClient | Windows 10 2004+ / 11 · USB-first printing, Bluetooth fallback and Relay reception | [Install and use](doc/WINDOWS.md) |
| [WebPrint](https://p2print.patronum.uk/) | Web Bluetooth browser · Local editing, preview and direct Bluetooth printing | [Run and use](doc/WEB.md) |
| LinuxRelayServer | Ubuntu · Self-hosted browser submissions, print queue and access management | [Deploy and configure](Server/README.md) |

Connect to the P2, check the monochrome preview, then set density and paper feed before printing. See [current source and downloads](doc/CURRENT.md) for packaged builds and compatibility.

## Remote printing

The browser submits notes and drawings to a self-hosted Relay. MacClient or WinClient claims each job, applies the local template and paper settings, and sends it to the P2.

[Deployment and receiver setup](doc/REMOTE-PRINTING.md) · [Authentication and permissions](doc/AUTH-v2.md)

WinLite is in maintenance pause. See the [legacy guide](doc/WINLITE-LEGACY.md) for archived builds.

## Documentation

- [Feature matrix](doc/FEATURE-MATRIX.md) and [versioning](doc/VERSIONING.md)
- [Relay and local HTTP APIs](doc/API-v2-032.md), [BLE protocol](doc/PROTOCOL.md) and [USB protocol](doc/USB-PROTOCOL.md)
- [Historical screenshots](assets/screenshots/README.md), [interface design](doc/DESIGN.md) and [local tests](tests/README.md)
- [Build and architecture](doc/ARCHITECTURE.md), [contributing](CONTRIBUTING.md) and [changelog](CHANGELOG.md)

## License

[CC BY-NC-SA 4.0](LICENSE) · [Notices and attribution](NOTICE)

© 2026 ELT Group
