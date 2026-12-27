package com.yonatankarp.reroll.dnd.ability

/** How a new character's six ability scores are set before its background raises them. */
enum class ScoreMethod {
    /** The standard array, each of its six scores placed on one ability. */
    Standard {
        override fun allows(scores: AbilityScores): Boolean =
            Ability.entries.map { scores[it].value }.sortedDescending() == STANDARD_ARRAY
    },

    /** Scores bought from 8 to 15 on the cost table, at most the budget spent. */
    PointBuy {
        override fun allows(scores: AbilityScores): Boolean = (pointsSpent(scores) ?: Int.MAX_VALUE) <= POINT_BUY_BUDGET
    }, ;

    abstract fun allows(scores: AbilityScores): Boolean

    companion object {
        /** The standard array, highest first. Bought with points, it costs exactly the budget. */
        val STANDARD_ARRAY: List<Int> = listOf(15, 14, 13, 12, 10, 8)

        const val POINT_BUY_BUDGET = 27

        private val POINT_COST = mapOf(8 to 0, 9 to 1, 10 to 2, 11 to 3, 12 to 4, 13 to 5, 14 to 7, 15 to 9)

        /** What [scores] cost on the point-buy table, or null when one is below 8 or above 15. */
        fun pointsSpent(scores: AbilityScores): Int? =
            Ability.entries.sumOf { POINT_COST[scores[it].value] ?: return null }
    }
}
