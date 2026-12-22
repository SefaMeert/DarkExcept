# TODO

- [x] Build and verify the updated UI, release tooling, and tests locally.
- [x] Verify on-device: root permission, compatibility detection, master switch, exclusions, and reboot persistence.
- [x] Review the status card, spacing, fixed master surface, package name wrapping, and reduced launcher crescent.
- [x] Review large font sizes, landscape, light/dark themes, localization, and system insets.
- [ ] Strengthen ROM compatibility detection if reliable framework evidence can be found.
- [ ] Evaluate Material 3 Expressive components when upgrading dependencies.
- [ ] Evaluate multi-user settings support.
- [x] Publish the first APK release after on-device acceptance.
- [x] Device-verify the Shizuku test build: permission flow, UserService UID 2000,
      read/write verification, connection loss, and coexistence with the stable app.
- [x] Integrate Shizuku permanently and add the Home and Apps screens.
- [x] Device acceptance of 1.1.0-dev Build 9: light/dark theme, large fonts, privilege
      card states, and the four Home cards.
- [x] Device review of 1.1.0-dev Build 10; not visually accepted.
- [x] Device acceptance of 1.1.0-dev Build 11.
- [x] Device acceptance of the 1.1.0-dev Build 12 interface design.
- [x] Device acceptance of 1.1.0-dev Build 13.
- [ ] Device acceptance of 1.1.0-dev Build 14 (not explicitly accepted).
- [ ] Device acceptance of 1.1.0-dev Build 15 (not assumed accepted).
- [ ] Device acceptance of 1.1.0-dev Build 16 (not accepted; superseded by Build 17).
- [x] Device acceptance of 1.1.0-dev Build 17: no repeated compatibility writes on a
      second cold start, plus the Build 16 launcher-visibility filter.
      Verified with ADB logcat and the persistent XML records.
- [ ] Verify Android 17 behavior on a real device when one is available.
- [ ] Device verification of exclusion persistence and preservation of other entries
      through the interface.
- [x] Prepare the 1.1.0 release: approved README, CHANGELOG, and release notes; final
      signed APK `dist/DarkExcept-1.1.0.apk`
      (`ABCDF5F321DA950B9AD1916451FC4276ACDAFD6706F03D96E9199AD72972629B`).
- [x] Final device acceptance of the 1.1.0 APK.
- [x] Publish 1.1.0 after approval: release sources committed and pushed, tag `v1.1.0`,
      and the GitHub Release with the verified APK.
