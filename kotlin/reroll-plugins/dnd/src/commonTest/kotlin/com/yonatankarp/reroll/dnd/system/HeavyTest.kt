package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// The Heavy property (SRD 5.2.1): Disadvantage on attack rolls with a Heavy weapon when it is a Melee weapon and the
// attacker's Strength score isn't at least 13, or a Ranged weapon and its Dexterity score isn't at least 13. A one-level
// fighter of the given scores carrying only the weapon, with a goblin beside it for a swing, or 50 feet off for a shot.
// No SRD weapon is both Heavy and Thrown, so a made-up one stands in for the throw.

private val HEAVY_HURLING_AXE = requireNotNull(ContentId.parse("test:item/heavy-hurling-axe"))

/** The rulebook of a run with the SRD's pregens and monsters, Heavy SRD weapons, a warhammer and a made-up Heavy throwing weapon. */
private val HEAVY_RULEBOOK: Rulebook = when (
    val result = Rulebook.of(
        listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR,
        SRD_WEAPONS + mapOf(
            srdItem("greatsword") to SrdEquipment.greatsword, srdItem("heavy-crossbow") to SrdEquipment.heavyCrossbow,
            srdItem("warhammer") to SrdEquipment.warhammer,
            HEAVY_HURLING_AXE to Weapon(
                Weapon.Category.Martial, Weapon.BaseDamage.Rolled(DiceExpression.of("1d10"), DamageType.Slashing),
                setOf(Weapon.Property.Heavy, Weapon.Property.Thrown), Weapon.Range(20, 60), Weapon.Mastery.Topple,
            ),
        ),
        SRD_SHIELDS, SRD_MONSTERS, items = emptyMap(),
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

/** A fighter of [scores] carrying only the SRD weapon named [item]. */
private fun aFighterOf(scores: AbilityScores, item: ContentId): Actor = thePlayer(SRD_FIGHTER).copy(
    build = buildOf(scores).built(),
    inventory = Actor.Inventory(listOf(item), emptyList()),
)

/** The fighter of [scores] with [item] and a goblin beside it. */
private fun aSwingAtAGoblinBy(scores: AbilityScores, item: String): DndState =
    anArena(aFighterOf(scores, srdItem(item)) to Square(5, 5), aGoblin() to Square(5, 4))

/** The fighter of [scores] with [item] and a goblin 50 feet off, inside the heavy crossbow's normal range. */
private fun aShotAtAGoblinBy(scores: AbilityScores, item: String): DndState =
    anArena(aFighterOf(scores, srdItem(item)) to Square(5, 5), aGoblin() to Square(5, 15))

/** The fighter of [scores] with the made-up Heavy throwing axe and a goblin 15 feet off, inside its normal range. */
private fun aThrowAtAGoblinBy(scores: AbilityScores): DndState =
    anArena(aFighterOf(scores, HEAVY_HURLING_AXE) to Square(5, 5), aGoblin() to Square(5, 2))

/** The edge of [attacker]'s attack roll with [action] at [target]. */
private fun DndState.edgeOf(attacker: ActorId, action: KnownAction.Id, target: ActorId): Edge? =
    attackRoll(attacker, action, target, HEAVY_RULEBOOK, ScriptedDice(listOf(10, 10)))?.edge

/** The edge of the fighter's attack roll with [item] at the goblin. */
private fun DndState.edgeOfTheAttackWith(item: String): Edge? = edgeOf(ActorId.PLAYER, swinging(item), GOBLIN)

/** The edge a judge of the fight gives the fighter's attack with [item] at the goblin before anyone moves. */
private fun DndState.likelyEdgeOfTheAttackWith(item: String): Edge {
    val fighter = actors.getValue(ActorId.PLAYER)
    val known = fighter.knownActions(HEAVY_RULEBOOK).single { it.id == swinging(item) }
    return likelyEdge(fighter, actors.getValue(GOBLIN), known, HEAVY_RULEBOOK)
}

class HeavyTest {
    @Test
    fun `a greatsword swung with strength 12 has disadvantage`() {
        // Given
        val fight = aSwingAtAGoblinBy(abilityScores(strength = 12, dexterity = 15), "greatsword")
        val expected = Edge.Disadvantage

        // When
        val actual = fight.edgeOfTheAttackWith("greatsword")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a greatsword swung with strength 13 and dexterity 8 has neither edge`() {
        // Given
        val fight = aSwingAtAGoblinBy(abilityScores(strength = 13, dexterity = 8), "greatsword")
        val expected = Edge.None

        // When
        val actual = fight.edgeOfTheAttackWith("greatsword")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a warhammer, not heavy, swung with strength 8 has neither edge`() {
        // Given
        val fight = aSwingAtAGoblinBy(abilityScores(strength = 8), "warhammer")
        val expected = Edge.None

        // When
        val actual = fight.edgeOfTheAttackWith("warhammer")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heavy crossbow fired with dexterity 12 has disadvantage`() {
        // Given
        val fight = aShotAtAGoblinBy(abilityScores(strength = 15, dexterity = 12), "heavy-crossbow")
        val expected = Edge.Disadvantage

        // When
        val actual = fight.edgeOfTheAttackWith("heavy-crossbow")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heavy crossbow fired with dexterity 13 and strength 8 has neither edge`() {
        // Given
        val fight = aShotAtAGoblinBy(abilityScores(strength = 8, dexterity = 13), "heavy-crossbow")
        val expected = Edge.None

        // When
        val actual = fight.edgeOfTheAttackWith("heavy-crossbow")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a judge of the fight weighs a greatsword swung with strength 12 at disadvantage`() {
        // Given
        val fight = aSwingAtAGoblinBy(abilityScores(strength = 12, dexterity = 15), "greatsword")
        val expected = Edge.Disadvantage

        // When
        val actual = fight.likelyEdgeOfTheAttackWith("greatsword")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heavy weapon thrown with strength 12 has disadvantage`() {
        // Given
        val fight = aThrowAtAGoblinBy(abilityScores(strength = 12, dexterity = 15))
        val expected = Edge.Disadvantage

        // When
        val actual = fight.edgeOf(ActorId.PLAYER, KnownAction.Id.Thrown(HEAVY_HURLING_AXE), GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's scimitar, a printed attack, has neither edge`() {
        // Given
        val fight = aSwingAtAGoblinBy(abilityScores(strength = 12), "greatsword")
        val expected = Edge.None

        // When
        val actual = fight.edgeOf(GOBLIN, SCIMITAR, ActorId.PLAYER)

        // Then
        assertEquals(expected, actual)
    }
}
