package com.yonatankarp.reroll.dnd.view.card

import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.HitPointsChoice
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.maxHp
import com.yonatankarp.reroll.dnd.system.numbers
import com.yonatankarp.reroll.dnd.view.creation.classPicture
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.nameOn
import com.yonatankarp.reroll.dnd.view.words.words
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.log.Telling
import com.yonatankarp.reroll.run.turn.Pending

private typealias Said = Telling.Said<DndState, DndEvent>

/**
 * What the last answer brought about, as a card above the choices: the party going up a level, "Level up!", a fanfare
 * where the answer awarded it, a row for each member with the level reached, its class, its Hit Point maximum, the
 * features and spell slots the level gave and what was picked for it; or else a rest taken, a row for each member with
 * its Hit Points, what the rest healed of them, the Hit Dice a Short Rest spent and left, and what came back, and for
 * each living member at 0 Hit Points, that it gained nothing. The player's row comes first. None for anything else.
 */
internal class Moments(private val rulebook: Rulebook, private val names: Names) {
    fun of(said: List<Said>): Card? = levelUp(said) ?: rested(said)

    private fun levelUp(said: List<Said>): Card? {
        val rows = said.mapNotNull { told -> (told.own as? DndEvent.CharacterAdvanced)?.let { advanced(it, told.before) } }
        // Only the answer that awarded the level celebrates it: the player's last pick, which takes their own level after,
        // shows it plainly, so the fanfare is heard once for the party's level.
        val awarded = said.any { it.own is DndEvent.XpAwarded }
        return if (rows.isEmpty()) null else Card.of("Level up!", null, null, rows.playerFirst(), fanfare = awarded)
    }

    /**
     * "Level up!" while the player picks what their level gives, or how it takes its Hit Points: the player's level the
     * last answer finished, if it did, and their row choosing, "Wren reaches level 2" over "Cleric · choosing a spell", then a row for each companion
     * who took the level being picked, done. A fanfare only on the answer that awarded the levels, so it is heard once
     * an award however many levels and picks it asks; else as [of] the answer alone.
     */
    fun of(said: List<Said>, pending: Pending<DndFrame, DndResume>, state: DndState): Card? {
        val resume = (pending as? Pending.OfSystem)?.decision?.resume
        val actor = (resume as? LevelChoice)?.actor ?: (resume as? HitPointsChoice)?.actor ?: return of(said)
        val player = state.actors[actor] ?: return null
        val build = player.build ?: return null
        val characterClass = build.levels.last().characterClass
        val (level, picking) = when (resume) {
            is LevelChoice -> resume.level.value to choosing(resume.choice)
            // The level the Hit Points are for: the next of the class it goes up in.
            else -> build.classLevels.getValue(characterClass.id).value + 1 to "Hit Points"
        }
        val finished = said.mapNotNull { told ->
            (told.own as? DndEvent.CharacterAdvanced)?.takeIf { it.actor == actor }?.let { advanced(it, told.before) }
        }.map { (id, member) -> id to member.copy(step = Card.Member.Step.Done) }
        // The party goes up together, so a companion one level above the player has taken the level the player is picking for.
        val done = state.actors.values.filter { it.id != actor && it.build?.level?.value == build.level.value + 1 }
            .mapNotNull { companion -> levelled(companion, state)?.let { companion.id to it.copy(step = Card.Member.Step.Done) } }
        val name = names.of(actor, state)
        val note = listOfNotNull(names.nameOf(characterClass.id.content), "choosing $picking").joinToString(" · ")
        val chooser = Card.Member(name, "$name reaches level $level", null, null, note, classPicture(characterClass.id.content.name), Card.Member.Step.Choosing)
        val awarded = said.any { it.own is DndEvent.XpAwarded }
        return Card.of("Level up!", null, null, (finished + (actor to chooser) + done).playerFirst(), fanfare = awarded)
    }

    /** The row of [actor], a companion already up a level, as its [CharacterAdvanced][DndEvent.CharacterAdvanced] told it. */
    private fun levelled(actor: Actor, state: DndState): Card.Member? {
        val build = actor.build ?: return null
        val before = CharacterBuild.of(build.base, build.species, build.background, build.backgroundIncrease, build.levels.dropLast(1))
        val was = (before as? CharacterBuild.Result.Built)?.build ?: return null
        return row(actor.id, build.levels.last(), was, actor, state)
    }

