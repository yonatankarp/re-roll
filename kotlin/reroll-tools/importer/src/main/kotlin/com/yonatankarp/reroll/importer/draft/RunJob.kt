package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.json.jsonValue
import com.yonatankarp.reroll.importer.model.ModelClient
import com.yonatankarp.reroll.importer.model.ModelRequest
import com.yonatankarp.reroll.importer.value.Value

/**
 * Asks [client] for [job]'s answer, up to [MAX_ATTEMPTS] times, each from the next [seed] at [temperature], each after
 * the first told the problems of the one before. An answer counts once it is JSON, not cut off, taken by the job's
 * check and passed by its review, where the review applies; the review is asked from the same seed with no
 * temperature, and one cut off or not read is a problem. A model that cannot be asked throws.
 */
fun runJob(job: ModelJob, client: ModelClient, seed: Int, temperature: Double): JobResult {
    var feedback = ""
    var problems = emptyList<String>()
    for (attempt in 0 until MAX_ATTEMPTS) {
        val seeded = seed + attempt
        val response = client.complete(ModelRequest(job.system, job.prompt + feedback, job.schema, job.maxTokens, temperature, seeded))
        val found = mutableListOf<String>()
        var passed: Value? = null
        if (response.finishReason == CUT_OFF) {
            found += "The answer was too long and got cut off."
        } else {
            when (val checked = jsonValue(response.text)?.let(job.validate)) {
                null -> found += "The answer was not valid JSON."
                // A check's problem is told after where in the answer it is, which a check against the text leaves empty.
                is Checked.Rejected -> found += checked.problems.map { "${it.path}: ${it.message}" }
                is Checked.Passed -> passed = checked.encoding
            }
        }
        val review = job.review
        if (passed != null && review.applies(passed)) {
            val verdict = client.complete(ModelRequest(review.system, review.prompt(passed), review.schema, REVIEW_TOKENS, 0.0, seeded))
            val judged = if (verdict.finishReason == CUT_OFF) Verdict.Unreadable else review.judge(jsonValue(verdict.text))
            when (judged) {
                Verdict.Passed -> Unit
                is Verdict.Problem -> found += "${review.name}: ${judged.problem}"
                Verdict.Unreadable -> found += "${review.name}: the review could not decide, so write a safer version."
            }
        }
        if (passed != null && found.isEmpty()) return JobResult.Written(passed)
        problems = found
        feedback = "\n\nYour previous answer had these problems, so fix them:\n" + found.joinToString("\n") { "- $it" }
    }
    return JobResult.Failed(problems)
}

/** How many times a model is asked before its answer is given up. */
const val MAX_ATTEMPTS = 3

// Why a model stopped where its answer was cut off.
private const val CUT_OFF = "length"

private const val REVIEW_TOKENS = 250
