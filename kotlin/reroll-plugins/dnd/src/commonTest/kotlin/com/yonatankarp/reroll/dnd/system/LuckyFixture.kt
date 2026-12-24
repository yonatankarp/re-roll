package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.wizardIncrease
import com.yonatankarp.reroll.dnd.character.wizardScores
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence

// A made-up feat of three Luck Points a Long Rest, each spent before one of the bearer's saves, checks or attack rolls
// for Advantage on it, or a foe's attack roll against it for Disadvantage, and the wizard pregen at level 1 taking it
// for its Versatile feat.

val LUCK = Pool.of("luck")

/** The feat, its points going on [tests]. */
fun luckyFeat(tests: Set<Passive.Lucky.Test> = setOf(Passive.Lucky.Test.Save, Passive.Lucky.Test.Check)) = Feat(
    Feat.Id(requireNotNull(ContentId.parse("test:feat/lucky"))),
    Feature(
        Feature.Id(requireNotNull(ContentId.parse("test:feature/lucky"))), "Lucky", listOf(Passive.Lucky(LUCK, tests)),
        Feature.Uses(LUCK, Formula(3, emptyList(), null), mapOf(Rest.Long to Feature.Uses.Recharge.All)),
        emptyList(),
    ),
)

/** The lucky wizard as the player, having spent [spent] of its three points. */
fun aLuckyWizard(spent: Int = 0, tests: Set<Passive.Lucky.Test> = setOf(Passive.Lucky.Test.Save, Passive.Lucky.Test.Check)): Actor =
    thePlayer(SRD_WIZARD).copy(
        build = buildOf(
            wizardScores, SAGE, wizardIncrease,
            listOf(level(WIZARD, skills(Skill.Investigation, Skill.Insight), spells(FIRE_BOLT), spells(MAGIC_MISSILE), skills(Skill.Perception), feats(luckyFeat(tests)))),
        ).built(),
        spent = if (spent == 0) Actor.Spent.Nothing else Actor.Spent(mapOf(Actor.Resource.of("luck") to spent)),
    )

/** The lucky wizard as a companion of the party, [id], its points going on [tests], with [hp] Hit Points (all of them by default). */
fun aLuckyCompanion(
    id: ActorId = ALLY,
    tests: Set<Passive.Lucky.Test> = setOf(Passive.Lucky.Test.Save, Passive.Lucky.Test.Check),
    hp: Int? = null,
): Actor {
    val wizard = aLuckyWizard(tests = tests)
    return Actor(
        id, Actor.Side.Party, hp ?: wizard.hp, 0, wizard.deathSaves, emptyList(), wizard.exhaustion, Actor.Budget.Whole,
        emptyList(), Actor.Spent.Nothing, wizard.inventory, wizard.build, heroicInspiration = false, monster = null,
        pregen = wizard.pregen,
    )
}

/** A Luck Point of [bearer]'s spent. */
fun luckSpentBy(bearer: ActorId): Occurrence<DndEvent> = Occurrence.Own(DndEvent.ResourceSpent(bearer, Actor.Resource.of("luck"), 1))

/** The natural d20 of each roll and Death Saving Throw in [events], in order. */
fun naturalsOf(events: List<Occurrence<DndEvent>>): List<Int> = events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.mapNotNull {
    (it as? DndEvent.RollReported)?.natural?.value ?: (it as? DndEvent.DeathSaveRolled)?.counts?.value
}
