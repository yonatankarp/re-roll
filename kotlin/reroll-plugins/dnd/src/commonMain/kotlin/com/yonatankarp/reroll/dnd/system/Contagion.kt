package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.disease.Disease
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.exhaustionEvents
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// Diseases: caught on exposure, their symptoms setting in after as many Long Rests as they take, then fought off with a
// save after each Long Rest.
// shortcut: the days a disease takes pass as Long Rests, so its 1d4 days are 1d4 Long Rests to onset and its dawn saves
// come after each Long Rest; it does not spread from one member of the party to another. Upgrade with a clock of days.

/**
 * The party's living characters, or the player's alone, exposed to [contagion]'s disease, in the order they joined: each
 * that can catch it makes the save the source gives, or the disease's own, if there is one, and on a failure catches it, the Long Rests to its symptoms rolled
 * where the disease rolls them, its symptoms setting in at once when it takes no Long Rest to.
 */
internal fun DndState.exposedTo(contagion: DndEffect.Contagion, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val disease = rulebook.diseaseNamed(contagion.disease)
    return actors.values
        .filter { it.side == Actor.Side.Party && it.monster == null && !it.isDead }
        .filter { contagion.who == DndEffect.Contagion.Who.Party || it.id == ActorId.PLAYER }
        .filter { it.canCatch(disease) }
        .flatMap { member ->
            val save = (contagion.save ?: disease.caught)?.let { member.rollSave(it.ability, it.dc, this, rulebook, dice) }
            val rolled = listOfNotNull(save?.rolled).map { Occurrence.Own(it) }
            if (save?.saved == true) return@flatMap rolled
            val infection = Actor.Infection(disease.id, disease.onsetDice?.roll(dice, 1) ?: disease.onsetRests)
            val symptoms = if (infection.onset == 0) member.symptomsOf(disease) else emptyList()
            rolled + Occurrence.Own(DndEvent.DiseaseCaught(member.id, infection)) + symptoms
        }
}

/**
 * After a Long Rest, what each disease the member [id] has does, one after another, the member as the rest and the
 * diseases before left it: one whose symptoms have not set in comes a Long Rest nearer to them, as the days pass, and
 * they set in once none is left; one whose symptoms have is fought with its save, only where the member [rested], a
 * success counted and a failure ending the successes in a row, the save's Exhaustion given or taken, and cured once it
 * has been fought off, the Exhaustion it held until then taken away.
 */
internal fun DndState.diseasesAfterLongRest(id: ActorId, rested: Boolean, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val events = mutableListOf<Occurrence<DndEvent>>()
    actors.getValue(id).diseases.forEach { infection ->
        val state = afterOwn(events)
        val now = state.actors.getValue(id).takeUnless { it.isDead } ?: return events
        if (infection.onset > 0 || rested) {
            events += now.foughtAfterLongRest(infection, rulebook.diseaseNamed(infection.disease), state, rulebook, dice)
        }
    }
    return events
}

// What one [infection] of [disease] does after a Long Rest.
private fun Actor.foughtAfterLongRest(
    infection: Actor.Infection,
    disease: Disease,
    state: DndState,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    if (infection.onset > 0) {
        val nearer = infection.copy(onset = infection.onset - 1)
        val symptoms = if (nearer.onset == 0) symptomsOf(disease) else emptyList()
        return listOf(Occurrence.Own(DndEvent.DiseaseChanged(id, nearer))) + symptoms
    }
    val fight = disease.fight ?: return listOf(Occurrence.Own(DndEvent.DiseaseChanged(id, infection)))
    val save = rollSave(fight.save.ability, fight.save.dc, state, rulebook, dice)
    val events = listOfNotNull(save.rolled).map { Occurrence.Own(it) }.toMutableList<Occurrence<DndEvent>>()
    var levels = exhaustion.levels
    val fought = if (save.saved) {
        if (fight.successLessens && levels > 0) {
            levels -= 1
            events += Occurrence.Own(DndEvent.ExhaustionChanged(id, -1))
        }
        infection.copy(saved = infection.saved + 1, streak = infection.streak + 1)
    } else {
        if (fight.failExhaustion) {
            events += exhaustionEvents(1)
            levels += 1
        }
        infection.copy(failed = infection.failed + 1, streak = 0)
    }
    val successes = if (fight.streak) fought.streak else fought.saved
    val cured = fight.cureAt?.let { successes >= it } == true || fight.cureAtZero && levels <= 0
    if (!cured) return events + Occurrence.Own(DndEvent.DiseaseChanged(id, fought))
    val held = minOf(levels, disease.symptoms.exhaustion).takeIf { disease.symptoms.holdsExhaustion && it > 0 }
    return events + listOfNotNull(held?.let { DndEvent.ExhaustionChanged(id, -it) }, DndEvent.DiseaseCured(id, disease.id))
        .map { Occurrence.Own(it) }
}

/** What a Long Rest leaves of what it would give back: the Hit Points lost when [hp], the Exhaustion when [exhaustion]. */
internal data class Kept(val hp: Boolean, val exhaustion: Boolean)

