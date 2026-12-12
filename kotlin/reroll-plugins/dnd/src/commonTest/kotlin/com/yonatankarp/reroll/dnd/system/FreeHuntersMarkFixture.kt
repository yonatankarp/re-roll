package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Skill.Athletics
import com.yonatankarp.reroll.dnd.ability.Skill.Investigation
import com.yonatankarp.reroll.dnd.ability.Skill.Nature
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CRIMINAL
import com.yonatankarp.reroll.dnd.character.FAVORED_ENEMY_RANGER
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.weaponMastery
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.HUNTERS_MARK
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

// The first companion drawn as a level 1 orc ranger with Favored Enemy, which always has Hunter's Mark prepared and
// casts it twice without a slot: Dexterity 17, Wisdom 14, the rapier and the heavy crossbow, scale mail and a shield,
// 12 Hit Points, as the player on 5,5; a goblin warrior beside it on 5,4 and another on 9,5.

/** The ranger with Favored Enemy as a pregen, for the player to be. */
val SRD_FAVORED_RANGER = pregen(
    "favored-ranger", "Orc Ranger",
    buildOf(
        abilityScores(8, 15, 13, 10, 14, 12), CRIMINAL, mapOf(Dexterity to 2, Constitution to 1),
        listOf(level(FAVORED_ENEMY_RANGER, skills(Athletics, Investigation, Nature), weaponMastery("rapier", "heavy-crossbow"))),
        species = ORC,
    ).built(),
    "rapier", "heavy-crossbow", "scale-mail", "shield",
)

/** The same ranger having learned Cure Wounds besides. */
val SRD_HEALING_FAVORED_RANGER = pregen(
    "healing-favored-ranger", "Orc Ranger",
    buildOf(
        abilityScores(8, 15, 13, 10, 14, 12), CRIMINAL, mapOf(Dexterity to 2, Constitution to 1),
        listOf(
            level(
                FAVORED_ENEMY_RANGER, skills(Athletics, Investigation, Nature), weaponMastery("rapier", "heavy-crossbow"),
                spells(CURE_WOUNDS),
            ),
        ),
        species = ORC,
    ).built(),
    "rapier", "heavy-crossbow", "scale-mail", "shield",
)

/** The rulebook with the ranger with Favored Enemy, every SRD weapon and armour, and the goblins. */
val FAVORED_RANGER_RULEBOOK: Rulebook =
    when (
        val result = Rulebook.of(
            listOf(SRD_FAVORED_RANGER, SRD_HEALING_FAVORED_RANGER), EVERY_SRD_ARMOUR, EVERY_SRD_WEAPON, SRD_SHIELDS, SRD_MONSTERS, SrdItems.catalogue,
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

val FAVORED_RANGER_RULES = DndSystem(FAVORED_RANGER_RULEBOOK)

/** Hunter's Mark cast without a slot, as the source of what it leaves. */
val MARKING_FREELY: ActiveEffect.Source = ActiveEffect.Source.of("spell:srd52:spell/hunter-s-mark:free")

/** What the ranger's Hunter's Mark cast without a slot leaves on a foe in the first round. */
val MARKED_FREELY = ActiveEffect(
    MARKING_FREELY, ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.Marked(DiceExpression.of("1d6"), DamageType.Force)),
    ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(ActorId.PLAYER, 601),
)

/** The ranger with Favored Enemy at 12 Hit Points, having spent [spent], concentrating on [concentratingOn]. */
fun aFavoredRanger(spent: Actor.Spent = Actor.Spent.Nothing, concentratingOn: ActiveEffect.Source? = null): Actor =
    thePlayer(SRD_FAVORED_RANGER, hp = 12).copy(spent = spent, concentratingOn = concentratingOn)

/** [ranger] on 5,5 beside [goblin] on 5,4, [other] on 9,5, the ranger's turn. */
fun theFavoredRangerBesideTheGoblins(
    ranger: Actor = aFavoredRanger(),
    goblin: Actor = aGoblin(),
    other: Actor = aGoblin(GOBLIN_2),
): DndState = anArena(ranger to Square(5, 5), goblin to Square(5, 4), other to Square(9, 5))

/** The ranger having marked the goblin beside it with a use of Favored Enemy, on its next turn. */
fun theFavoredRangerAndItsFreelyMarkedGoblin(): DndState = theFavoredRangerBesideTheGoblins(
    aFavoredRanger(usesSpent("favored-enemy" to 1), MARKING_FREELY), aGoblin(effects = listOf(MARKED_FREELY)),
)

/** What [choice] is worth to the creature whose turn it is, as the rules of the ranger with Favored Enemy weigh it. */
fun DndState.worthToTheFavoredRanger(choice: TurnChoice): Double? {
    val actor = actors.getValue(checkNotNull(combat).current)
    return Judge(this, actor, FAVORED_RANGER_RULEBOOK).worth(actor, choice)
}

/** What the policy answers on the turn this fight is on, by the rules of the ranger with Favored Enemy. */
fun DndState.favoredRangersAnswer(): Option.Id =
    FAVORED_RANGER_RULES.decidePolicy(requireNotNull(FAVORED_RANGER_RULES.nextDecision(this)), this, noDice())

/** The ids of the ways to cast Hunter's Mark, or [also], the turn this fight is on offers, in their order. */
fun DndState.huntersMarksOffered(also: String = "hunter-s-mark"): List<String> =
    requireNotNull(FAVORED_RANGER_RULES.nextDecision(this)).options.map { it.id.value }.filter { "hunter-s-mark" in it || also in it }
