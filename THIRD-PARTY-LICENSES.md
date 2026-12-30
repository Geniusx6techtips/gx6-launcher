# Third-party licences — Aura GX6

Created by **GeniusX6 (Adhip Pandey)**. Aura GX6 itself is MIT
(see `LICENSE`).

- **Kotlin standard library** — Apache License 2.0. Bundled into the
  APK by the Kotlin compiler. https://www.apache.org/licenses/LICENSE-2.0
- **Android SDK / platform APIs** — used at compile time (`android.jar`
  stubs) and provided by the phone at runtime; not redistributed.

Nothing else is bundled: no third-party app libraries, no AndroidX, no
icon packs, no fonts, no stock artwork, no analytics or ad SDKs. The
launcher icon and all in-app artwork are original, code-drawn by
`tools/generate_icon.py`. App icons shown on the home screen belong to
their respective apps and are loaded from the user's own phone at
runtime; they are not part of this project.
