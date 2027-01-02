package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// A stat block made up to fill emanations with its saves, as the SRD's vrock prints its screech: Armor Class 13, 40 Hit
// Points, and two save actions it can use every turn: a Howl at monster:0 (Dexterity DC 13, each creature in a 15-foot
// Emanation, 2d6 Thunder, none on a success) and a Visage at monster:1 (Wisdom DC 13, each creature in a 15-foot
// Emanation that can see the howler, Frightened until the end of the howler's next turn). Nothing here reads the other
// fixture files.

/** The id of the stat block made up to fill emanations with its saves. */
val A_HOWLER: ContentId = requireNotNull(ContentId.parse("test:monster/howler"))

/** The stat blocks made up to fill emanations with their saves, by their ids. */
val HOWLERS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(A_HOWLER) to Monster(
        13, 40, abilityScores(10, 12, 12, 10, 12, 10), 2, 1,
        listOf(
            Monster.SaveAction(
                "Howl", 15, Monster.Save(Ability.Dexterity, Dc.of(13), listOf(printed("2d6", null, DamageType.Thunder)), halved = false),
                area = Monster.SaveAction.Area.Emanation(15),
            ),
            Monster.SaveAction(
                "Visage", 15,
                Monster.Save(Ability.Wisdom, Dc.of(13), emptyList(), halved = false, listOf(Monster.Afflict(Condition.Frightened, Monster.Lasting.UntilItsNextTurnEnds))),
                area = Monster.SaveAction.Area.Emanation(15, seeing = true),
            ),
        ),
        null,
        initiative = 1,
        speed = 30,
        damageResponse = DamageResponse.None,
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Fiend,
    ),
)
