package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.application.port.output.ThisMachine
import com.yonatankarp.reroll.kernel.version.Version
import java.io.IOException
import java.lang.ProcessBuilder.Redirect
import java.util.concurrent.TimeUnit

/**
 * The computer the game runs on, [version] installed: which archive is its own, told by the [system]'s name and its
 * [processor]; a release's page is opened in the system's browser by its own opener, started by [open].
 */
class ThisComputer(
    override val version: Version,
    private val system: String = System.getProperty("os.name"),
    processor: String = System.getProperty("os.arch"),
    private val open: (List<String>) -> Int? = ::opened,
) : ThisMachine {
    override val platform: Platform? = platformOf(system, processor)

    override fun showRelease(update: Update): Result<Unit> = runCatching {
        val command = listOf(openerOf(system), releasePageOf(update.installer.url))
        val answered = open(command)
        // Windows' explorer answers 1 even when it has opened the page, so its answer says nothing.
        if (answered != null && answered != 0 && !system.startsWith("Windows")) throw IOException("${command.first()} answered $answered")
    }
}

/** The page of the release whose file is downloaded from [url]. */
internal fun releasePageOf(url: String): String {
    require(DOWNLOADS in url) { "$url isn't a release's download" }
    return url.substringBeforeLast('/').replace(DOWNLOADS, "/releases/tag/")
}

// The system's opener started: its answer if it ends within a few seconds, as a Mac's open and Linux's xdg-open do;
// none while it runs on, or once the wait is interrupted, the opener being started.
internal fun opened(command: List<String>): Int? {
    val process = opening(command).start()
    return try {
        if (process.waitFor(OPENING_SECONDS, TimeUnit.SECONDS)) process.exitValue() else null
    } catch (_: InterruptedException) {
        Thread.currentThread().interrupt()
        null
    }
}

/** The system's opener started on its own, what it writes to its output let go so nothing waits on it. */
internal fun opening(command: List<String>): ProcessBuilder = ProcessBuilder(command).redirectOutput(Redirect.DISCARD).redirectError(Redirect.DISCARD)

/** Which archive a computer takes, by the [system]'s name and its [processor] as the JVM names them; none it has no archive for. */
internal fun platformOf(system: String, processor: String): Platform? {
    val x64 = processor in X64
    return when {
        system.startsWith("Mac") -> when {
            processor == ARM64 -> Platform.MAC_ARM64
            x64 -> Platform.MAC_X64
            else -> null
        }
        system.startsWith("Windows") -> Platform.WINDOWS_X64.takeIf { x64 }
        system.startsWith("Linux") -> Platform.LINUX_X64.takeIf { x64 }
        else -> null
    }
}

private const val DOWNLOADS = "/releases/download/"
private const val OPENING_SECONDS = 5L
private const val ARM64 = "aarch64"
private val X64 = setOf("amd64", "x86_64")
