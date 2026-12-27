package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Skill.Insight
import com.yonatankarp.reroll.dnd.ability.Skill.Perception
import com.yonatankarp.reroll.dnd.ability.Skill.Survival
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CHAMPION
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.character.fighterPregenWith
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision

// Rests taken between the scenes, by the pregens and by companions built by hand.

/** The fighter pregen with a base Constitution of 3: 7 Hit Points at level 1, and a modifier of -3. */
val A_FRAIL_FIGHTER: CharacterBuild = buildOf(
    abilityScores(15, 13, 3, 8, 12, 10), SOLDIER, mapOf(Strength to 2, Constitution to 1),
    listOf(level(FIGHTER, skills(Perception, Survival), feats(DEFENSE), skills(Insight))),
).built()

/** The fighter pregen at level 3: three d10 Hit Dice and 28 Hit Points. */
val A_LEVEL_THREE_FIGHTER: CharacterBuild = fighterPregen(3).built()

/** The fighter pregen's first level, then two Rogue levels: a d10, then two d8 Hit Dice, and 26 Hit Points. */
val A_FIGHTER_TURNED_ROGUE: CharacterBuild = fighterPregenWith(CHAMPION, fighterLevels = 1, rogueLevels = 2).built()

/** Spent so many Hit Dice, and nothing else. */
fun hitDiceSpent(count: Int): Actor.Spent =
    if (count == 0) Actor.Spent.Nothing else Actor.Spent(mapOf(Actor.Resource.HitDice to count))

/** A party member other than the player, playing [build], at [hp], having spent [spent]. */
fun aCompanion(id: String, build: CharacterBuild, hp: Int, spent: Actor.Spent = Actor.Spent.Nothing) =
    fighter(ActorId(id), hp = hp).copy(build = build, spent = spent)

/** The run with the player changed as given: at [hp], having spent [spent], playing [build] when given. */
fun DndState.withPlayerAt(hp: Int, spent: Actor.Spent = Actor.Spent.Nothing, build: CharacterBuild? = null): DndState =
    withPlayer { it.copy(hp = hp, spent = spent, build = build ?: it.build) }

/** The decision a Short Rest stops on in this run. */
fun DndState.shortRestAsked(rules: DndSystem = THE_RULES): Decision<DndFrame, DndResume> =
    running(DndFrame.ShortRestStep(restStart()), rules = rules).decisionAsked()

/** The gear step at rest in this run, after [step] changes. */
fun DndState.gearAtRestAsked(step: Int = 0): Decision<DndFrame, DndResume> =
    running(DndFrame.GearAtRest(step)).decisionAsked()
