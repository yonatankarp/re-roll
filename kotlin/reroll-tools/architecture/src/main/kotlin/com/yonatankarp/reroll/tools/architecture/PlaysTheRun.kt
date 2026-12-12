package com.yonatankarp.reroll.tools.architecture

/**
 * The opt-in that marks what plays a session's run on (`port.input.play.PlaysTheRun`). The compiler refuses calling a
 * member it marks without opting in; these rules keep the opting in to the use cases, so a driver plays a run only
 * through them.
 */
internal const val PLAYS_THE_RUN = "PlaysTheRun"

/**
 * The modules whose main code may name [PLAYS_THE_RUN], each with why: a key ending in `/` is a folder of modules.
 * Every other module's main code is refused it; tests may opt in, to play the sessions they fake by hand.
 */
internal val playsTheRun = mapOf(
    "reroll-application/port" to "declares it, on the session's members it marks",
    USE_CASES to "the use cases play a run on; the drivers call them to",
    HARNESS to "its determinism check compares a run's save with the save of the run taken up again, and it never ships",
    "reroll-fixtures/" to "test rule systems and fakes, which tests play by hand; nothing that ships depends on them",
)

/** Whether [module]'s main code may name [PLAYS_THE_RUN]. */
internal fun mayPlayTheRun(module: String): Boolean =
    playsTheRun.keys.any { module == it || (it.endsWith("/") && module.startsWith(it)) }

/**
 * The build files that opt into [PLAYS_THE_RUN], [buildFiles] being each module's build file's text: any but the
 * [USE_CASES]' own, as `module -> PlaysTheRun`, sorted; none when only the use cases opt in. A build file's opt-in
 * covers the module's main code, which [playsTheRun] keeps to the use cases, so every other module opts in file by
 * file, and in tests only.
 */
fun buildFileOptIns(buildFiles: Map<String, String>): List<String> = buildFiles
    .filter { (module, text) -> module != USE_CASES && PLAYS_THE_RUN in text }
    .keys.sorted()
    .map { "$it -> $PLAYS_THE_RUN" }
    .let { if (it.isEmpty()) emptyList() else listOf("Only $USE_CASES's build file may opt into $PLAYS_THE_RUN: " + it.joinToString("; ")) }