    /** What a level's [choice] picks, "a spell". */
    private fun choosing(choice: CharacterClass.Choice): String = when (choice) {
        CharacterClass.Choice.Subclass -> "a subclass"
        is CharacterClass.Choice.Cantrips -> "a cantrip"
        is CharacterClass.Choice.Spells -> "a spell"
        is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise -> "a skill"
        is CharacterClass.Choice.WeaponMastery -> "a weapon to master"
        is CharacterClass.Choice.FightingStyle, is CharacterClass.Choice.GeneralFeat -> "a feat"
        is CharacterClass.Choice.AbilityIncrease -> "an ability to increase"
        is CharacterClass.Choice.Variant -> "an option for ${choice.feature.name}"
        is CharacterClass.Choice.Invocations -> "an option"
        is CharacterClass.Choice.SpellsFrom -> if (choice.from.all { it.level.isCantrip }) "a cantrip" else "a spell"
    }

    /** "Ash reaches level 2", over "Fighter · 20 Hit Points · Action Surge, Tactical Mind". */
    private fun advanced(event: DndEvent.CharacterAdvanced, before: DndState): Pair<ActorId, Card.Member>? {
        val build = before.actors[event.actor]?.build ?: return null
        val now = before.apply(event).actors.getValue(event.actor)
        return event.actor to row(event.actor, event.entry, build, now, before)
    }

    /** The row of [id], whose [build] took [entry] and who now stands as [now]. */
    private fun row(id: ActorId, entry: CharacterBuild.LevelEntry, build: CharacterBuild, now: Actor, before: DndState): Card.Member {
        val grown = checkNotNull(now.build) { "A character advanced keeps its build" }
        val characterClass = entry.characterClass
        val level = grown.classLevels.getValue(characterClass.id)
        val features = grown.granted.filter { feature -> build.granted.none { it.id == feature.id } }.map { it.nameOn(grown) }
        val gained = (features + entry.answers.flatMap(::picked) + increased(entry.answers)).distinct() + slotsGained(build, grown)
        val note = listOfNotNull(
            names.nameOf(characterClass.id.content),
            "${now.maxHp(rulebook)} Hit Points",
            gained.takeIf { it.isNotEmpty() }?.joinToString(", "),
        ).joinToString(" · ")
        val name = names.of(id, before)
        return Card.Member(name, "$name reaches level ${level.value}", null, null, note, classPicture(characterClass.id.content.name))
    }

    /** "3 level 1 spell slots": each level of slot the build has more of than before, by how many it has now. */
    private fun slotsGained(before: CharacterBuild, after: CharacterBuild): List<String> =
        after.spellSlots.counts.mapIndexedNotNull { index, count ->
            if (count > before.spellSlots.counts.getOrElse(index) { 0 }) "$count level ${index + 1} spell slot${plural(count)}" else null
        }

    /** What a level's [answer] picked, by name; its ability increases are told together ([increased]). */
    private fun picked(answer: CharacterBuild.Answer): List<String> = when (answer) {
        is CharacterBuild.Answer.Skills -> answer.values.map { it.words }
        is CharacterBuild.Answer.Expertise -> answer.values.map { "${it.words} expertise" }
        is CharacterBuild.Answer.Spells -> answer.spells.map { names.nameOf(it.id.content) }
        is CharacterBuild.Answer.Subclass -> listOf(answer.subclass.name)
        is CharacterBuild.Answer.Feats -> answer.feats.map { names.nameOf(it.id.content) }
        is CharacterBuild.Answer.Variant -> listOf(answer.variant.name)
        is CharacterBuild.Answer.Invocation -> listOf(answer.invocation.feature.name)
        is CharacterBuild.Answer.Lineage -> listOf(answer.lineage.name)
        is CharacterBuild.Answer.SpellAbility -> listOf("${answer.ability.words} for spells")
        is CharacterBuild.Answer.WeaponMastery -> answer.weapons.map { "${names.nameOf(it)} mastery" }
        is CharacterBuild.Answer.Abilities -> emptyList()
    }

    /** "+2 Strength": what [answers] raised, each ability once with its increases summed, as two +1s to one ability. */
    private fun increased(answers: List<CharacterBuild.Answer>): List<String> =
        answers.filterIsInstance<CharacterBuild.Answer.Abilities>().flatMap { it.increases.entries }
            .groupBy({ it.key }, { it.value }).map { (ability, amounts) -> "+${amounts.sum()} ${ability.words}" }

    private fun rested(said: List<Said>): Card? {
        val rested = said.mapNotNull { told -> (told.own as? DndEvent.Rested)?.let { it to told.before } }
        val finished = said.firstOrNull { it.own is DndEvent.RestFinished }
        val rest = rested.firstOrNull()?.first?.rest ?: (finished?.own as? DndEvent.RestFinished)?.rest ?: return null
        val hours = (finished?.own as? DndEvent.RestFinished)?.hours ?: rest.hours
        val ended = rested.firstOrNull()?.second ?: checkNotNull(finished).before
        val rows = (rested.mapNotNull { (event, before) -> member(event, before)?.let { event.actor to it } } + down(ended, rested.map { it.first.actor }))
            .playerFirst().ifEmpty { return null }
        return when (rest) {
            Rest.Short -> Card.of("Short rest", Card.Icon.ShortRest, hours(hours), rows)
            Rest.Long -> Card.of("Long rest", Card.Icon.LongRest, hours(hours), rows)
        }
    }

