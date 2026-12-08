package com.yonatankarp.reroll.dnd.state

/** What an attack roll came to: a miss, or a hit, which may be a Critical Hit. */
sealed interface AttackOutcome {
    data object Miss : AttackOutcome

    data class Hit(val critical: Boolean) : AttackOutcome
}
