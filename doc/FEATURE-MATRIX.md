# Feature matrix · 0.3.x

[简体中文](FEATURE-MATRIX.zh-CN.md) · [Versioning](VERSIONING.md) · [Version registry](../VERSIONS.json)

The distributions share the `0.3.x` compatibility baseline. See [current source and downloads](CURRENT.md) for runtime versions and packaged artifacts.

## Implemented features

A dash indicates that the distribution does not provide the feature.

| Feature | MacClient | WinClient | AndroidClient | LinuxRelayServer | WebPrint |
|---|---|---|---|---| --- |
| Direct P2 transport | BLE | USB first, BLE fallback or BLE-only | BLE | — | Web Bluetooth GATT |
| Local workspace | Text/image, styled layers, QR | Text/image, editable layers, QR, live scan | Text/image, styled layers, QR, touch drawing | — | Text, images, layers, drawing |
| Browser submissions and tracking | — | — | — | Service root page for text and drawing | — |
| Files and presets | RAW/raster1, PNG/RAW, schema 1 presets | RAW/raster1, PNG/RAW/JSON, Mac/Android presets | RAW/raster1, PNG/RAW/JSON, schema 1 presets | raster1 task payload | raster1 JSON, native preset import |
| Paper controls | Density, copies, feed | Density, copies, feed, cancellation | Density, copies, feed, trailing-blank trim | — | Four margins, trailing trim, density, copies, feed and write pacing |
| History/reuse | Local and Relay | Opt-in local materials/history and Relay administration | Editable history/materials | Persistent task history/export | — |
| Relay API v2 | Receiver/owner management | Receiver/owner management | — | Queue/access/admin | — |
| Local API v2 | Loopback API | Principal operations; documented platform differences | — | — | — |
| Background/terminal | Tray receiver, paper terminal | Tray receiver, [paper terminal (ConPTY)](TERMINAL.md), sign-in startup | — | systemd, terminal administration | — |

Relay roles, task ownership and report recovery follow the [v2 API contract](API-v2-032.md). The [local raster generation Skill](../Skills/paperang-local-raster/SKILL.md) generates files for manual import. ChatGPT MCP/GPT Actions, RelaySkill and LocalBLESkill are paused in the current source tree. The [v0.3.2 release record](RELEASE-v0.3.2.md) covers the historical RelaySkill distribution.

For additional topics and historical status, see the [documentation index](README.md) and [paused branches](PAUSED-BRANCHES.md).
