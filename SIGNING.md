# Signing — Aura GX6

Created by **GeniusX6 (Adhip Pandey)**.

The release keystore lives in `release-keystore/` and is **gitignored —
never commit it, never share it, never print its password**.

- `release-keystore/gx6-launcher-release.keystore`
- `release-keystore/keystore.properties` (`keystore_password`,
  `key_alias`, `key_password`)

**Back this folder up offline in two places.** If the key is lost,
existing installs can never be updated in place — users would have to
uninstall and reinstall, losing their layout backup unless exported.
`build-apk.sh` reads the password from the properties file and never
prints it.
