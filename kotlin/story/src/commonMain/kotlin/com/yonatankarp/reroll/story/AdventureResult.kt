package com.yonatankarp.reroll.story

/** What comes of putting an adventure together: the adventure, or everything that keeps it from being one. */
sealed interface AdventureResult {
    class Built internal constructor(val adventure: Adventure) : AdventureResult

    /** [findings] is never empty. */
    class Refused internal constructor(val findings: List<UnknownReference>) : AdventureResult
}
