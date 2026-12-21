# Approvals: Installers: add NSIS and AppImage, or record that they are dropped

What the agent asked to do that needed a human, and the answer.

| Time | Tool | Request | Answer |
|---|---|---|---|
| 2026-12-21 09:30:08 UTC | AskUserQuestion | `Issue #294: the Kotlin desktop app ships DMG, MSI, DEB and RPM. The old Tauri app also made a Windows NSIS .exe and a Linux AppImage. Compose's packager can't make NSIS (its .exe installer is WiX-based, like the MSI), and AppImage needs an extra tool on top. Which installers do you want? / The issue` | answered ({"Issue #294: the Kotlin desktop app ships DMG, MSI, DEB and RPM. The old Tauri app also made a Windows NSIS .exe and a Linux AppImage. Compose's packager can't make NSIS (its .exe installer is WiX-based, like the MSI), and AppImage needs an extra tool on top. Which installers do you want?":"I think) |
| 2026-12-21 09:31:41 UTC | AskUserQuestion | `You said "JVM based images for all desktops". Which of these do you mean?` | answered ({"You said \\"JVM based images for all desktops\\". Which of these do you mean?":"I meant no native image build, just different JVM runtime"}) |
| 2026-12-21 09:36:50 UTC | AskUserQuestion | `So each desktop gets the same app plus the Java runtime for that OS, with no OS-specific installer formats. To pin it down: what happens to today's DMG, MSI, DEB and RPM?` | answered ({"So each desktop gets the same app plus the Java runtime for that OS, with no OS-specific installer formats. To pin it down: what happens to today's DMG, MSI, DEB and RPM?":"Replace them (Recommended)"}) |
