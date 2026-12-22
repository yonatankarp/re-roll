# Spec: Installers: add NSIS and AppImage, or record that they are dropped

| | |
|---|---|
| Ticket | `t-mxx2q4vn-1a22` |
| State | approved |
| Versions | 1 |

## Spec

## Problem
The old Tauri app shipped every desktop installer, including a Windows NSIS `.exe` and a Linux AppImage. The Kotlin desktop release ships only DMG, MSI, DEB and RPM, so parity row H1 (issue #294) is still open. The owner has decided against OS-specific installer formats: each desktop gets the same JVM app with that OS's Java runtime bundled, as a plain archive. That replaces DMG, MSI, DEB and RPM and makes NSIS and AppImage unnecessary.

## Requirements
- R1. The Kotlin desktop release publishes one portable archive per desktop OS: macOS, Windows and Linux. Each archive holds the same app build plus a Java runtime for that OS, so the player doesn't need Java installed.
- R2. The archives cover the same OS and CPU-architecture combinations that the Kotlin release builds today. No platform that gets a DMG, MSI, DEB or RPM today may lose its download.
- R3. A player installs the game by unpacking the archive with the OS's built-in tools and starts it from the unpacked folder: an app bundle on macOS, an executable on Windows, a launcher on Linux. Nothing is installed system-wide and no admin rights are needed.
- R4. The Kotlin release stops producing DMG, MSI, DEB and RPM. It never produces NSIS or AppImage.
- R5. Each archive contains everything the installers contain today: the game, its bundled content and narration clips, and the licence notices. Nothing is lost by changing the packaging.
- R6. Saves, settings and other player data stay outside the unpacked folder, in the same place as today. Deleting the folder or replacing it with a newer version keeps them.
- R7. The release workflow builds every archive on its own OS and smoke-tests it there: unpack it, start the game from the unpacked folder, and confirm it starts with its bundled runtime. If any archive fails to build or start, the release fails instead of publishing a partial set.
- R8. Each archive's file name says the app, version, OS and architecture, so a player can pick the right one from the release page.
- R9. On macOS the unpacked app is signed and notarized to the same level as today's DMG, so the change adds no new Gatekeeper warning. If today's DMG is unsigned, the archive may be unsigned too.
- R10. The decision is recorded in GitHub issue #294: NSIS and AppImage are dropped, and all desktop installers are replaced by per-OS archives with a bundled Java runtime. The issue is then closed, which closes parity row H1. Audit notes go in GitHub issues, not in Markdown files in `books/`.
- R11. The U10b leftovers named in #294 (adventure manifests have no licence field, and the bundled narration clips are missing from the notices) move to their own GitHub issue, or to an existing open issue that owns them. #294 links to that issue.
- R12. The old TypeScript/Tauri release (`release.yml`) is not changed.

## Acceptance criteria
- AC1. Given a Kotlin release run, when it finishes, then its assets include exactly one archive per OS and architecture the release supported before (R2), and no `.dmg`, `.msi`, `.deb`, `.rpm`, NSIS `.exe` or `.AppImage`.
- AC2. Given a clean Windows machine without Java, when the player unpacks the Windows archive with Explorer and runs the executable in it, then the game starts.
- AC3. Given a clean macOS machine without Java, when the player unzips the macOS archive with Finder and opens the app, then the game starts with no Gatekeeper warning that today's DMG doesn't also show.
- AC4. Given a Linux machine without Java, on any distribution (not only DEB- or RPM-based ones), when the player extracts the Linux archive and runs its launcher, then the game starts.
- AC5. Given a game saved from an unpacked archive, when the player deletes the folder and unpacks a newer version, then the save is still there and loads.
- AC6. Given a release run where one OS's archive fails its start-up smoke test, then the run fails and publishes nothing.
- AC7. Given any archive, when unpacked, then it contains the licence notices and the same bundled content and narration clips as the previous installer for that OS.
- AC8. Issue #294 holds a comment recording the decision (R10) and a link to the issue that tracks the licence-field and narration-notice items, and #294 is closed.
- AC9. `release.yml` and all other TypeScript and Tauri files are unchanged.

## Non-goals
- No GraalVM or other native-image (AOT) build. The app stays on the JVM.
- No installers of any kind (NSIS, AppImage, DMG, MSI, DEB, RPM, PKG), no system-wide install, no Start-menu or desktop shortcuts, and no file associations.
- No auto-update.
- No mobile packaging.
- The licence field in adventure manifests and the narration entries in the notices are tracked in their own issue, not built here.
- No changes to the old Tauri app or its release.

## Open questions
None
