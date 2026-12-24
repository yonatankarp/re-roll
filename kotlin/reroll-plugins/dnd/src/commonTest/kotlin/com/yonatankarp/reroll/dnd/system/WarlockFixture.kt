package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.HUMAN
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.TAKING_AGONIZING_BLAST
import com.yonatankarp.reroll.dnd.character.TAKING_ELDRITCH_SPEAR
import com.yonatankarp.reroll.dnd.character.WARLOCK
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.spellcasting.ELDRITCH_BLAST
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.dnd.spellcasting.POISON_SPRAY
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId

// A human acolyte warlock: Charisma 17, Constitution 15, Wisdom 13, so +5 to hit with its spells, 10 Hit Points at level 1, knowing
// Eldritch Blast and Poison Spray (or the cantrips the test names), with a dagger, a light crossbow and studded
// leather. At level 2 it takes Agonizing Blast and Eldritch Spear when the test says so.

/**
 * The warlock's build at [level], of [species] with the [origin] answers at its first level, knowing [cantrips], taking
 * Agonizing Blast and Eldritch Spear at level 2 if [riding].
 */
fun aWarlockBuild(
    level: Int = 1,
    cantrips: List<ListedSpell> = listOf(ELDRITCH_BLAST, POISON_SPRAY),
    riding: Boolean = false,
    species: Species = HUMAN,
    origin: List<CharacterBuild.Answer> = emptyList(),
): CharacterBuild {
    val second = if (riding) {
        listOf(
            level(
                WARLOCK, CharacterBuild.Answer.Invocation(TAKING_AGONIZING_BLAST), CharacterBuild.Answer.Invocation(TAKING_ELDRITCH_SPEAR),
            ),
        )
    } else {
        levels(WARLOCK, 1)
    }
    return buildOf(
        abilityScores(8, 13, 15, 10, 12, 15), ACOLYTE, mapOf(Ability.Charisma to 2, Ability.Wisdom to 1),
        (listOf(level(WARLOCK, *(origin + spells(*cantrips.toTypedArray())).toTypedArray())) + second + levels(WARLOCK, 3)).take(level),
        species,
    ).built()
}

/** The warlock as companion [id], at [hp], built as [build] says. */
fun aWarlock(build: CharacterBuild = aWarlockBuild(), id: ActorId = ALLY, hp: Int = 10): Actor = aCompanion(
    id = id, build = build, hp = hp, carrying = items("dagger", "light-crossbow", "studded-leather-armor"),
)

val CAST_ELDRITCH_BLAST = KnownAction.Id.Cast(ELDRITCH_BLAST.id)
val CAST_POISON_SPRAY = KnownAction.Id.Cast(POISON_SPRAY.id)
