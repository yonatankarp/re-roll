package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.scene.Rules

/**
 * The d6 system as [rules] has it, remembering each effect, each check and each encounter the story handed over, and
 * how.
 */
internal class WatchedRules(private val rules: D6Rules) :
    Rules<GainLuck, HasLuck, D6Check, D6Encounter, D6Made> by rules {
    private val handed = mutableListOf<GainLuck>()
    private val resolved = mutableListOf<D6Check>()
    private val begun = mutableListOf<Pair<D6Encounter, Encounter.Options>>()
    val applied: List<GainLuck> get() = handed
    val checks: List<D6Check> get() = resolved
    val started: List<Pair<D6Encounter, Encounter.Options>> get() = begun

    override fun apply(effect: GainLuck): D6Made {
        handed += effect
        return rules.apply(effect)
    }

    override fun resolve(check: D6Check, dice: Dice): Rules.Resolved<D6Made> {
        resolved += check
        return rules.resolve(check, dice)
    }

    override fun start(encounter: D6Encounter, options: Encounter.Options): D6Made {
        begun += encounter to options
        return rules.start(encounter, options)
    }
}
