package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.ScoreMethod
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.TextAnswer
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// Making a hero on one sheet that is always complete: every part starts on the recommendation, and the player changes
// only what they want. Each change is an answer to the sheet's one decision, so a replay makes it again.

private typealias Made = SystemResult<DndEvent, DndFrame, DndResume>

private const val SHEET = "dnd5.5e:build:player:sheet"

/** What the player may type as a change to the sheet, as "name:" and the name. */
private val CHANGE = TextAnswer("Change", 300)

/** The sheet a new hero starts on: a ready hero of [ready]'s class at the review, or one built from nothing. */
internal fun Rulebook.startedSheet(ready: CharacterClass?): Made {
    val sheet = if (ready == null) {
        completed(Draft(), ScoreMethod.Standard, Sheet.Section.Species)
    } else {
        completed(Draft(characterClass = ready), ScoreMethod.Standard, Sheet.Section.Review)
    }
    return asking(sheet)
}

/** The player's [change] to [sheet]: the hero begins the adventure once accepted, else the changed sheet is asked. */
internal fun Rulebook.sheetChanged(sheet: Sheet, change: SheetChange): Made = when (change) {
    SheetChange.Accept -> SystemResult(events = listOf(Occurrence.Own(made(sheet))))
    is SheetChange.Next -> asking(sheet.lookingAt(change.section))
    is SheetChange.Look -> asking(sheet.lookingAt(change.section))
    is SheetChange.ChooseSpecies -> {
        val originPicks = carried(sheet.originPicks, sheet.species, change.species)
        asking(completed(sheet.draft().copy(species = change.species, originPicks = originPicks), sheet.method, sheet.at))
    }
    is SheetChange.ChooseClass -> {
        // A new class wants its own scores and increase. A species or background still on the old class's
        // recommendation follows the new one; one the player chose stays, as does the rest while the rules allow it.
        val before = completed(Draft(characterClass = sheet.characterClass), ScoreMethod.Standard, sheet.at)
        val draft = sheet.draft().copy(
            characterClass = change.characterClass,
            species = sheet.species.takeIf { it != before.species },
            background = sheet.background.takeIf { it != before.background },
            base = null,
            increase = null,
        )
        asking(completed(draft, sheet.method, sheet.at))
    }
    is SheetChange.ChooseBackground ->
        asking(completed(sheet.draft().copy(background = change.background, increase = null), sheet.method, sheet.at))
    is SheetChange.ChooseMethod -> asking(completed(sheet.draft().copy(base = null), change.method, sheet.at))
    // A change a save holds may ask what the sheet never offered: scores the method does not allow leave the sheet as
    // it was, and an increase the background does not offer gives way to the recommended one.
    is SheetChange.ChooseScores ->
        if (sheet.method.allows(change.scores)) {
            asking(completed(sheet.draft().copy(base = change.scores), sheet.method, sheet.at))
        } else {
            asking(sheet)
        }
    is SheetChange.ChooseIncrease -> {
        val increase = change.increase.takeIf { it in sheet.background.increases() }
        asking(completed(sheet.draft().copy(increase = increase), sheet.method, sheet.at))
    }
    is SheetChange.ChoosePicks ->
        asking(completed(sheet.draft().copy(picks = sheet.picks + (change.slot to change.picks)), sheet.method, sheet.at))
    is SheetChange.ChooseOriginPicks -> {
        val draft = sheet.draft().copy(originPicks = sheet.originPicks + (change.slot to change.picks))
        asking(completed(draft, sheet.method, sheet.at))
    }
    is SheetChange.Name -> asking(completed(sheet.draft().copy(name = change.name), sheet.method, sheet.at))
}

/**
 * [draft] with whatever it leaves out filled with the recommendation: the fighter or else the first class, the class's
 * species, the recommended background, its recommended increase and the standard array by the class's priority. The
 * scores and increase it holds are ones the sheet offered, so the rules allow them. Each pick the class's first level
 * asks, then each its species and origin feats ask, keeps the first the draft holds for its choice that is on offer and
 * not taken yet, so changing the species keeps the class's skills; else it is the recommended one.
 */
