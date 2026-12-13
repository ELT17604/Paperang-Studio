# Paperang Studio design profile

Paperang Studio uses the ELT Forma Design System 1.0.2-fix1 with Graphite light and
dark palettes. Existing product icons identify the app. Text and controls use
platform fonts, with editorial headings where the platform supports them.
Printing and engineering screens use compact layouts with tabular or monospace
values where appropriate.

| Interface | Layout |
| --- | --- |
| WebPrint | Editor and paper preview align horizontally on wide screens and stack on narrow screens. |
| MacClient | A native collapsible sidebar opens to the print workspace. The editor and preview share a split view. |
| AndroidClient | Bottom navigation on phones, a labeled rail at larger widths and a split editor when both panels fit. |
| WinClient | A Windows navigation pane and an editing workbench with a separate paper surface. |
| Relay page | A narrow reading and composition surface with a separate delivery status area. |

Use an opaque white paper surface for actual print pixels in both appearances.
Use platform dialogs and focus behavior. Respect platform reduced-motion and
high-contrast settings. Show version information in About or the footer.
WebPrint keeps its optional alternate palette as Cool Slate.

## Graphite colors

The paired semantic roles live in the Android resource files
[`values/efds_colors.xml`](../Android/res/values/efds_colors.xml) and
[`values-night/efds_colors.xml`](../Android/res/values-night/efds_colors.xml).
Run `python3 scripts/sync-design-colors.py` to update the mapped Web, Swift and
Windows declarations. Use `--check` to check the mappings and contrast for
common text, control and paper pairs.

See the [WebPrint profile](../Web/DESIGN.md), [AndroidClient
profile](../Android/DESIGN.md) and [local test guide](../tests/README.md).

## Identity and distribution

<img src="../assets/forma.svg" width="40" alt="Forma">

[EFDS 1.0.2-fix1](https://github.com/ELT17604/EFDS/tree/b1e5e10ed0d7ad0251e304f4d879512ff69c73ea5eedae0429a94f82ba4ce0f6) is a review candidate. The [Forma icon](https://github.com/ELT17604/EFDS/tree/b1e5e10ed0d7ad0251e304f4d879512ff69c73ea5eedae0429a94f82ba4ce0f6/assets/brand) credits the design system. It never replaces the printer icon on a launcher.

Use the [square artwork](../assets/logo.svg) in navigation and the [horizontal signature](../assets/paperang-studio.svg) in project introductions. Run `python3 scripts/sync-brand.py` after editing the SVG artwork or regenerating AppIcon.png. Add `--check` to verify the standalone copies. The Mac and Windows packages use ICNS and ICO from `scripts/make-icons.py`.

## Review coverage

| Surface | Checked paths | Remaining checks |
|---|---|---|
| MacClient | Workspace, layout, printer, history, terminal, API, Relay, engineering and settings in both appearances | System dialogs, VoiceOver and physical print |
| AndroidClient | Text, images, layouts, drawing, printer, history, assets and settings on an emulator | TalkBack and physical device |
| WinClient | Navigation, theme resources and source for workspace, printer, archive, templates, engineering, access management, Relay, local API and terminal | Windows XAML build and desktop interaction |
| WebPrint | Editors, preview, import recovery, preferences and simulated Bluetooth | Physical P2 |
| Relay | Text, drawing, identity, recent IDs, tracking and delivery errors | Real receiver and physical output |

The Relay page follows browser preferences and offers four languages in its footer. Parts of the native clients remain Chinese. This review does not establish full EFDS compliance. See [maintenance status](PAUSED-BRANCHES.md) for archived components.
