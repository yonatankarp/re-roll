package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.kernel.check.CheckResult
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.testing.d6.ChooseCost
import com.yonatankarp.reroll.testing.d6.D6Check
import com.yonatankarp.reroll.testing.d6.D6Encounter
import com.yonatankarp.reroll.testing.d6.D6Frame
import com.yonatankarp.reroll.testing.d6.GainLuck
import com.yonatankarp.reroll.testing.d6.HasLuck
import com.yonatankarp.reroll.testing.d6.LuckChanged

/** The d6 system as [rules] has it, remembering each check and each encounter the story handed over, and how. */
internal class WatchedRules(private val rules: D6Rules) : Rules<GainLuck, HasLuck, D6Check, D6Encounter> by rules {
    private val resolved = mutableListOf<D6Check>()
    private val begun = mutableListOf<Pair<D6Encounter, Encounter.Options>>()
    val checks: List<D6Check> get() = resolved
    val started: List<Pair<D6Encounter, Encounter.Options>> get() = begun

    override fun resolve(check: D6Check, dice: Dice): CheckResult<LuckChanged, D6Frame, ChooseCost> {
        resolved += check
        return rules.resolve(check, dice)
    }

    override fun start(
        encounter: D6Encounter,
        options: Encounter.Options,
    ): SystemResult<LuckChanged, D6Frame, ChooseCost> {
        begun += encounter to options
        return rules.start(encounter, options)
    }
}
