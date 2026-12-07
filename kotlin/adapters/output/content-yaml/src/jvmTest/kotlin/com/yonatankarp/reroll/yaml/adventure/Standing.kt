package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.ResourceId
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Story

/** Where a story stands, by name: what each is at, nothing where it is not named. */
internal class Standing(
    private val flags: Set<String> = emptySet(),
    private val clocks: Map<String, Int> = emptyMap(),
    private val resources: Map<String, Int> = emptyMap(),
    private val visits: Map<String, Int> = emptyMap(),
    private val attitudes: Map<String, Int> = emptyMap(),
) : Story {
    override fun visits(scene: Scene.Id): Int = visits["$scene"] ?: 0
    override fun flag(flag: FlagId): Boolean = "$flag" in flags
    override fun clock(clock: Clock.Id): Int = clocks["$clock"] ?: 0
    override fun attitude(npc: Npc.Id): Int = attitudes["$npc"] ?: 0
    override fun resource(resource: ResourceId): Int = resources["$resource"] ?: 0
}

/**
 * The d6 rule system as far as a story's conditions ask it: the player has [luck]. What the story makes of the parts
 * these tests run never asks it to do anything.
 */
internal class Luck(private val luck: Int) : Rules<GainLuck, HasLuck, D6Check, D6Encounter, Unit> {
    override fun holds(predicate: HasLuck): Boolean = luck >= predicate.atLeast
    override fun apply(effect: GainLuck): Unit = error("Not asked: $effect")
    override fun resolve(check: D6Check, dice: Dice): Rules.Resolved<Unit> = error("Not asked: $check")
    override fun start(encounter: D6Encounter, options: Encounter.Options): Unit = error("Not asked: $encounter")
}
