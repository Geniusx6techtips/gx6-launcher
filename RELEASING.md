# Releasing Aura GX6

Created by **GeniusX6 (Adhip Pandey)**. Free and unlimited, MIT.

1. Bump `VERSION` in `MainActivity.kt`, `VERSION_NAME`/`VERSION_CODE`
   in `build-apk.sh` and `app/build.gradle.kts`, and the what's-new
   text. Add a `CHANGELOG.md` entry and an F-Droid changelog
   (`fdroid-metadata/com.geniusx6.gx6launcher/en-US/changelogs/<code>.txt`).
2. Run `./run-tests.sh` — all tests must pass.
3. Run `./build-apk.sh`. With the private release keystore present in
   `release-keystore/` (gitignored — see `SIGNING.md`) it produces the
   release-signed APK; without it, only a debug APK.
4. Copy the release APK to `GX6-Launcher-v<version>.apk`, update
   `SHA256SUMS.txt`, and verify with `apksigner verify --print-certs`.
5. Tag `v<version>` and publish a GitHub Release on
   `Geniusx6techtips/gx6-launcher` with the APK + `SHA256SUMS.txt`
   attached. The in-app updater reads
   `GET /repos/Geniusx6techtips/gx6-launcher/releases/latest` and picks
   the `GX6-Launcher-v*.apk` asset — keep that naming (display name is
   Aura GX6; repo/package/asset naming deliberately unchanged).
6. Update the GX6 F-Droid repo with the new APK + metadata.
