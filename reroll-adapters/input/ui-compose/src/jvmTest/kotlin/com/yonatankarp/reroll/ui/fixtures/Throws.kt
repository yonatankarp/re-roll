package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.kernel.decision.Option

/** The wizard's turn's option that throws a dagger at the goblin chief, as recorded. */
val THROW_THE_DAGGER = Option.Id("throw:srd52:item/dagger|rearguard:chief-1")

/** The wizard's own dagger thrown at the goblin chief, landing on 13: a hit, as the fight on the road recorded it. */
val THE_DAGGER_THROWN = aDaggerThrown(13, "13 + 6 = 19 vs AC 17", Roll.Outcome.Hit, said = "Corin Vale's Throw Dagger strikes Goblin Chief.")

/** The wizard's dagger landing on its highest face. */
val A_CRITICAL_DAGGER = aDaggerThrown(
    20, "20 + 6 = 26 vs AC 17, natural 20", Roll.Outcome.Hit,
    Roll.Verdict.Perfect, "A perfect blow. Corin Vale's Throw Dagger tears into Goblin Chief.",
)

/** The wizard's dagger landing on its lowest face. */
val A_FUMBLED_DAGGER = aDaggerThrown(
    1, "1 + 6 = 7 vs AC 17, natural 1", Roll.Outcome.Miss, Roll.Verdict.Lost, "Goblin Chief turns Corin Vale's Throw Dagger aside.",
)

/** The wizard's dagger thrown with Advantage: the 17 kept, the 5 rolled beside it set aside. */
val A_DAGGER_WITH_ADVANTAGE = aDaggerThrown(
    17, "17 + 6 = 23 vs AC 17", Roll.Outcome.Hit,
    said = "Goblin Chief takes Corin Vale's Throw Dagger.", setAside = Roll.Kept(20, 5),
)

/** The goblin chief's scimitar swung at Tobin, a foe's roll, as recorded. */
val THE_CHIEFS_SWING = Roll(
    "Goblin Chief", "Scimitar → Tobin", "12 + 4 = 16 vs AC 18", Roll.Outcome.Miss, Roll.Kept(20, 12), foe = true,
    bonus = 4, verdict = Roll.Verdict.Lost, said = "Goblin Chief's Scimitar finds only air.",
)

/** Oren's crossbow shot at the goblin chief, a companion's roll, as recorded. */
val ORENS_SHOT = Roll("Oren", "Heavy Crossbow → Goblin Chief", "5 + 5 = 10 vs AC 15", Roll.Outcome.Miss, Roll.Kept(20, 5))

/** The damage the wizard's dagger did, which no die is thrown for on the table. */
val THE_DAGGERS_DAMAGE = Roll("Goblin Chief", "Damage taken", "4 piercing", Roll.Outcome.None, foe = true)

/**
 * The wizard's dagger thrown at the goblin chief, landing on [face] with 6 added, with [math] and the [outcome] it had,
 * the [verdict] it came to for the party and what the DM [said] of it.
 */
fun aDaggerThrown(
    face: Int,
    math: String,
    outcome: Roll.Outcome,
    verdict: Roll.Verdict = Roll.Verdict.Gained,
    said: String? = null,
    setAside: Roll.Kept? = null,
): Roll = Roll(
    "Corin Vale", "Throw Dagger → Goblin Chief", math, outcome, Roll.Kept(20, face), mine = true, setAside = setAside,
    bonus = 6, verdict = verdict, said = said,
)

/**
 * A walk standing in the fight on the road at the wizard's turn, as [aWalkInTheFight] has it, where throwing the dagger
 * at the goblin chief, there or again on the page it comes to, makes the [rolled] rolls; an answer is taken back
 * where [forgiving].
 */
fun aThrowInTheFight(rolled: List<Roll>, forgiving: Boolean = false): Walk {
    val fight = aWalkInTheFight()
    val turn = fight.stops.values.single()
    val throws = turn.copy(ways = mapOf(THROW_THE_DAGGER to THE_THROW_TAKEN))
    return fight.copy(stops = mapOf(fight.at to throws, THE_THROW_TAKEN to throws.copy(rolled = rolled)), forgiving = forgiving)
}

/** The page the dagger's throw comes to in [aThrowInTheFight], its words the turn's. */
const val THE_THROW_TAKEN = "thrown"
