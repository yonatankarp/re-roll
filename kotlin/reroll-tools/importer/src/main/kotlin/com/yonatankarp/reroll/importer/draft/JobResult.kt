package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.value.Value

/** What asking a model came to: an answer [Written], or none after every attempt failed. */
sealed interface JobResult {
    /** The [output] the rule system's check took. */
    class Written(val output: Value) : JobResult

    /** Every attempt had problems; those of the last are its [problems]. */
    class Failed(problems: List<String>) : JobResult {
        val problems: List<String> = problems.toList()
    }
}
