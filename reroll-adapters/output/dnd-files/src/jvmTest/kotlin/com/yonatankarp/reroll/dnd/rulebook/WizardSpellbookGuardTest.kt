package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.system.PrepareChoice
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The shipped wizard's spellbook is its learned spells (#342): 6 at level 1, then at most 2 more a level, none above the
 * highest slot it has. Today its prepared spells are those it learned, fixed forever, which plays weaker than printed.
 * Guard for D43 (#312): reading the wizard's `swaps.spells: prepare` as the cleric's is read must not open the whole
 * Wizard list; a wizard prepares only from what it learned, its spellbook.
 */
class WizardSpellbookGuardTest {
    private val rules = DndSystem(goblinAmbushRulebook)
    private val dice = SeededDice(RngState.fromSeed("342"))
    private val pregen = goblinAmbushRulebook.pregens.single { it.id.toString() == "srd52:pregen/wizard" }
    private val wizard: CharacterClass = pregen.build.levels.first().characterClass

    // What the engine does with [result]: its own events applied, then its frames run off a stack, every decision
    // answered by the rules' policy, as a companion's level is taken. Each decision asked is kept in [asked].
    private fun DndState.played(result: SystemResult<DndEvent, DndFrame, DndResume>, asked: MutableList<Decision<DndFrame, DndResume>>): DndState {
        var state = after(result.events)
        val stack = ArrayDeque(result.next.reversed())
        while (stack.isNotEmpty()) {
            when (val step = stack.removeLast()) {
                is Next.Run -> {
                    val ran = rules.runFrame(step.frame, state, dice)
                    state = state.after(ran.events)
                    stack.addAll(ran.next.reversed())
                }
                is Next.Ask -> {
                    asked += step.decision
                    stack.addLast(Next.Run(step.decision.answered(rules.policy(step.decision, state, dice))))
                }
            }
        }
        return state
    }

    private fun DndState.after(events: List<Occurrence<DndEvent>>): DndState =
        events.filterIsInstance<Occurrence.Own<DndEvent>>().fold(this) { state, own -> rules.applyEvent(state, own.event) }

    private fun aRunAsTheWizard(): DndState {
        val party = listOf(RunSetup.Member(ActorId.PLAYER, "You", RunSetup.Member.Role.Player))
        val run = rules.createRun(RunSetup(emptyMap(), party, dice))
        return rules.applyEvent(run, DndEvent.CharacterChosen(ActorId.PLAYER, pregen.build, emptyList(), pregen.build.maxHp, pregen.id))
    }

    private val DndState.player: CharacterBuild get() = checkNotNull(actors.getValue(ActorId.PLAYER).build)

    private fun CharacterBuild.levelledSpells() = learnedSpells.filterNot { it.level.isCantrip }

    // The highest spell level the wizard has a slot of at [level].
    private fun highestSlot(level: Level) = wizard.levels.getValue(level).levelsLeft { 0 }.last()

    @Test
    fun `a wizard going up to level 20 learns at most 6 spells, then 2 a level, none above its highest slot`() {
        // Given
        var state = aRunAsTheWizard()
        val asked = mutableListOf<Decision<DndFrame, DndResume>>()
        val books = mutableListOf(state.player.levelledSpells())

        // When
        while (state.player.level.value < 20) {
            state = state.played(rules.applyEffect(DndEffect.LevelUp, state, dice), asked)
            books += state.player.levelledSpells()
        }

        // Then
        assertEquals(Level.of(20), state.player.level)
        books.forEachIndexed { index, book ->
            val level = Level.of(index + 1)
            val most = if (index == 0) 6 else books[index - 1].size + 2
            assertTrue(book.size <= most, "At $level the book holds ${book.size} spells, more than $most")
            assertTrue(book.containsAll(books.getOrElse(index - 1) { emptyList() }), "At $level a spell left the book")
            val above = book.filter { it.level > highestSlot(level) }
            assertTrue(above.isEmpty(), "At $level the book holds $above, above its highest slot ${highestSlot(level)}")
        }
        assertEquals(books.last().size, books.last().map { it.id }.toSet().size, "The book holds a spell twice")
    }

    /**
     * The seam D43 (#312) touches when it reads a class's `swaps`: what each of the wizard's levels asks. None may offer
     * more spells than a level's gain to the book (#342).
     */
    @Test
    fun `a wizard is asked for no more spells than its book gains at a level`() {
        // Given
        val levels = (1..20).map(Level::of)
        val expected = levels.associateWith { if (it == Level.of(1)) 6 else 2 }

        // When
        val asked = levels.associateWith { level ->
            wizard.choicesAt(level).sumOf { choice ->
                when (choice) {
                    is CharacterClass.Choice.Spells -> choice.count
                    is CharacterClass.Choice.SpellsFrom -> choice.count
                    CharacterClass.Choice.Subclass, is CharacterClass.Choice.Cantrips, is CharacterClass.Choice.Skills,
                    is CharacterClass.Choice.Expertise, is CharacterClass.Choice.WeaponMastery,
                    is CharacterClass.Choice.FightingStyle, is CharacterClass.Choice.Variant,
                    is CharacterClass.Choice.Invocations, is CharacterClass.Choice.GeneralFeat,
                    is CharacterClass.Choice.AbilityIncrease,
                    -> 0
                }
            }
        }

        // Then
        levels.forEach { level ->
            assertTrue(asked.getValue(level) <= expected.getValue(level), "$level asks ${asked.getValue(level)} spells")
        }
    }

    /**
     * What a Long Rest offers the wizard to prepare: only spells its book holds, never the whole Wizard list as the
     * cleric's `swaps.spells: prepare` reads, and it learns nothing (#312). Each prepared spell is replaced in turn.
     */
    @Test
    fun `a long rest offers a wizard only spells of its book to prepare, and it learns none`() {
        // Given
        val before = aRunAs(SHIPPED_WIZARD).playing(DndEffect.LevelUp, times = 1)
        val book = before.player.bookOf(wizard).map { Option.Id(it.id.toString()) }.toSet()
        val replaced = mutableSetOf<Option.Id>()
        val expected = before.player.learnedSpells

        // When
        val rested = before.playing(DndEffect.LongRest) { decision, _ ->
            when ((decision.resume as? PrepareChoice)?.mode) {
                PrepareChoice.Mode.Change -> decision.options.firstOrNull { it.id != PrepareChoice.KEEP.id && replaced.add(it.id) }?.id
                    ?: PrepareChoice.KEEP.id
                is PrepareChoice.Mode.Replace, PrepareChoice.Mode.Fill, null -> null
            }
        }
        val offered = rested.asked.filter { (decision, _) -> (decision.resume as? PrepareChoice)?.mode is PrepareChoice.Mode.Replace }
            .flatMap { (decision, _) -> decision.options.map { it.id } }
        val actual = rested.state.player.learnedSpells

        // Then
        assertTrue(offered.isNotEmpty(), "A Long Rest offers nothing to prepare")
        assertTrue(book.containsAll(offered), "A Long Rest offers ${offered - book}, outside the book")
        assertEquals(expected, actual)
    }
}
