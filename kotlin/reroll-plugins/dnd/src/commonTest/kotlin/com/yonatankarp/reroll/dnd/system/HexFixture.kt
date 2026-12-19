package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.PALADIN
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.WARLOCK
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.spellcasting.DIVINE_FAVOR
import com.yonatankarp.reroll.dnd.spellcasting.ELDRITCH_BLAST
import com.yonatankarp.reroll.dnd.spellcasting.HEX
import com.yonatankarp.reroll.dnd.spellcasting.POISON_SPRAY
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.decision.Option

// A human acolyte warlock companion knowing Eldritch Blast, Poison Spray and Hex (Charisma 17, Constitution 15, 10 Hit
// Points, a dagger, a light crossbow and studded leather), and a human sage paladin companion knowing Divine Favor
// (Strength 17, 12 Hit Points, a battleaxe, a heavy crossbow, chain mail and a shield), each on 5,5 taking its turn
// first, with goblin warriors where the test says and the player, the fighter, far off on 20,20.

/** The warlock's build, knowing Hex. */
val HEXING_WARLOCK = buildOf(
    abilityScores(8, 13, 15, 10, 12, 15), ACOLYTE, mapOf(Ability.Charisma to 2, Ability.Wisdom to 1),
    listOf(level(WARLOCK, spells(ELDRITCH_BLAST, POISON_SPRAY, HEX))),
).built()

/** The paladin's build, knowing Divine Favor. */
val FAVORED_PALADIN = buildOf(
    abilityScores(15, 12, 13, 8, 10, 14), SAGE, mapOf(Ability.Constitution to 2, Ability.Wisdom to 1),
    listOf(level(PALADIN, spells(DIVINE_FAVOR))),
).built()

/** The rules with the fighter pregen, every SRD weapon and armour, and the goblins. */
val HEX_RULEBOOK: Rulebook =
    when (val result = Rulebook.of(listOf(SRD_FIGHTER), EVERY_SRD_ARMOUR, EVERY_SRD_WEAPON, SRD_SHIELDS, SRD_MONSTERS, SrdItems.catalogue)) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

val HEX_RULES = DndSystem(HEX_RULEBOOK)

/** What the party's judge weighs [choice] worth to the creature whose turn it is, by [HEX_RULES]. */
fun DndState.worthUnderHex(choice: TurnChoice): Double? {
    val actor = actors.getValue(checkNotNull(combat).current)
    return Judge(this, actor, HEX_RULEBOOK).worth(actor, choice)
}

/** What the policy answers on the turn this fight is on, by [HEX_RULES]. */
fun DndState.answerUnderHex(): Option.Id = HEX_RULES.policy(requireNotNull(HEX_RULES.nextDecision(this)), this, noDice())

/** The ids of the options this turn offers, by [HEX_RULES], that begin with [key]. */
fun DndState.offeredUnderHex(key: String): List<String> =
    checkNotNull(HEX_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith(key) }

/** Hex as the source of what it leaves. */
val HEXING: ActiveEffect.Source = ActiveEffect.Source.of("spell:srd52:spell/hex")

/** Divine Favor as the source of what it leaves. */
val FAVORING: ActiveEffect.Source = ActiveEffect.Source.of("spell:srd52:spell/divine-favor")

/** The warlock as companion, having spent [spent], concentrating on [concentratingOn], with [budget] of its turn left. */
fun aHexingWarlock(
    spent: Actor.Spent = Actor.Spent.Nothing,
    concentratingOn: ActiveEffect.Source? = null,
    budget: Actor.Budget = Actor.Budget.Whole,
    effects: List<ActiveEffect> = emptyList(),
): Actor = aWarlock(HEXING_WARLOCK).copy(spent = spent, concentratingOn = concentratingOn, budget = budget, effects = effects)

/** The warlock having spent its one slot on Hex, concentrating on it. */
fun aWarlockHexing(budget: Actor.Budget = Actor.Budget.Whole): Actor =
    aHexingWarlock(Actor.Spent(mapOf(Actor.Resource.SpellSlot(1) to 1)), HEXING, budget)

/** The paladin as companion at 12 Hit Points, with [effects] on it, having spent [spent]. */
fun aFavoredPaladin(effects: List<ActiveEffect> = emptyList(), spent: Actor.Spent = Actor.Spent.Nothing): Actor = aCompanion(
    build = FAVORED_PALADIN, hp = 12, carrying = items("battleaxe", "heavy-crossbow", "chain-mail", "shield"), effects = effects,
    spent = spent,
)

/** What the warlock's Hex leaves on a foe cast in round [round]: 1d6 Necrotic on its hits, an hour at most. */
fun hexedInRound(round: Int = 1): ActiveEffect = ActiveEffect(
    HEXING, ALLY, ActiveEffect.What.Changes(Modifier.Marked(DiceExpression.of("1d6"), DamageType.Necrotic)),
    ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(ALLY, round + 600),
)

/** The Disadvantage the warlock's Hex cast in round [round] puts on a foe's checks with [ability]. */
fun hinderedInRound(ability: Ability, round: Int = 1): ActiveEffect = ActiveEffect(
    HEXING, ALLY, ActiveEffect.What.Changes(Modifier.DisadvantageOnChecksWith(ability)),
    ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(ALLY, round + 600),
)

/** What the paladin's Divine Favor cast in the first round leaves on it: 1d4 Radiant on its weapon hits for a minute. */
val FAVORED = ActiveEffect(
    FAVORING, ALLY, ActiveEffect.What.Changes(Modifier.Favored(DiceExpression.of("1d4"), DamageType.Radiant)),
    ActiveEffect.Lasts.UntilEnded, ActiveEffect.RunsOut(ALLY, 11),
)
