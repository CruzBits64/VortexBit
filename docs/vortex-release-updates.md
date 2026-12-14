# BC Launcher update banner

The landscape dashboard checks the public repository’s GitHub Releases catalog. It only shows an update when the latest stable release has a newer Android build code and a matching APK. CI artifacts, draft releases and pre-releases do not count. About BC Launcher → What’s new → Check for updates runs a manual check and can reopen release details after the banner was dismissed.

## Publishing a compatible release

- Use the tag `build-<versionCode>` (for example, `build-121` for an APK with Android version code `121`). Use the code of the APK being published, not the version display name or commit number.
- Attach the APK to the published GitHub release using its matching build name:
  - Debug builds: `BC-Launcher-full.apk` or `BC-Launcher-no-runtime.apk`.
  - Public builds: `vortexbit-release-full.apk` or `vortexbit-release-noruntime.apk`.
- Use the same signing identity and application ID as the corresponding installed APK. A matching filename is only a channel indicator; Android validates signatures and package compatibility at install time.
- Add release notes to the release body and mark it as the latest stable release to advertise it. The app opens the release page in a browser; it does not auto-download or install APKs. Google Play builds are not offered these APK updates.
