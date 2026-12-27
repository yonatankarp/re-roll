package com.yonatankarp.reroll.notices

import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText

private const val TARGET = "THIRD_PARTY_NOTICES.md"

/**
 * The notices' command line over the [repository]: with no argument it writes `THIRD_PARTY_NOTICES.md`, and with
 * `--check` it fails (exit 1) when the file is not what it would write, line ends aside. Anything else is refused, exit 2.
 */
class NoticesCommandLine(private val repository: Path, private val out: Appendable, private val err: Appendable) {
    fun run(args: List<String>): Int {
        val target = repository.resolve(TARGET)
        val notices = thirdPartyNotices(repository)
        return when (args) {
            emptyList<String>() -> {
                target.writeText(notices.text)
                out.appendLine("notices: ${notices.licenceTexts} licence texts")
                0
            }
            listOf("--check") -> if (target.readText().replace("\r\n", "\n") == notices.text) {
                out.appendLine("notices: $TARGET is current")
                0
            } else {
                err.appendLine("notices: $TARGET is stale. Run ./gradlew :reroll-tools:notices:notices and commit it.")
                1
            }
            else -> {
                err.appendLine("Usage: notices [--check]")
                2
            }
        }
    }
}
