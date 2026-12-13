# Current source and downloads

[简体中文](CURRENT.zh-CN.md) · [Feature matrix](FEATURE-MATRIX.md) · [Version registry](../VERSIONS.json)

The current source includes the EFDS 1.0.2-fix1 interface update. The latest packaged GitHub release is [v0.3.3](RELEASE-v0.3.3.md). Build from `main` to use the newer source versions listed below. The published checksums apply to the files attached to their release.

| Distribution | Source runtime on `main` | Latest unified release content |
|---|---|---|
| MacClient | `0.3.4-macclient`, build 3401 | `0.3.3-macclient-opt2`, macOS arm64 package |
| AndroidClient | `0.3.4-androidclient`, versionCode 13 | `0.3.3-androidclient-opt2`, Android APK |
| WinClient | `0.3.4-winclient-dev1` | `0.3.3-winclient-dev5`, Windows x64 installer |
| WebPrint | `0.3.4-web` | Static source in [Web/](../Web/), distributed separately |
| LinuxRelayServer | `0.3.3-linuxrelayserver` | `0.3.2-linuxrelayserver-opt1`, Relay source archive |

## Two browser interfaces

[WebPrint Bluetooth workspace](https://p2print.patronum.uk/) composes and previews output locally and sends it directly to a P2 using Web Bluetooth. [LinuxRelayServer](../Server/README.md) runs as a headless HTTP service and serves a note/drawing submission and tracking page at its root. MacClient or WinClient claims Relay jobs and sends them to the printer. Relay administration is available from a local terminal.

MacClient uses Settings → Language. AndroidClient opens Android’s app language settings after you disconnect the printer. WinClient uses Settings and about → Language and applies the choice on restart. These settings affect the interface and leave saved print content intact.

Select a language in the Relay footer or WebPrint preferences. Both support browser defaults, English, Simplified Chinese, Japanese and Swedish. Relay HTTP API v2, Local HTTP API v2 and raster1 schema 1 remain independent of distribution versions.

## Validation of the interface update

WebPrint and the Relay page were exercised in a local browser. MacClient built and passed isolated desktop and local API checks. AndroidClient built and passed emulator checks. The updated WinClient XAML build and Windows desktop layouts require a Windows host. The interface update used simulated printer states and did not produce physical test prints. Some advanced native screens retain Chinese strings.

[Build and packaging](ARCHITECTURE.md) · [Local tests](../tests/README.md) · [Maintenance status](PAUSED-BRANCHES.md)
