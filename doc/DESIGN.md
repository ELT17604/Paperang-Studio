# Paperang Studio design profile

Paperang Studio uses the ELT Forma Design System 1.0.2 with Graphite light and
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
| WinLite | A compact native settings and administration interface with Windows high-contrast colors. |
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
