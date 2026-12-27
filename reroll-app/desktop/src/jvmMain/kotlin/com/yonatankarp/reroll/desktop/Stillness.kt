package com.yonatankarp.reroll.desktop

import java.util.concurrent.TimeUnit

/**
 * Whether the [system]'s own setting asks for less motion, by what [ask] answers each system's question: a Mac's
 * accessibility "Reduce motion", Windows' "Animation effects" (`SPI_GETCLIENTAREAANIMATION`, read through WPF), and
 * GNOME's `enable-animations`, which the other Linux desktops' settings follow where they keep one. A question that
 * cannot be asked or answers nothing, as a Mac's never turned on, or a system with none of these, asks for none.
 */
// shortcut: read once at launch, so a change applies the next time the game starts; follow it live if players ask.
internal fun stillAsked(system: String = System.getProperty("os.name"), ask: (List<String>) -> String? = ::answered): Boolean = when {
    system.startsWith("Mac") -> ask(MAC)?.trim() == "1"
    system.startsWith("Windows") -> ask(WINDOWS)?.trim() == "False"
    system.startsWith("Linux") -> ask(GNOME)?.trim() == "false"
    else -> false
}

/**
 * What [command] writes, if it runs and ends well within [seconds]; none otherwise, the program then killed. What it
 * writes as warnings is passed over, so a warning beside the answer never hides it.
 */
internal fun answered(command: List<String>, seconds: Long = ASKING_SECONDS): String? = runCatching {
    val process = ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start()
    process.outputStream.close()
    if (!process.waitFor(seconds, TimeUnit.SECONDS)) {
        process.destroyForcibly()
        null
    } else {
        process.inputStream.use { it.bufferedReader().readText() }.takeIf { process.exitValue() == 0 }
    }
}.getOrNull()

internal val MAC = listOf("defaults", "read", "com.apple.universalaccess", "reduceMotion")
internal val WINDOWS = listOf(
    "powershell", "-NoProfile", "-NonInteractive", "-Command",
    "Add-Type -AssemblyName PresentationFramework; [System.Windows.SystemParameters]::ClientAreaAnimation",
)
internal val GNOME = listOf("gsettings", "get", "org.gnome.desktop.interface", "enable-animations")

// Windows' first PowerShell of a session can take seconds to start.
private const val ASKING_SECONDS = 10L
