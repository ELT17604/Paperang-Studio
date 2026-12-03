# WebPrint design profile

Foundation: ELT Group Global UI Design System v1.0.0 (2026-12-03).
Scope: WebPrint only. Minimal framework, warm editorial working surface,
existing Paperang Studio SVG identity, native browser controls and outlined
SVG icons. CSS semantic tokens are maintained in style.css; aero.css only
overrides color roles. No additional dependencies or external fonts.

- Default: System appearance and browser language; manual preferences persist.
- Locales: zh-CN, en, ja, sv; unsupported locales fall back to English.
- Desktop: editor and paper preview side by side; narrow screens stack them.
- Preview remains white to represent the physical monochrome paper, even in dark mode.
- Existing Aero preference remains available as a cool, non-glass palette.
- Bluetooth, raster, QR and print contracts remain unchanged. The existing
  v0.3.3-web compatibility identifier is retained; this is a UI-only source revision.
- The release-wide version registry and non-Web applications are not modified.

Verification: existing Web unit tests cover raster and BLE transport; a visual
browser run and a physical P2 print are required to complete end-to-end acceptance.