internal fun Rulebook.completed(draft: Draft, method: ScoreMethod, at: Sheet.Section): Sheet {
    val characterClass = draft.characterClass ?: firstClass()
    val species = draft.species ?: recommendedSpecies(characterClass)
    val background = draft.background ?: checkNotNull(recommendedBackground(characterClass)) {
        "There is no background to make a hero with"
    }
    val increase = draft.increase ?: recommendedIncrease(characterClass, background)
    val base = draft.base ?: recommendedScores(characterClass)
    fun answering(answered: List<CharacterBuild.Answer>): CharacterBuild =
        built(base, species, background, increase, characterClass, answered)
    val picks = linkedMapOf<String, List<Pick>>()
    val offers = linkedMapOf<String, List<Pick>>()
    val answers = mutableListOf<CharacterBuild.Answer>()
    while (true) {
        val ahead = nextPick(characterClass, Level.of(1), answers, ::answering) ?: break
        val slot = ahead.choice.key
        val taken = picks[slot].orEmpty()
        val pick = draft.picks[slot]?.firstOrNull { it in ahead.picks && it !in taken } ?: recommended(ahead, characterClass)
        picks[slot] = taken + pick
        if (slot !in offers) offers[slot] = ahead.picks
        answers += pick.answer
    }
    val classAnswers = answers.toList()
    val originPicks = linkedMapOf<String, List<OriginPick>>()
    val originOffers = linkedMapOf<String, List<OriginPick>>()
    val originOwners = linkedMapOf<String, ContentId>()
    while (true) {
        val ahead = nextOriginPick(answers.drop(classAnswers.size)) { answering(classAnswers + it) } ?: break
        val feats = listOfNotNull(background.feat) + originPicks.values.flatten().mapNotNull { it.feat }
        val slot = originKey(ahead.choice, species, background, feats)
        val taken = originPicks[slot].orEmpty()
        // An origin choice never offers what it took, so the first wanted on offer is one not taken yet.
        val pick = draft.originPicks[slot]?.firstOrNull { it in ahead.picks } ?: recommendedOrigin(ahead, characterClass)
        originPicks[slot] = taken + pick
        if (slot !in originOffers) originOffers[slot] = ahead.picks
        if (slot !in originOwners) originOwners[slot] = originOwner(ahead.choice, species, background, feats)
        answers += pick.answer
    }
    return Sheet(
        at = at,
        method = method,
        characterClass = characterClass,
        species = species,
        background = background,
        base = base,
        increase = increase,
        picks = picks,
        originPicks = originPicks,
        offers = offers,
        originOffers = originOffers,
        originOwners = originOwners,
        answers = answers,
        name = draft.name,
    )
}

/**
 * The sheet looking at [at], with scores set by [method], of [characterClass], [species] and [background], [base] scores
 * and the background's [increase], the [picks] and [originPicks] taken for each choice, and the [name] typed, as the
 * sheet completes them; none when it would not hold them as given: scores the method does not allow, an increase the
 * background does not offer, a pick not on offer, or a name the player could not have given.
 */
fun Rulebook.sheetOf(
    at: Sheet.Section,
    method: ScoreMethod,
    characterClass: CharacterClass,
    species: Species,
    background: Background,
    base: AbilityScores,
    increase: Map<Ability, Int>,
    picks: Map<String, List<Pick>>,
    originPicks: Map<String, List<OriginPick>>,
    name: String? = null,
): Sheet? {
    if (!method.allows(base) || increase !in background.increases()) return null
    if (name != null && !SheetChange.Name.TYPED.takes(name)) return null
    val sheet = completed(Draft(characterClass, species, background, base, increase, picks, originPicks, name), method, at)
    return sheet.takeIf { it.picks == picks && it.originPicks == originPicks }
}

/**
 * What the player may do on [sheet], in order: begin the adventure, and before the review look at the next part;
 * look at any other part; choose another species, class or background, in the content's order; switch how the scores
 * are set; swap two different standard scores, or with points raise or lower one by 1 as the budget allows; take
 * another of the background's increases; and for each pick, the class's then the origin's, take one its choice offers
 * that isn't picked, the oldest taken giving way.
 */
internal fun Rulebook.changes(sheet: Sheet): List<SheetChange> = buildList {
    sheet.at.next?.let { add(SheetChange.Next(it)) }
    add(SheetChange.Accept)
    Sheet.Section.entries.filter { it != sheet.at }.forEach { add(SheetChange.Look(it)) }
    species.filter { it != sheet.species }.forEach { add(SheetChange.ChooseSpecies(it)) }
    classes.filter { it != sheet.characterClass }.forEach { add(SheetChange.ChooseClass(it)) }
    backgrounds.filter { it != sheet.background }.forEach { add(SheetChange.ChooseBackground(it)) }
    ScoreMethod.entries.filter { it != sheet.method }.forEach { add(SheetChange.ChooseMethod(it)) }
    scoreChanges(sheet).forEach { add(SheetChange.ChooseScores(it)) }
    sheet.background.increases().filter { it != sheet.increase }.forEach { add(SheetChange.ChooseIncrease(it)) }
    for ((slot, taken) in sheet.picks) {
        swaps(taken, sheet.offers.getValue(slot)).forEach { add(SheetChange.ChoosePicks(slot, it)) }
    }
    for ((slot, taken) in sheet.originPicks) {
        swaps(taken, sheet.originOffers.getValue(slot)).forEach { add(SheetChange.ChooseOriginPicks(slot, it)) }
    }
}

