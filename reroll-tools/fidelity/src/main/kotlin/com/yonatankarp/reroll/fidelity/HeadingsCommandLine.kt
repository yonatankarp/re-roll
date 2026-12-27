package com.yonatankarp.reroll.fidelity

import com.yonatankarp.reroll.installed.dndCoverage
import com.yonatankarp.reroll.yaml.library.checkCoverage
import com.yonatankarp.reroll.yaml.plugin.Folders
import java.nio.file.Path
import kotlin.io.path.writeText

/**
 * The headings dump's command line over the plugins under [roots] of [storage]: `[out.json]`, `headings.json` when
 * none is named, written relative to the [storage], with a count of the books and entities after. More is refused, exit 2.
 */
class HeadingsCommandLine(private val storage: Path, private val roots: List<String>, private val out: Appendable, private val err: Appendable) {
    fun run(args: List<String>): Int {
        if (args.size > 1) {
            err.appendLine("Usage: headings [out.json]")
            return 2
        }
        val report = checkCoverage(Folders(storage), roots, dndCoverage)
        storage.resolve(args.firstOrNull() ?: "headings.json").writeText(headingsJson(report))
        out.appendLine("${report.books.size} books, ${report.entities.size} entities")
        return 0
    }
}
