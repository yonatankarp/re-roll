package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.output.ThisMachine
import com.yonatankarp.reroll.kernel.version.Version
import java.nio.file.Files
import java.nio.file.Path

/**
 * The computer the game runs on, [version] installed: what it installs, told by the [system]'s name, its [processor]
 * and, on Linux, whether it installs DEBs ([debian]); an installer handed over is written to a folder of its own and
 * opened the system's own way, by [start]: a Mac mounts the DMG, Windows runs the MSI, Linux opens the package in its
 * software installer, each asking the player before it changes anything.
 */
class ThisComputer(
    override val version: Version,
    system: String = System.getProperty("os.name"),
    processor: String = System.getProperty("os.arch"),
    debian: Boolean = Files.isExecutable(Path.of("/usr/bin/dpkg")),
    private val start: (List<String>) -> Unit = { ProcessBuilder(it).start() },
) : ThisMachine {
    override val platform: Platform? = platformOf(system, processor, debian)

    override fun handOver(installer: Installer, bytes: ByteArray): Result<Unit> = runCatching {
        val file = Files.createTempDirectory("re-roll-update").resolve("Re-roll-$version-update.${installer.platform.format}")
        Files.write(file, bytes)
        start(installer.platform.opening(file.toString()))
    }
}

/** What a computer installs, by the [system]'s name and its [processor] as the JVM names them; none it has no installer for. */
internal fun platformOf(system: String, processor: String, debian: Boolean): Platform? {
    val x64 = processor in X64
    return when {
        system.startsWith("Mac") -> when {
            processor == ARM64 -> Platform.MAC_ARM64
            x64 -> Platform.MAC_X64
            else -> null
        }
        system.startsWith("Windows") -> Platform.WINDOWS_X64.takeIf { x64 }
        system.startsWith("Linux") -> (if (debian) Platform.LINUX_X64_DEB else Platform.LINUX_X64_RPM).takeIf { x64 }
        else -> null
    }
}

private val Platform.format: String
    get() = when (this) {
        Platform.MAC_ARM64, Platform.MAC_X64 -> "dmg"
        Platform.WINDOWS_X64 -> "msi"
        Platform.LINUX_X64_DEB -> "deb"
        Platform.LINUX_X64_RPM -> "rpm"
    }

private fun Platform.opening(file: String): List<String> = when (this) {
    Platform.MAC_ARM64, Platform.MAC_X64 -> listOf("open", file)
    Platform.WINDOWS_X64 -> listOf("msiexec", "/i", file)
    Platform.LINUX_X64_DEB, Platform.LINUX_X64_RPM -> listOf("xdg-open", file)
}

private const val ARM64 = "aarch64"
private val X64 = setOf("amd64", "x86_64")
