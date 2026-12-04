# AndroidClient EFDS design profile — work in progress

Baseline: ELT Forma Design System 1.0.2, 2026-12-03. Platform: Android 13+ native Views.
Minimal shell, lightweight implementation, A/B default with C for composition and printer parameters.
Graphite paired neutral foundation and independent blue accent. Native theme resources are the color source;
StudioDesign maps semantic roles to resources, action variants and focus/disabled feedback.
White paper and dark ink are physical print content; do not invert raster output. The tray and non-print
surfaces follow the application theme. No added dependencies or font assets.
Compact bottom navigation; wide windows use a labeled rail. Core destinations and workspace objects stay unchanged.

This branch is a **partial implementation**, not an opt3 release or certification.
Remaining gates: manual System/Light/Dark preference without losing in-flight print/draft,
four-language resources and translated dynamic messages, adaptive text and navigation/icon review,
all modal/form states, custom-canvas accessibility, real screenshots and color contrast,
Android SDK build, existing runtime and printer regression checks.
No release version or Android versionCode is incremented until the full implementation is ready.
