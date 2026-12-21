package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.application.port.output.ThisMachine
import com.yonatankarp.reroll.kernel.version.Version
import java.io.IOException
import java.lang.ProcessBuilder.Redirect
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

/**
 * The computer the game runs on, [version] installed: what it installs, told by the [system]'s name, its [processor]
 * and, on Linux, whether it installs DEBs ([debian]); an installer handed over is written to a new folder only the
 * player can read, under [temp], and opened the system's own way, by [start]: a Mac mounts the DMG, Windows runs the
 * MSI, Linux opens the package in its software installer, each asking the player before it changes anything. An
 * installer whose opening fails, or answers that it failed, is deleted; one handed over stays until [sweep], at the
 * next launch, since its installer may still be reading it while the game closes.
 */
class ThisComputer(
    override val version: Version,
    system: String = System.getProperty("os.name"),
    processor: String = System.getProperty("os.arch"),
    debian: Boolean = Files.isExecutable(Path.of("/usr/bin/dpkg")),
    private val temp: Path = Path.of(System.getProperty("java.io.tmpdir")),
    private val start: (List<String>) -> Int? = ::opened,
) : ThisMachine {
    override val platform: Platform? = platformOf(system, processor, debian)

    override fun handOver(update: Update, bytes: ByteArray): Result<Unit> = runCatching {
        val platform = update.installer.platform
        val held = Files.createTempDirectory(temp, LEFT_FOR_THE_INSTALLER)
        val file = held.resolve("Re-roll-${update.version}-update.${platform.format}")
        try {
            Files.write(file, bytes)
            val command = platform.opening(file.toString())
            val answered = start(command)
            if (answered != null && answered != 0) throw IOException("${command.first()} answered $answered")
        } catch (failed: Exception) {
            Files.deleteIfExists(file)
            Files.deleteIfExists(held)
            throw failed
        }
    }

    /**
     * Deletes the installers earlier launches handed over, whose installers ran while the game was closed; one the
     * system still holds is left for the next launch, and a folder for them that cannot be read leaves them all, so the
     * game still starts.
     */
    fun sweep() {
        val left = runCatching {
            Files.list(temp).use { entries -> entries.filter { it.fileName.toString().startsWith(LEFT_FOR_THE_INSTALLER) }.toList() }
        }.getOrDefault(emptyList())
        left.forEach { held ->
            val _ = runCatching { Files.walk(held).use { it.sorted(Comparator.reverseOrder()).toList() }.forEach(Files::delete) }
        }
    }
}

// The system's opener started: its answer if it ends within a few seconds, as a Mac's open and Linux's xdg-open do;
// none while it runs on, as Windows' installer does, or once the wait is interrupted, the opener being started.
internal fun opened(command: List<String>): Int? {
    val process = opening(command).start()
    return try {
        if (process.waitFor(OPENING_SECONDS, TimeUnit.SECONDS)) process.exitValue() else null
    } catch (_: InterruptedException) {
        Thread.currentThread().interrupt()
        null
    }
}

/** The system's installer started on its own, what it writes to its output let go so nothing waits on it. */
internal fun opening(command: List<String>): ProcessBuilder = ProcessBuilder(command).redirectOutput(Redirect.DISCARD).redirectError(Redirect.DISCARD)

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

private const val LEFT_FOR_THE_INSTALLER = "re-roll-update"
private const val OPENING_SECONDS = 5L
private const val ARM64 = "aarch64"
private val X64 = setOf("amd64", "x86_64")
