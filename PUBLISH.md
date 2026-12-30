# Publish checklist — Aura GX6 (staged, not yet published)

Created by **GeniusX6 (Adhip Pandey)**. Nothing here has been pushed;
repo creation is Adhip's call, one push while he watches.

1. Create public repo `Geniusx6techtips/gx6-launcher` (MIT, description:
   "Aura GX6 — premium look for any cheap Android phone, free. Home
   screen by GeniusX6 (Adhip Pandey). Free and unlimited.").
2. Confirm `.gitignore` covers `release-keystore/`, `*.keystore`,
   `keystore.properties`, build output and APKs. Confirm no secrets,
   personal data or MedJobs content is in the tree.
3. First push of this folder (excluding gitignored paths). Verify the
   README renders and the icon shows.
4. Create release `v1.0` with `GX6-Launcher-v1.0.apk` +
   `SHA256SUMS.txt` attached and the CHANGELOG 1.0 notes as the body.
   Asset naming matters: the in-app updater picks `GX6-Launcher-v*.apk`.
   Repo stays `gx6-launcher` (not `aura-gx6`), package
   `com.geniusx6.gx6launcher` and signer unchanged — display name only.
5. Add the app to the GX6 F-Droid repo using `fdroid-metadata/`
   (metadata yml + en-US texts + icon + changelogs/1.txt).
6. Pin the repo on the GitHub profile alongside the other GX6 apps.
