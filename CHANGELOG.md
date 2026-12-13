# Changelog

## Current source · EFDS 1.0.2-fix1

- Localize MacClient editing and diagnostics, AndroidClient layout and Bluetooth feedback, and WinClient navigation and workspace controls. Fix WebPrint drawing labels and Relay error messages.
- Add four-language Relay submissions and tracking, localize WebPrint printer errors and preserve the editor when switching appearance.
- Adopt the EFDS 1.0.2-fix1 Graphite palette across the Web, MacClient, AndroidClient, Windows and Relay interfaces.
- Add native MacClient and AndroidClient appearance settings and reorganize workspace, preview and About surfaces.
- The Relay runtime increments from `0.3.2-linuxrelayserver-opt1` to `0.3.3-linuxrelayserver` for changes to its bundled submission page. The standalone clients in this update use the 0.3.4 patch. See [source and packaged versions](doc/CURRENT.md).

## v0.3.3-web

Add the [static browser workspace](doc/WEB.md) for local composition, monochrome preview and direct P2 printing through Web Bluetooth. The Web distribution can be hosted from `Web/` on Cloudflare Pages.

## v0.3.3 · Unified product release

- Publish MacClient opt2, AndroidClient opt2, the supplied WinClient dev5 x64 installer and the current Relay source snapshot under one product tag.
- Standardize asset names and SHA-256 checksums; document actual component versions and platform validation in [release notes](doc/RELEASE-v0.3.3.md). Relay retains runtime 0.3.2-linuxrelayserver-opt1.

## 2026-11-21 · WinClient and repository consolidation

- Make WinClient the active Windows desktop target; pause WinLite feature development and retain its historical source/guide.
- Add the editing-first WinUI workspace, live selectable Bluetooth discovery, explicit connection states, Mac/Android JSON import, native templates/management, local API, ConPTY and independent installer.
- Share Windows transports/rendering/storage through `Paperang.Windows`; exclude desktop fixtures from production publishing and verify both the isolated test app and production startup.
- Align default timing with Android, zero page margins/full 576-dot width and 160-line normal final feed. Preserve saved explicit preferences and terminal zero-feed batches.
- Refresh bilingual guides, architecture, version/feature registries, documentation links, wiki catalog, screenshots and validation boundaries. No GitHub binary release is created by this source update.

## opt1

- **MacClient:** adjustable sidebar, smaller minimum window and Command–1 through Command–3 workspace shortcuts.
- **AndroidClient:** centered workspace on wide screens and accessible preview status.
- **WinLite:** smaller scrollable settings window, named inputs, explicit tab order and system text colors.
- **LinuxRelayServer:** skip link, connection announcements, keyboard focus and larger mobile controls.

## v0.3.3

- **MacClient:** searchable system fonts, configurable QR codes, freeform layout and RAW/raster1 import.
- **WinLite:** USB-first connection, BLE fallback and persistent transport selection.
- **AndroidClient:** touch layout, full-screen drawing, millimeter rulers, saved assets, raster1 export and editable print history.

## v0.3.2

- Standardize local and Relay HTTP APIs on v2.
- Add data-preserving server upgrades, SQLite backups and program rollback. [Release notes](doc/RELEASE-v0.3.2.md)

## v0.3.1-winlite-opt2 — 2026-11-10

- 设置窗口重新读取磁盘配置；空连接草稿不再遮盖已保存的服务器与私钥路径，新增“重新读取已保存的连接”。读取失败阻止默认配置覆盖原文件。
- 配置原子替换时保留 `.previous` 加密备份；不自动生成、替换或配对私钥。
- 修复所有者登录仍受 4 秒 HTTP 超时限制，以及超时被吞掉导致界面停留“正在登录”；复用已验证会话，避免重复鉴权。
- 管理中心新增独立“登录 / 重新登录”，登录工具栏分行避免挤出窗口；自动登录失败可重试，缺少文件和权限失败给出提示。

## `v0.3.1-<distribution>-opt1` — 2026-11-09

- Remove unused Mac management state/cache, unreachable retired relay handlers and redundant preference writes; move regression sources outside the shipping tree.
- Group Mac remote printing into tasks/connection/style/management; fix preview/active-job refresh and improve responsive web identity/status UI.
- Support optN update tags; restore macOS CJK font discovery in RelaySkill. Preserve authentication and no-replay boundaries.

## Unreleased · ChatGPT sender integration (experimental)

