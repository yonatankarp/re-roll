# Approvals: Installers: add NSIS and AppImage, or record that they are dropped

What the agent asked to do that needed a human, and the answer.

| Time | Tool | Request | Answer |
|---|---|---|---|
| 2026-12-21 09:30:08 UTC | AskUserQuestion | `Issue #294: the Kotlin desktop app ships DMG, MSI, DEB and RPM. The old Tauri app also made a Windows NSIS .exe and a Linux AppImage. Compose's packager can't make NSIS (its .exe installer is WiX-based, like the MSI), and AppImage needs an extra tool on top. Which installers do you want? / The issue` | answered ({"Issue #294: the Kotlin desktop app ships DMG, MSI, DEB and RPM. The old Tauri app also made a Windows NSIS .exe and a Linux AppImage. Compose's packager can't make NSIS (its .exe installer is WiX-based, like the MSI), and AppImage needs an extra tool on top. Which installers do you want?":"I think) |
| 2026-12-21 09:31:41 UTC | AskUserQuestion | `You said "JVM based images for all desktops". Which of these do you mean?` | answered ({"You said \\"JVM based images for all desktops\\". Which of these do you mean?":"I meant no native image build, just different JVM runtime"}) |
| 2026-12-21 09:36:50 UTC | AskUserQuestion | `So each desktop gets the same app plus the Java runtime for that OS, with no OS-specific installer formats. To pin it down: what happens to today's DMG, MSI, DEB and RPM?` | answered ({"So each desktop gets the same app plus the Java runtime for that OS, with no OS-specific installer formats. To pin it down: what happens to today's DMG, MSI, DEB and RPM?":"Replace them (Recommended)"}) |
| 2026-12-21 09:39:41 UTC | Glob | `Glob: */kotlin/reroll-app/desktop/build.gradle.kts` | approved |
| 2026-12-21 09:40:03 UTC | Glob | `Glob: **/reroll-app/desktop/build.gradle.kts` | approved |
| 2026-12-21 09:40:10 UTC | Read | `Read: /Users/yonatankarp-rudin/Projects/re-roll-dnd/integ/kotlin/reroll-app/desktop/build.gradle.kts` | approved |
| 2026-12-21 09:40:10 UTC | Glob | `Glob: .github/workflows/*.yml` | approved |
| 2026-12-21 09:40:20 UTC | AskUserQuestion | `This worktree is on main, which has no kotlin/ folder and no kotlin-release.yml. The Kotlin desktop build only exists on the Kotlin rewrite branch (seen in ~/Projects/re-roll-dnd/integ). Which branch should this change be built and merged on?` | answered ({"This worktree is on main, which has no kotlin/ folder and no kotlin-release.yml. The Kotlin desktop build only exists on the Kotlin rewrite branch (seen in ~/Projects/re-roll-dnd/integ). Which branch should this change be built and merged on?":"claude/kotlin-rewrite (Recommended)"}) |
| 2026-12-21 09:40:32 UTC | Read | `Read: /Users/yonatankarp-rudin/Projects/re-roll-dnd/integ/.github/workflows/kotlin-release.yml` | approved |
| 2026-12-21 09:40:34 UTC | Grep | `Grep: \\.dmg\|\\.msi\|\\.deb\|\\.rpm\|\\.zip\|\\.tar` | approved |
| 2026-12-21 09:40:41 UTC | Grep | `Grep: dmg\|msi\|deb\|rpm\|Platform\\.\|fun \|install` | approved |
| 2026-12-21 09:40:41 UTC | Read | `Read: /Users/yonatankarp-rudin/Projects/re-roll-dnd/integ/.github/scripts/latest-json.sh` | approved |
| 2026-12-21 09:40:48 UTC | AskUserQuestion | `The Kotlin game has an in-app updater: it reads latest.json from the newest release and runs the DMG/MSI/DEB/RPM after checking its hash. If the release ships only portable archives (zip/tar.gz), what should the updater do?` | answered ({"The Kotlin game has an in-app updater: it reads latest.json from the newest release and runs the DMG/MSI/DEB/RPM after checking its hash. If the release ships only portable archives (zip/tar.gz), what should the updater do?":"Notify and open page (Recommended)"}) |
| 2026-12-21 09:41:34 UTC | Grep | `Grep: ProcessBuilder\|msiexec\|hdiutil\|pkexec\|Desktop\\.getDesktop\|browse\\(\|fun install\|interface .*Computer\|class .*Computer` | approved |
| 2026-12-21 09:41:42 UTC | Grep | `Grep: ProcessBuilder\|msiexec\|hdiutil\|getDesktop\|interface \\w*Computer\|class \\w*Computer\|object \\w*Computer` | approved |
| 2026-12-21 09:41:45 UTC | Read | `Read: /Users/yonatankarp-rudin/Projects/re-roll-dnd/integ/kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt` | approved |
| 2026-12-21 09:42:04 UTC | Grep | `Grep: ^(enum\|class\|interface\|data class\|fun\|sealed\|object)\|^\\s+(fun\|val) \|^\\s+[A-Z_]+\\(` | approved |
