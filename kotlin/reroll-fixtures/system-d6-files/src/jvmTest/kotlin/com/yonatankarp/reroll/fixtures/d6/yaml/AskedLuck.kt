package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.scene.Rules

/**
 * The d6 rule system as far as a story's conditions ask it: the player has [luck]. It records each predicate it is
 * asked, in turn. What the story makes of the parts these tests run never asks it to do anything else.
 */
internal class AskedLuck(private val luck: Int) : Rules<GainLuck, HasLuck, D6Check, D6Encounter, Unit> {
    val asked = mutableListOf<HasLuck>()

    override fun holds(predicate: HasLuck): Boolean = (luck >= predicate.atLeast).also { asked += predicate }
    override fun apply(effect: GainLuck): Unit = error("Not asked: $effect")
    override fun resolve(check: D6Check, dice: Dice): Rules.Resolved<Unit> = error("Not asked: $check")
    override fun start(encounter: D6Encounter, options: Encounter.Options): Unit = error("Not asked: $encounter")
}
