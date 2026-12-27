package com.yonatankarp.reroll.dnd.formula

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.kernel.content.ContentId

/** A number content works out from a creature: [base] plus each term, and never less than [min] when there is one. */
class Formula(private val base: Int, terms: List<Term>, private val min: Int?) {
    private val terms: List<Term> = terms.toList()

    /** This and [other] added together, as two bonuses to the same roll: neither may have a least. */
    operator fun plus(other: Formula): Formula {
        require(min == null && other.min == null) { "Only formulas with no least add together" }
        return Formula(base + other.base, terms + other.terms, null)
    }

    fun evaluate(numbers: Numbers): Int {
        val total = base + terms.sumOf { it.valueFor(numbers) }
        return if (min == null) total else maxOf(total, min)
    }

    /** One number a formula adds, read from the creature. */
    sealed interface Term {
        fun valueFor(numbers: Numbers): Int

        class AbilityMod(private val ability: Ability) : Term {
            override fun valueFor(numbers: Numbers): Int = numbers.abilities[ability].modifier
        }

        object Proficiency : Term {
            override fun valueFor(numbers: Numbers): Int = numbers.proficiency
        }

        /** The creature's levels in one class, whole or half of them rounded up, then multiplied [times] over. */
        class ClassLevel(
            private val characterClass: ContentId,
            private val portion: Portion,
            private val times: Int,
        ) : Term {
            init {
                require(times >= 1) { "A class level is counted at least once, not $times times" }
            }

            override fun valueFor(numbers: Numbers): Int = portion.of(numbers.classLevel(characterClass)) * times

            enum class Portion {
                Whole {
                    override fun of(level: Int): Int = level
                },
                HalfRoundedUp {
                    override fun of(level: Int): Int = (level + 1).floorDiv(2)
                },
                ;

                abstract fun of(level: Int): Int
            }
        }

        /** The value of a class's scaling number, 0 when the creature has no class that gives it. */
        class Scaling(private val key: ScalingKey) : Term {
            override fun valueFor(numbers: Numbers): Int = numbers.scaling(key) ?: 0
        }

        object SpellSaveDc : Term {
            override fun valueFor(numbers: Numbers): Int = numbers.spellSaveDc
        }
    }
}