- Add loopback MCP sender adapter and optional GPT Actions OpenAPI schema targeting existing Relay API v2.
- Support explicitly authorized text and pre-rendered raster1, server-side A/B identity verification, B own-status and UUID idempotency; never retry ambiguous POST.

## v0.3.1-macclient-fix3 — 2026-11-09

- Native macOS build restored; paired owner-file execution, renewable RSA-PSS proof, stable recovery identity and legacy M compatibility.
- Native paginated C management, private history/raster details, scoped quotas, safe owner creation and streamed JSONL export.
- Autosaved settings/drafts, credential-free configuration export, optional startup/printer reconnect and immutable active-job layout. Known sent results survive disconnects without replay.

## v0.3.1-macclient-fix2 — 2026-11-09

- macOS 应用菜单和托盘加入手动检查 GitHub 更新，只比较最近 100 条中的正式 MacClient 标签，发现新版后打开下载页面。无发行版、网络失败均提示；不自动安装。

## v0.3.1-winlite-fix3 / linuxrelayserver-fix1 / macclient-fix1 — 2026-11-09

- Windows 标准按用户安装包，内置 .NET、系统卸载入口和可选数据清除，托盘手动检查 GitHub 正式 WinLite 发行版。
- 自定义口令移除长度/复杂度规则，留空自动生成；保留传输边界和登录限流。
- C 管理匿名/注册默认及单身份的小时任务数、内容量和单次大小限额；SQLite 持久化与原子计数，轮换不清零。网页、WinLite 界面及 Swift 管理源代码同步。

## v0.3.1-winlite-fix2 — 2026-11-09

Autosave all settings, including the paired owner-file path, startup preferences, remembered printer and reconnect options. Encrypt unfinished connection drafts separately from active recovery settings. Remember settings/management tabs, page size, revoked-row visibility and identity filters. Add versioned JSON configuration export with templates and UI preferences; raw credentials, private-key contents, sessions and pending tasks are excluded. Valid settings are restored on startup; live connection changes still use Save and Connect.

## v0.3.1-winlite-fix1 — 2026-11-09

Redesign the native management center with category navigation, contextual actions, readable tables, 25/50/100-row pages, previous/next navigation and optional hiding of revoked credentials/identities. Credential creation uses a dedicated form and server-generated IDs; existing identities are selected rather than typed. Key generation requires an unlocked owner and writes the registered ID automatically, without placeholder JSON. Add backwards-compatible relay pagination/filtering and content-free C history summaries with selected-record details. Legacy relays remain usable through bounded client paging.

## v0.3.1 — 2026-11-08

Fix anonymous own-job progress without content disclosure; restore IP/UA to active render payloads; default WinLite to paired owner private-key authentication and renewable sessions. Merge verified Linux security corrections and add safe owner cutover tooling.

## v0.3.0 — 2026-11-08

## v0.2.3-relayskill — 2026-11-08 (independent skill distribution)

- Add `Skills/paperang-relay-print` as a peer distribution: native text and print-ready raster1 submission, CJK typography, image transforms/dithering, previews and bounded receipt tracking.
- Reuse relay HTTP v1 with explicit Content-Length, capability/quota preflight, explicit intended copies and exclusive attempt records; never automatically replay ambiguous submissions.
- Keep submit credentials separate from device keys and document density/feed/template as receiver-local controls. No client/server protocol or runtime changes are needed.

## v0.2.3-winlite-fix1 — 2026-11-08 (Windows client)

- Keep the tray label fixed at “开启自动打印”; indicate state with its check mark only. Add live status in settings and save/connect on the Connection tab.
- Autosave the selected template/style and print options, flush on close, and restore them at launch without changing active-job layout snapshots.
- Enable continuous recovery by default: after five retries, wait 60 seconds, try another five times and repeat until successful. Disconnect/quit cancels waiting immediately; optional opt-out retains the original stop behavior.
- Repair enabled startup paths after upgrades, suppress settings on repeated background launch, serialize atomic local writes and coalesce UI refreshes.
- Add distribution version naming, the release registry and the cross-platform feature implementation matrix; preserve Mac/server runtime versions as documented legacy aliases.

## 0.2.3-win_lite — 2026-11-06 (Windows client)