/** [taken] with the oldest dropped and one of [offered] not taken added last, for each in the order offered. */
private fun <P> swaps(taken: List<P>, offered: List<P>): List<List<P>> =
    offered.filter { it !in taken }.map { other -> taken.drop(1) + other }

/**
 * The scores one step from [sheet]'s: the standard array's six are all different, so each pair of abilities swapped,
 * in order; with points, each ability up then down by 1, as the cost table and the budget allow.
 */
private fun scoreChanges(sheet: Sheet): List<AbilityScores> = when (sheet.method) {
    ScoreMethod.Standard -> Ability.entries.flatMapIndexed { index, first ->
        Ability.entries.drop(index + 1).map { second -> sheet.base.with(first to sheet.base[second].value, second to sheet.base[first].value) }
    }
    ScoreMethod.PointBuy -> Ability.entries.flatMap { ability ->
        listOf(1, -1).mapNotNull { step ->
            Ability.Score.parse(sheet.base[ability].value + step)
                ?.let { sheet.base.with(ability to it.value) }
                ?.takeIf(ScoreMethod.PointBuy::allows)
        }
    }
}

private fun AbilityScores.with(vararg changed: Pair<Ability, Int>): AbilityScores {
    val scores = changed.toMap()
    fun score(ability: Ability) = scores[ability]?.let { Ability.Score.of(it) } ?: this[ability]
    return AbilityScores(
        strength = score(Ability.Strength),
        dexterity = score(Ability.Dexterity),
        constitution = score(Ability.Constitution),
        intelligence = score(Ability.Intelligence),
        wisdom = score(Ability.Wisdom),
        charisma = score(Ability.Charisma),
    )
}

/**
 * The increases the background allows: +2 to one of its abilities and +1 to another, in its order, then +1 to each of
 * three of them, in its order: one way for a background of three, twenty for one whose increase goes to any ability.
 */
fun Background.increases(): List<Map<Ability, Int>> {
    val listed = abilities.toList()
    val pairs = listed.flatMap { first -> listed.filter { it != first }.map { second -> mapOf(first to 2, second to 1) } }
    val threes = listed.indices.flatMap { first ->
        (first + 1 until listed.size).flatMap { second ->
            (second + 1 until listed.size).map { third -> listOf(listed[first], listed[second], listed[third]).associateWith { 1 } }
        }
    }
    return pairs + threes
}

/** [sheet] with each pick the recommended one, the species, class, background and scores kept. */
fun Rulebook.recommendedPicks(sheet: Sheet): Sheet =
    completed(sheet.draft().copy(picks = emptyMap(), originPicks = emptyMap()), sheet.method, sheet.at)

/** The decision the sheet waits on, a step that can be gone back over, whose changes may also be typed. */
private fun Rulebook.asking(sheet: Sheet): Made {
    val asked = MakeHero(sheet, changes(sheet))
    val decision = Decision(SHEET, ActorId.PLAYER, "Make your hero.", asked.options, asked, revisable = true, text = CHANGE)
    return SystemResult(next = listOf(Next.Ask(decision)))
}

/**
 * The player's character as the sheet makes it, with its starting gear and tools, at its maximum Hit Points, under the
 * name typed, else the one its class suggests, else under none, to be called by its species and class.
 */
fun Rulebook.made(sheet: Sheet): DndEvent.CharacterChosen {
    val build = built(sheet.base, sheet.species, sheet.background, sheet.increase, sheet.characterClass, sheet.answers)
    val kit = startingKit(sheet.characterClass, sheet.background, build.abilities)
    return DndEvent.CharacterChosen(ActorId.PLAYER, build, kit, build.maxHp, name = sheet.name ?: sheet.characterClass.heroName)
}

/** A first-level character of [characterClass] with [answered] given for its picks. */
internal fun built(
    base: AbilityScores,
    species: Species,
    background: Background,
    increase: Map<Ability, Int>,
    characterClass: CharacterClass,
    answered: List<CharacterBuild.Answer>,
): CharacterBuild {
    val entry = CharacterBuild.LevelEntry(characterClass, answered)
    return when (val result = CharacterBuild.of(base, species, background, increase, listOf(entry))) {
        is CharacterBuild.Result.Built -> result.build
        is CharacterBuild.Result.Refused -> error("${characterClass.id} can't make a hero: ${result.findings}")
    }
}

/** The origin feat this pick takes: null for any other pick. */
private val OriginPick.feat: Feat?
    get() = when (this) {
        is OriginPick.OriginFeat -> feat
        is OriginPick.Proficiency, is OriginPick.Lineage, is OriginPick.SpellAbility -> null
    }