/**
 * What this creature's diseases whose symptoms have set in keep of a Long Rest while it is Exhausted: its Hit Points
 * lost where one gives no healing from a rest, and its Exhaustion where one keeps it or where the levels are no more
 * than the ones diseases hold until they are cured.
 */
internal fun Actor.keptOfLongRest(rulebook: Rulebook): Kept {
    val symptoms = diseases.filter { it.onset == 0 }.map { rulebook.diseaseNamed(it.disease).symptoms }
    val levels = exhaustion.levels
    val held = symptoms.filter { it.holdsExhaustion }.sumOf { it.exhaustion }
    return Kept(
        hp = levels > 0 && symptoms.any { it.noRestHealing },
        exhaustion = levels > 0 && (symptoms.any { it.keepExhaustion } || levels <= held),
    )
}

/** Whether a Hit Point Die heals this creature half as much: it is Exhausted, and a disease's symptoms say so. */
internal fun Actor.halvesHitDice(rulebook: Rulebook): Boolean = exhaustion.levels > 0 &&
    diseases.any { it.onset == 0 && rulebook.diseaseNamed(it.disease).symptoms.halfHitDice }

/**
 * Whether this character can catch [disease]: of a kind it catches, by its species' creature type (a Humanoid where
 * the species gives none), of no species immune to it, and not sick with it already.
 */
private fun Actor.canCatch(disease: Disease): Boolean =
    (disease.catchers == null || (build?.species?.creatureType ?: CreatureType.Humanoid) in disease.catchers) &&
        build?.species?.id?.name !in disease.immuneSpecies &&
        diseases.none { it.disease == disease.id }

/** [disease]'s symptoms setting in on this creature: its levels of Exhaustion, then Blinded until it is cured. */
private fun Actor.symptomsOf(disease: Disease): List<Occurrence<DndEvent>> {
    val tired = if (disease.symptoms.exhaustion > 0) exhaustionEvents(disease.symptoms.exhaustion) else emptyList()
    val blinded = ActiveEffect(
        ActiveEffect.Source.ofDisease(disease.id), id, ActiveEffect.What.Has(Condition.Blinded), ActiveEffect.Lasts.UntilEnded,
        lingers = ActiveEffect.Lingers.UntilCured,
    )
    return tired + listOfNotNull(Occurrence.Own(DndEvent.EffectAdded(id, blinded)).takeIf { disease.symptoms.blinded })
}

/** The disease [id] names: the content holds every disease a story exposes the party to, and every one caught. */
private fun Rulebook.diseaseNamed(id: ContentId): Disease =
    checkNotNull(disease(id)) { "No disease $id in the content" }

/**
 * The fits of laughter damage of [types] sets off on this creature while it is Exhausted: one for each disease whose
 * symptoms have set in with laughter, where the damage is of a type but the laughter's own.
 */
internal fun Actor.laughters(types: Set<DamageType>, rulebook: Rulebook): List<Pair<ContentId, Disease.Laughter>> =
    if (isDead || exhaustion.levels <= 0) {
        emptyList()
    } else {
        diseases.filter { it.onset == 0 }.mapNotNull { infection ->
            val laughter = rulebook.diseaseNamed(infection.disease).symptoms.laughter
            laughter?.takeIf { types.any { it != laughter.type } }?.let { infection.disease to it }
        }
    }

/**
 * [target]'s fits of laughter as damage of [types] hurts it in a fight, one after another: each its save, and on a
 * failure the laughter's damage, which sets off no laughter, and Incapacitated, saved against at the end of each of its
 * turns, until a minute has passed (outside a fight that minute passes at once).
 */
internal fun DndState.laughed(target: ActorId, types: Set<DamageType>, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val events = mutableListOf<Occurrence<DndEvent>>()
    actors.getValue(target).laughters(types, rulebook).forEach { (disease, laughter) ->
        val now = afterOwn(events)
        val laughing = now.actors.getValue(target).takeUnless { it.isDead } ?: return events
        val save = laughing.rollSave(laughter.save.ability, laughter.save.dc, now, rulebook, dice)
        events += listOfNotNull(save.rolled).map { Occurrence.Own(it) }
        if (save.saved) return@forEach
        val hurt = now.dealt(target, mapOf(laughter.type to laughter.damage.roll(dice, 1)), critical = false, rulebook, dice, laughs = false)
        val incapacitated = combat?.let { fight ->
            ActiveEffect(
                ActiveEffect.Source.ofDisease(disease), target, ActiveEffect.What.Has(Condition.Incapacitated), ActiveEffect.Lasts.UntilEnded,
                runsOut = ActiveEffect.RunsOut(target, fight.round + ROUNDS_A_MINUTE),
                repeats = ActiveEffect.RepeatedSave(laughter.save.ability, laughter.save.dc),
            )
        }
        events += hurt + listOfNotNull(incapacitated?.let { Occurrence.Own(DndEvent.EffectAdded(target, it)) })
    }
    return events
}
