# AndroidClient design profile

AndroidClient uses ELT Forma Design System 1.0.2-fix1 on Android 13+ native Views.
The Graphite light and dark resources supply semantic colors. StudioDesign
maps them to controls, rounded sections and focus states. The white paper
surface represents the physical print output.

The compact workspace uses bottom navigation. Larger windows move the same
destinations to a labeled rail and place the editor beside the preview when
both panes fit. Settings provide system, light and dark appearance and open
Android's app-language settings. The shell and common workspace controls
have Simplified Chinese, English, Japanese and Swedish resources. Existing
advanced controls and diagnostics still contain Chinese text.

Appearance changes retain editor content while the activity is recreated.
The app disables appearance and language changes from its preferences while
it is connected to a printer or preparing a print.

Build and offline runtime checks are documented under [tests](../tests/README.md).
