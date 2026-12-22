package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.disease.Disease
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId

// Made-up diseases, played on the fighter (Constitution 15, its save +4) and the rogue beside it (14, +2).

fun aDisease(name: String) = requireNotNull(ContentId.parse("test:disease/$name"))

private fun con(dc: Int) = Disease.Save(Ability.Constitution, Dc.of(dc))

private val HUMANOIDS = setOf(Monster.CreatureType.Humanoid)

/** Caught on a DC 11 save, setting in after a Long Rest with a level of Exhaustion and halved Hit Dice, fought until it is gone. */
val FILTH_FEVER = Disease(
    aDisease("filth-fever"), HUMANOIDS, emptySet(), con(11), 1, Disease.Symptoms(exhaustion = 1, halfHitDice = true),
    Disease.Fight(con(11), failExhaustion = true, successLessens = true, cureAtZero = true),
)

/** A Beast's or Humanoid's, caught on a DC 15 save and blinding at once until magic cures it. */
val EYE_ROT = Disease(
    aDisease("eye-rot"), setOf(Monster.CreatureType.Beast, Monster.CreatureType.Humanoid), emptySet(), con(15), 0,
    Disease.Symptoms(blinded = true), null,
)

/** A Humanoid's but a gnome's, cured after three successes. */
val GIGGLES = Disease(
    aDisease("giggles"), HUMANOIDS, setOf("gnome"), con(10), 1, Disease.Symptoms(exhaustion = 1),
    Disease.Fight(con(13), cureAt = 3),
)

/** Anyone's, cured after three successes in a row, a failure tiring. */
val MUD_POX = Disease(
    aDisease("mud-pox"), null, emptySet(), con(12), 0, Disease.Symptoms(),
    Disease.Fight(con(12), failExhaustion = true, cureAt = 3, streak = true),
)

/** Only a Beast's, caught outright, setting in after two Long Rests. */
val BONE_ACHE = Disease(aDisease("bone-ache"), setOf(Monster.CreatureType.Beast), emptySet(), null, 2, Disease.Symptoms(), null)

/** Anyone's, caught outright with two levels of Exhaustion at once. */
val SURE_THING = Disease(aDisease("sure-thing"), null, emptySet(), null, 0, Disease.Symptoms(exhaustion = 2), null)

/** As [FILTH_FEVER], but its symptoms 1d4 Long Rests away, rolled as it is caught. */
val SLOW_FEVER = FILTH_FEVER.copy(id = aDisease("slow-fever"), onsetDice = DiceExpression.of("1d4"))

/** As [FILTH_FEVER], but while Exhausted a Long Rest gives back no Hit Points and takes no Exhaustion away. */
val SLUM_PLAGUE = FILTH_FEVER.copy(
    id = aDisease("slum-plague"), symptoms = FILTH_FEVER.symptoms.copy(noRestHealing = true, keepExhaustion = true),
)

/** As [GIGGLES], but its level of Exhaustion held until it is cured. */
val CHUCKLES = GIGGLES.copy(id = aDisease("chuckles"), symptoms = GIGGLES.symptoms.copy(holdsExhaustion = true))

/** As [GIGGLES], but while Exhausted damage of a type but Psychic sets off a DC 13 fit of laughter, 1d10 Psychic. */
val HOWLS = GIGGLES.copy(
    id = aDisease("howls"),
    symptoms = GIGGLES.symptoms.copy(laughter = Disease.Laughter(con(13), DiceExpression.of("1d10"), DamageType.Psychic)),
)

val RULEBOOK_WITH_DISEASES: Rulebook = when (
    val result = Rulebook.of(
        listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS,
        SrdItems.catalogue,
        diseases = listOf(FILTH_FEVER, EYE_ROT, GIGGLES, MUD_POX, BONE_ACHE, SURE_THING, SLOW_FEVER, SLUM_PLAGUE, CHUCKLES, HOWLS).associateBy { it.id },
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

val RULES_WITH_DISEASES = DndSystem(RULEBOOK_WITH_DISEASES)

/** [disease] caught, as far along as [onset], [saved], [failed] and [streak] say. */
fun infected(disease: Disease, onset: Int = 0, saved: Int = 0, failed: Int = 0, streak: Int = 0) =
    Actor.Infection(disease.id, onset, saved, failed, streak)

/** The fighter, Exhausted [exhaustion] levels, with [diseases], at [hp] when given. */
fun aSickFighter(exhaustion: Int = 0, vararg diseases: Actor.Infection, hp: Int? = null): DndState =
    aRunAs(SRD_FIGHTER, RULES_WITH_DISEASES).withPlayer {
        it.copy(exhaustion = Actor.Exhaustion.of(exhaustion), diseases = diseases.toList(), hp = hp ?: it.hp)
    }

/** The Blinded [disease] leaves on [bearer] until it is cured. */
fun blindedBy(disease: Disease, bearer: ActorId) = ActiveEffect(
    ActiveEffect.Source.ofDisease(disease.id), bearer, ActiveEffect.What.Has(Condition.Blinded), ActiveEffect.Lasts.UntilEnded,
    lingers = ActiveEffect.Lingers.UntilCured,
)