    /** "20 of 20 HP", +6, over "1 Hit Die spent (d10), 1 of 2 left · Second Wind back, 2 of 2 uses" after a Short Rest. */
    private fun member(event: DndEvent.Rested, before: DndState): Card.Member? {
        val was = before.actors[event.actor] ?: return null
        val build = was.build ?: return null
        val now = before.apply(event).actors.getValue(event.actor)
        val gain = when (event.rest) {
            Rest.Short -> event.healed.takeIf { it > 0 }
            Rest.Long -> (now.hp - was.hp).takeIf { it > 0 }
        }
        val left = when (event.rest) {
            Rest.Short -> shortRestDice(event, build)
            Rest.Long -> null
        }
        val note = (listOfNotNull(left) + back(was, now, build)).joinToString(" · ").ifEmpty { null }
        val name = names.of(event.actor, before)
        return Card.Member(name, name, "${now.hp} of ${now.maxHp(rulebook)} HP", gain, note, null)
    }

    /**
     * "0 of 15 HP" over "Gained nothing from the rest at 0 HP": each living member of the party at 0 Hit Points as the
     * rest ended, who began none and so has no `Rested`. The dead rest no more than they are told of here.
     */
    private fun down(ended: DndState, rested: List<ActorId>): List<Pair<ActorId, Card.Member>> =
        ended.actors.values.filter { it.side == Actor.Side.Party && !it.isDead && it.hp == 0 && it.build != null && it.id !in rested }.map {
            val name = names.of(it.id, ended)
            it.id to Card.Member(name, name, "0 of ${it.maxHp(rulebook)} HP", null, "Gained nothing from the rest at 0 HP", null)
        }

    /**
     * "1 Hit Die spent (d10), 1 of 2 left", or "2 Hit Dice spent (d8), none left", after a Short Rest; "1 of 2 Hit Dice
     * left (d10)" where it spent none.
     */
    private fun shortRestDice(event: DndEvent.Rested, build: CharacterBuild): String {
        val total = build.hitDice.size
        val left = total - event.spent[Actor.Resource.HitDice]
        val spent = event.hitDiceSpent
        return if (spent == 0) {
            "$left of $total Hit Dice left (${dice(build)})"
        } else {
            "$spent Hit ${if (spent == 1) "Die" else "Dice"} spent (${dice(build)}), ${if (left == 0) "none" else "$left of $total"} left"
        }
    }

    /** What came back of what [was] had spent, now it stands as [now]: its Hit Dice, its spell slots, its features' uses. */
    private fun back(was: Actor, now: Actor, build: CharacterBuild): List<String> {
        val back = { resource: Actor.Resource -> was.spent[resource] - now.spent[resource] }
        val dice = back(Actor.Resource.HitDice).takeIf { it > 0 }?.let {
            "$it Hit ${if (it == 1) "Die" else "Dice"} back, ${build.hitDice.size - now.spent[Actor.Resource.HitDice]} of ${build.hitDice.size}"
        }
        val slots = build.spellSlots
        val slotsBack = slots.counts.indices.sumOf { back(Actor.Resource.SpellSlot(it + 1)) }
        val spells = slotsBack.takeIf { it > 0 }?.let {
            val left = slots.countLeft { level -> now.spent[Actor.Resource.SpellSlot(level.value)] }
            "$it spell slot${plural(it)} back, $left of ${slots.counts.sum()}"
        }
        val uses = build.features.mapNotNull { feature ->
            val pool = feature.uses ?: return@mapNotNull null
            val resource = Actor.Resource.of(pool.pool.name)
            if (back(resource) <= 0) return@mapNotNull null
            val most = pool.most(now.numbers(rulebook))
            "${feature.name} back, ${most - now.spent[resource]} of $most uses"
        }
        return listOfNotNull(dice, spells) + uses
    }

    private fun dice(build: CharacterBuild) = build.hitDice.map { "d${it.die.sides}" }.distinct().joinToString(" and ")

    private fun hours(count: Int) = "$count hour${plural(count)}"

    private fun plural(count: Int) = if (count == 1) "" else "s"
}

/** The rows, the player's first. */
private fun List<Pair<ActorId, Card.Member>>.playerFirst(): List<Card.Member> = sortedBy { it.first != ActorId.PLAYER }.map { it.second }

/** The system's own event told, none for a shared one. */
private val Said.own: DndEvent?
    get() = when (val occurrence = occurrence) {
        is Occurrence.Own -> occurrence.event
        is Occurrence.Told -> null
    }
