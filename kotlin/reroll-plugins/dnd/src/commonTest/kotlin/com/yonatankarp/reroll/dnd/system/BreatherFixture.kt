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

// A stat block made up to fill areas with its saves, as SRD 5.2.1 prints a breath weapon ("Dexterity Saving Throw: DC
// 13, each creature in a 15-foot Cone. Failure: 7 (2d6) Fire damage. Success: Half damage."): Armor Class 13, 40 Hit
// Points, and six save actions it can use every turn: a Breath at monster:0 (Dexterity DC 13, a 15-foot Cone, 2d6
// Fire, half on a success), a Bolt at monster:1 (Dexterity DC 13, a 30-foot Line 5 feet wide, 2d6 Lightning, none on a
// success), a Ball at monster:2 (Dexterity DC 13, a 10-foot Sphere round a point within 60 feet, 2d6 Fire, half on a
// success), a Box at monster:3 (Constitution DC 12, a 10-foot Cube round a point within 30 feet, 1d6 Cold, none on a
// success) and a Gaze at monster:4 (Wisdom DC 13, a 15-foot Cone, Frightened until the end of its next turn, and a
// success leaving the creature immune to the breather's Gaze for a minute).
// Its Sting at monster:5 (Constitution DC 12, a 15-foot Cone, 1d4 Poison, none on a success) poisons for an hour on a
// failure and, on a failure by 5 or more, knocks out while so poisoned besides, as the SRD pseudodragon's Sting.
// The spell breather is the same with its Breath a spell its Spellcasting casts. Nothing here reads the other fixture
// files.

/** The id of the stat block made up to fill areas with its saves. */
val A_BREATHER: ContentId = requireNotNull(ContentId.parse("test:monster/breather"))

/** The id of the breather whose Breath is a spell. */
val A_SPELL_BREATHER: ContentId = requireNotNull(ContentId.parse("test:monster/spell-breather"))

/** The stat blocks made up to fill areas with their saves, by their ids. */
val BREATHERS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(A_BREATHER) to aBreather(breathIsASpell = false),
    Monster.Id(A_SPELL_BREATHER) to aBreather(breathIsASpell = true),
)

private fun aBreather(breathIsASpell: Boolean) = Monster(
    13, 40, abilityScores(10, 12, 12, 10, 12, 10), 2, 1,
    listOf(
        Monster.SaveAction(
            "Breath", 15, Monster.Save(Ability.Dexterity, Dc.of(13), listOf(printed("2d6", null, DamageType.Fire)), halved = true),
            spell = breathIsASpell, area = Monster.SaveAction.Area.Cone(15),
        ),
        Monster.SaveAction(
            "Bolt", 30, Monster.Save(Ability.Dexterity, Dc.of(13), listOf(printed("2d6", null, DamageType.Lightning)), halved = false),
            area = Monster.SaveAction.Area.Line(30, 5),
        ),
        Monster.SaveAction(
            "Ball", 60, Monster.Save(Ability.Dexterity, Dc.of(13), listOf(printed("2d6", null, DamageType.Fire)), halved = true),
            area = Monster.SaveAction.Area.Sphere(10),
        ),
        Monster.SaveAction(
            "Box", 30, Monster.Save(Ability.Constitution, Dc.of(12), listOf(printed("1d6", null, DamageType.Cold)), halved = false),
            area = Monster.SaveAction.Area.Cube(10),
        ),
        Monster.SaveAction(
            "Gaze", 15,
            Monster.Save(
                Ability.Wisdom, Dc.of(13), emptyList(), halved = false,
                listOf(Monster.Afflict(Condition.Frightened, Monster.Lasting.UntilItsNextTurnEnds)), Monster.Immunity(1),
            ),
            area = Monster.SaveAction.Area.Cone(15),
        ),
        Monster.SaveAction(
            "Sting", 15,
            Monster.Save(
                Ability.Constitution, Dc.of(12), listOf(printed("1d4", null, DamageType.Poison)), halved = false,
                listOf(
                    Monster.Afflict(Condition.Poisoned, Monster.Lasting.Minutes(60)),
                    Monster.Afflict(Condition.Unconscious, Monster.Lasting.Minutes(60), endsOnDamage = true, shaken = true, endsWith = Condition.Poisoned, failedBy = 5),
                ),
            ),
            area = Monster.SaveAction.Area.Cone(15),
        ),
    ),
    null,
    initiative = 1,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Dragon,
)
