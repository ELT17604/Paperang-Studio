# WebPrint design profile

WebPrint uses ELT Forma Design System 1.0.2-fix1 and the existing Paperang Studio
identity. The workspace uses Graphite, with Cool Slate as an optional palette.
System appearance and browser language are the defaults. Preferences persist,
including the settings saved by earlier WebPrint versions.

- Languages are Simplified Chinese, English, Japanese and Swedish.
- Editor and preview align side by side on desktop and stack on narrow screens.
- The print preview uses white paper in both appearances.
- Keyboard focus, reduced motion, forced colors and high contrast use browser
  and operating-system preferences.
- Graphite roles live in `style.css`. `aero.css` maps the existing alternate
  palette preference to Cool Slate.

The editor stays mounted during appearance changes. Browser locale selection and Bluetooth errors share the catalog in `i18n.js`.

Local browser verification covers the offline workspace. The BLE suite uses a
simulated P2; a physical printer is needed to verify paper output.
