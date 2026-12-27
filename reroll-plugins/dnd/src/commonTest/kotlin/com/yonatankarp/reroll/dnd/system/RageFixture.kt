package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.BARBARIAN
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.barbarianFromTheFighter
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.weaponMastery
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.feature.RAGE
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

// A level 1 barbarian made from the fighter pregen (Strength 17, Dexterity 13, Constitution 15), at 15 Hit Points, with
// a longsword, a shortbow, a dagger and scale mail, as the player on 5,5 beside a goblin warrior on 5,4.

/** The barbarian as a pregen, for the player to be. */
val SRD_BARBARIAN = pregen(
    "barbarian", "Human Barbarian", barbarianFromTheFighter().built(), "longsword", "shortbow", "dagger", "scale-mail",
)

/** The barbarian's Rage, on itself. */
val RAGING = TurnChoice.UseFeature(ActorId.PLAYER, RAGE.id, 0, "Rage")

val RAGE_OPTION = Option(Option.Id("feature:srd52:feature/rage:0|player"), "Rage")

val RAGE_SOURCE: ActiveEffect.Source = ActiveEffect.Source.of("feature:srd52:feature/rage:0")

/** The barbarian at 15 Hit Points with [effects] on it, [budget] of its turn left, having spent [spent]. */
fun aBarbarian(
    vararg effects: ActiveEffect,
    budget: Actor.Budget = Actor.Budget.Whole,
    spent: Actor.Spent = Actor.Spent.Nothing,
): Actor = thePlayer(SRD_BARBARIAN, effects.toList(), hp = 15).copy(budget = budget, spent = spent)

/** The barbarian with its Strength at 12 and its Dexterity at 16, so its dagger goes by Dexterity. */
fun aDexterousBarbarian(vararg effects: ActiveEffect): Actor = aBarbarian(*effects).copy(
    build = buildOf(
        abilityScores(10, 16, 14, 8, 12, 10), SOLDIER, mapOf(Ability.Strength to 2, Ability.Constitution to 1),
        listOf(level(BARBARIAN, skills(Skill.Athletics, Skill.Intimidation), weaponMastery("longsword", "handaxe"))),
    ).built(),
)

/** [barbarian] on 5,5 beside [goblin] on 5,4, the barbarian's turn. */
fun aGoblinBesideTheBarbarian(barbarian: Actor = aBarbarian(), goblin: Actor = aGoblin()): DndState =
    anArena(barbarian to Square(5, 5), goblin to Square(5, 4))

/**
 * What Rage leaves on the barbarian, each change in its order, lasting [lasts] (until the end of its next turn as it is
 * taken), extended turn by turn, and running out as its turn comes round in [round].
 */
fun raged(round: Int, lasts: ActiveEffect.Lasts = ActiveEffect.Lasts.UntilCastersNextTurnEnds): List<ActiveEffect> = listOf(
    Modifier.Resists(DamageType.Bludgeoning),
    Modifier.Resists(DamageType.Piercing),
    Modifier.Resists(DamageType.Slashing),
    Modifier.DamageBonus(Ability.Strength, 2),
    Modifier.AdvantageOnChecksWith(Ability.Strength),
    Modifier.AdvantageOnSavesWith(Ability.Strength),
    Modifier.NoSpells,
).map { modifier ->
    ActiveEffect(
        RAGE_SOURCE, ActorId.PLAYER, ActiveEffect.What.Changes(modifier), lasts, ActiveEffect.RunsOut(ActorId.PLAYER, round),
        extendable = true,
    )
}

/** Bless's die on attack rolls, from a cleric's Bless, an effect that has nothing to do with Rage. */
val BLESSED_BY_A_CLERIC = ActiveEffect(
    BLESSING, ActorId("c9"), ActiveEffect.What.Changes(Modifier.Adds(RollBonus(RollBonus.Roll.AttackRolls, DiceExpression.of("1d4")))),
    ActiveEffect.Lasts.WhileConcentrating,
)

/** [bonus] more damage on Strength weapon attacks, from [source]. */
fun moreDamageFrom(source: String, bonus: Int) = ActiveEffect(
    ActiveEffect.Source.of(source), ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.DamageBonus(Ability.Strength, bonus)),
    ActiveEffect.Lasts.UntilEnded,
)
