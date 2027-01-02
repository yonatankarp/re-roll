package com.yonatankarp.reroll.dnd.view.words

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.SRD_ARMOUR
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.SRD_MONSTERS
import com.yonatankarp.reroll.dnd.system.SRD_SHIELDS
import com.yonatankarp.reroll.dnd.system.SRD_WEAPONS
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.view.WordsOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// The SRD's werewolf, as far as its actions' names go: a Bite at monster:0 printed for its wolf and hybrid shapes, a
// Scratch at monster:1 in every shape, a Longbow at monster:2 for its humanoid and hybrid shapes, and its three
// Shape-Shifts; its shapes humanoid (the one it starts in), hybrid and wolf. Its actions are named from the stat block
// it plays, in the shape it is in.

private val WEREWOLF = ActorId("werewolf")
private val SRD_WEREWOLF: ContentId = requireNotNull(ContentId.parse("srd52:monster/werewolf"))
private val BITE = KnownAction.Id.Printed(0)

private val THE_WEREWOLF = Monster(
    15, 71, abilityScores(16, 14, 14, 10, 11, 10), 2, 2,
    listOf(
        action("Bite", 5, 5, printed("2d8", 3, DamageType.Piercing)),
        action("Scratch", 5, 5, printed("2d6", 3, DamageType.Slashing)),
        Monster.Action("Longbow", Attack(4, listOf(printed("2d8", 2, DamageType.Piercing)), Attack.Range(600, normal = 150))),
        Monster.SureAction("Shape-Shift (humanoid)", Monster.SureAction.Does.ShapeShift("humanoid"), bonusAction = true),
        Monster.SureAction("Shape-Shift (hybrid)", Monster.SureAction.Does.ShapeShift("hybrid"), bonusAction = true),
        Monster.SureAction("Shape-Shift (wolf)", Monster.SureAction.Does.ShapeShift("wolf"), bonusAction = true),
    ),
    null,
    initiative = 4,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Monstrosity,
    shapes = listOf(Monster.Shape("humanoid"), Monster.Shape("hybrid"), Monster.Shape("wolf")),
    printedFor = mapOf(0 to listOf("wolf", "hybrid"), 2 to listOf("humanoid", "hybrid")),
)

private val WEREWOLF_RULEBOOK: Rulebook = when (
    val result = Rulebook.of(
        listOf(SRD_FIGHTER), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS + (Monster.Id(SRD_WEREWOLF) to THE_WEREWOLF),
        items = emptyMap(),
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

private val NAMES = Names(WEREWOLF_RULEBOOK, WordsOf(emptyMap()))

/** The werewolf alone, in its hybrid shape from its Shape-Shift (hybrid) at monster:4. */
private val THE_HYBRID = DndState(
    listOf(
        fighter(
            WEREWOLF, Actor.Side.Enemy, hp = 71, statBlock = SRD_WEREWOLF,
            effects = listOf(
                ActiveEffect(
                    ActiveEffect.Source.ofPrinted(4), WEREWOLF, ActiveEffect.What.Changes(Modifier.Shape("hybrid")), ActiveEffect.Lasts.UntilEnded,
                ),
            ),
        ),
    ),
)

/** A goblin warrior (its Scimitar at monster:0) in the werewolf's form, its Bite at monster:0. */
private val A_WOLFISH_GOBLIN = DndState(
    listOf(
        fighter(
            GOBLIN, Actor.Side.Enemy, hp = 71, statBlock = GOBLIN_WARRIOR,
            effects = listOf(
                ActiveEffect(
                    ActiveEffect.Source.of("test:effect"), GOBLIN, ActiveEffect.What.Changes(Modifier.Form(Monster.Id(SRD_WEREWOLF), emptySet())),
                    ActiveEffect.Lasts.UntilEnded,
                ),
            ),
        ),
    ),
)

class ShapedNamesTest {
    @Test
    fun `a goblin in the werewolf's form has its first printed action named the bite, as a reaction prompt names it`() {
        // Given
        val expected = "Bite"

        // When
        val actual = NAMES.printedOf(GOBLIN, 0, A_WOLFISH_GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the werewolf's bite in its hybrid shape is called a bite, as a noun and as an action`() {
        // Given
        val expected = listOf("bite", "Bite")

        // When
        val actual = listOf(NAMES.nounOf(WEREWOLF, BITE, THE_HYBRID), NAMES.actionOf(WEREWOLF, BITE, THE_HYBRID))

        // Then
        assertEquals(expected, actual)
    }
}
