package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.installed.contentRoots
import com.yonatankarp.reroll.installed.dndCheck
import com.yonatankarp.reroll.installed.outsideNotice
import com.yonatankarp.reroll.yaml.check.PackFinding
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.rootsOutside
import java.nio.file.Path
import kotlin.system.exitProcess

/**
 * Checks the D&D plugins, run from the repository's folder: those the game ships and the books beside them, or those
 * of the roots `RE_ROLL_ROOTS` names instead, separated by commas.
 */
fun main() {
    exitProcess(checkPack(Path.of("").toAbsolutePath(), System.getenv("RE_ROLL_ROOTS"), ::println, System.err::println))
}

/**
 * Checks the D&D plugins under [storage]'s content roots, or the roots [written] in their place, writing each finding
 * to [err] and the counts to [out], then each book's library coverage and manifest, on [err] when either fails, and
 * gives the exit code: 0 when nothing broken was found, what is not played yet told and counted but passing, 1 when
 * anything broken was, a library heading or manifest item misses its entity, a coverage or manifest file can't be
 * read, or a root is a link leading outside the storage, each of them counted in the issues, and 2,
 * checking nothing, when a root would read outside the storage as written.
 */
internal fun checkPack(storage: Path, written: String?, out: (String) -> Unit, err: (String) -> Unit): Int {
    val roots = contentRoots(written)
    val leftOut = mutableSetOf<String>()
    val report = try {
        dndCheck(storage, roots, leftOut)
    } catch (refused: IllegalArgumentException) {
        err(refused.message.orEmpty())
        return 2
    }
    val outside = rootsOutside(Folders(storage), roots).onEach { err(outsideNotice(it)) }
    report.findings.forEach { err("${it.issue}") }
    val broken = report.findings.filterIsInstance<PackFinding.Broken>()
    val notPlayed = report.findings.filterIsInstance<PackFinding.NotPlayedYet>()
    out("Checked ${report.checked.size} plugins: ${report.checked.joinToString(", ").ifEmpty { "none" }}")
    // Every failure is counted here, the books' coverage and manifests among them, so the count and the exit code agree (#276).
    val issues = broken.size + outside.size + report.coverage.failures + (report.manifests?.failures ?: 0)
    out("$issues issues")
    out("${notPlayed.size} not played yet: ${countsOf(notPlayed).ifEmpty { "none" }}")
    out("Left out at assembly (unmarked spell-named save and sure actions): ${leftOut.size}")
    val coverage = report.coverage
    val manifests = report.manifests
    if (manifests == null) {
        coverage.issues.forEach { err("$it") }
        out("Library coverage: no books")
        return if (issues == 0) 0 else 1
    }
    val told = if (coverage.fails) err else out
    coverage.issues.forEach { told("$it") }
    coverage.lines().forEach(told)
    val said = if (manifests.fails) err else out
    manifests.issues.forEach { said("$it") }
    manifests.lines().forEach(said)
    return if (issues == 0) 0 else 1
}

// How many of [found] there are of each kind of finding, most first.
private fun countsOf(found: List<PackFinding.NotPlayedYet>): String =
    found.groupingBy { kindOf(it) }.eachCount().entries.sortedByDescending { it.value }.joinToString(", ") { "${it.value} ${it.key}" }

private fun kindOf(finding: PackFinding.NotPlayedYet): String = when (finding) {
    is PackFinding.UnplayedFolder -> "content folders of kinds not played"
    is PackFinding.Piece -> "pieces of content"
}