- Add native Windows tray-only relay reception, settings, encrypted credentials and pending-result recovery, optional sign-in startup and remembered-printer reconnection. The existing macOS defaults, server and webpage are unchanged.
- Add the macOS-compatible v1 block-template editor with four presets, drag/reorder, paper selection, margins/gaps, variables, JSON import/export and shared drawing/text composition.
- Fix actual P2 discovery on the tested Windows stack by enumerating all GATT services before selecting FF00; filtered discovery incorrectly returned no entries. Preserve FF03 credits, key-zero CRC, media checks and density readback.
- Verify complete Chinese paper output with user confirmation, 150-row feed, two reconnect cycles, 39 automated checks and original-relay integration. Keep build output and credentials outside published source; document adapter/firmware and font-rendering limits.

## 0.2.3-fix1 — 2026-11-04

- Fix remote task previews being invalidated by unstable template serialization; fetch full task content on demand and show loading/errors.
- Client-only release; relay server, webpage and SDK remain at their existing versions.

- Fix raster jobs bypassing custom layouts: Body blocks now compose image/caption alongside existing metadata blocks; editor and print share the same parts. Preserve legacy text rendering and template JSON.

## 0.2.3 — 2026-11-04

- Menu bar mode retains Bluetooth/network, authorizes network jobs, pauses unrelated work and restores prior settings.
- Synchronize app, web, server, SDK and current documentation to v0.2.3.

- Invalidate stale lookups on submission; preserve the last accepted/sending stage for unknown jobs.
- Add versioned raster1 drawing jobs, touch canvas, capability negotiation, row quotas, private full-content fetch and native previews.
- [Content API and limits](doc/RICH-MEDIA.md).

## 0.2.2 — 2026-11-04

- Authenticated 2-second heartbeat, fresh/stale status, five retries followed by disconnect and alert.
- Server-backed task feedback and explicit manual paper confirmation.
- Native administrator key creation, rename, revoke and deletion.
- Faster flow-controlled defaults: 10 ms BLE writes and 0 ms image-frame pause.
- Full status/API details in [remote printing](doc/REMOTE-PRINTING.md).

[English](CHANGELOG.md) · [简体中文](doc/CHANGELOG.zh-CN.md)

### Remote-printing features included in 0.2.2

- Dedicated macOS temporary-relay folder, Python3.10+ discovery, executable Finder launcher, and complete server parameter tables.

- Active/recent remote task list, full details, status/search filters,40-hex internal IDs and separately unique12-hex optional printable IDs, with migration of existing tasks.
- Saved default automatic-print preference and graphical block-layout editor with live composition, presets, drag/reorder, and JSON import/export.
- Persistent systemd installation and temporary foreground relay mode with Ctrl-C/SIGHUP cleanup.
- Bluetooth scan timer cancellation, live/cache distinction, discovery counters and per-app central-manager recovery.

- Ubuntu relay installer with configurable port/address/quotas, local/offline generation of revocable role-based keys, SQLite hourly IP limits, and a metadata-disclosing submission website.
- Native remote-print inbox with telemetry, manual/automatic handling, four local styles, selectable metadata fields, and uncertain-outcome protection.

- English README and default documentation, with Chinese translations and reciprocal links under `doc/`.
- Updated build/startup instructions and removed the known-limitations section from the project landing pages.

## 0.2.1 — 2026-11-04

- Single global paper-use switch in the sidebar; footer version/copyright and File → About with English project statements and contact email.
- CC BY-NC-SA 4.0 license and attribution NOTICE.
- Paperang candidate filtering with Show all Bluetooth devices.
- Newest-first engineering logs with chronological export.
- Real controlling PTY, interactive zsh/control keys, batched paper output, private input, and output guards.
- Local HTTP v1 API with Bearer/Origin checks, offline rendering, jobs/feed, and client examples.
- Reusable Swift libraries, OpenAPI, protocol reference, and acquisition records.
- ESP32 extended-command research distinguished from real hardware results.
- Original logo, ICNS/ICO assets, clean source layout, and external development archive.

## 0.2

Native print workspace, image preview/rendering, presets, and tasks. The user physically confirmed image direction/completeness and 150-line final feed.

## 0.1

Verified legacy P2 BLE handshake, read-only fields, raw raster printing, feed, and engineering tools.

Linux Relay v0.3.0: enforce session-only cookies and browser owner-proof cookies; retire v1 before authentication; bound job history to state transitions; validate Ubuntu migration, cold restart and public HTTPS. Native receiver/paper/extended soak remain pending.

Linux opt1: add a sudo-only curses administration console and a pinned fresh-reset installer preserving one Windows owner key. No management HTTP listener or permanent console credential. Reset deletes old users/jobs/logs/backups after successful checks.

Local console: add service configuration editing with safe apply and rollback, existing-identity credential creation and direct identity quotas. Console-only updates preserve all live data and credentials.
