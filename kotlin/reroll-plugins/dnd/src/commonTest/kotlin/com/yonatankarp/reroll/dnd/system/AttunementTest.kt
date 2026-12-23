package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

private val PLAYER = ActorId.PLAYER
private val RING = SrdItems.ringOfProtection

private val DONE = Option(Option.Id("done"), "Done")

/** The wizard carrying the Ring of Protection it found, at hand, as treasure leaves a ring. */
private fun aWizardWithTheRing(): DndState = aRunAs(SRD_WIZARD).withFound(listOf(RING))

/** The run once the player is attuned to [items], in that order. */
private fun DndState.attunedTo(vararg items: ContentId): DndState =
    withPlayer { it.copy(attuned = items.toList()) }

// Attunement, as far as the rules play it: at rest a character attunes to a magic item that needs it, while attuned
// to fewer than three, or ends that; a magic item it carries adds its bonuses to its Armor Class and saving throws only
// while it is attuned to it, when the item needs attunement, its Death Saving Throws among them, each item once however
// many copies it carries. Curses, attuning by class, attunement saves and an item's passives wait on D36.
class AttunementTest {
    @Test
    fun `at rest a magic item that needs attunement can be attuned to after the gear, and the count is told`() {
        // Given
        val expected = Question(
            "dnd5.5e:gear:3:0", PLAYER, "Change your gear. You are attuned to 0 of 3 items.",
            listOf(
                Option(Option.Id("stow:${SrdItems.dagger}"), "Stow Dagger"), Option(Option.Id("stow:${SrdItems.shortbow}"), "Stow Shortbow"),
                Option(Option.Id("attune:$RING"), "Attune to Ring of Protection"), DONE,
            ),
        )

        // When
        val actual = aWizardWithTheRing().gearAtRestAsked().question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `attuning adds the item to those the character is attuned to, after the others, and asks again`() {
        // Given
        val other = SrdItems.scrollOfMagicMissile
        val run = aWizardWithTheRing().attunedTo(other)
        val expected = listOf(Occurrence.Own(DndEvent.GearChanged(PLAYER, emptyList(), listOf(other, RING)))) to
            listOf(DndFrame.GearAtRest(1))

        // When
        val result = run.running(run.gearAtRestAsked().answered(Option.Id("attune:$RING")))
        val actual = result.events to result.framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once attuned the item offers to end the attunement, which takes it off the attuned`() {
        // Given
        val run = aWizardWithTheRing().attunedTo(RING)
        val expected = Option(Option.Id("unattune:$RING"), "End attunement to Ring of Protection") to
            listOf(Occurrence.Own(DndEvent.GearChanged(PLAYER, emptyList(), emptyList())))

        // When
        val step = run.gearAtRestAsked()
        val actual = step.options.single { it.id.value.endsWith("$RING") } to run.running(step.answered(Option.Id("unattune:$RING"))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character attuned to three items is offered no fourth`() {
        // Given
        val three = listOf(SrdItems.scrollOfMagicMissile, SrdItems.thievesTools, SrdItems.potionOfHealing)
        val expected = listOf("stow:${SrdItems.dagger}", "stow:${SrdItems.shortbow}", "done")

        // When
        val actual = aWizardWithTheRing().attunedTo(*three.toTypedArray()).gearAtRestAsked().options.map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after a find nothing is attuned to`() {
        // Given
        val expected = listOf(Option(Option.Id("done"), "Carry on"))

        // When
        val actual = aRunAs(SRD_WIZARD).foundStep(listOf(RING)).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the change of gear the fold makes keeps the items attuned to`() {
        // Given
        val expected = listOf(RING)

        // When
        val actual = aWizardWithTheRing().after(listOf(Occurrence.Own(DndEvent.GearChanged(PLAYER, emptyList(), listOf(RING)))))
            .player.attuned

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ring adds one to armor class and to every saving throw only while attuned to`() {
        // Given
        val unattuned = aWizardWithTheRing().player
        val expected = (unattuned.armorClass(SRD_RULEBOOK) + 1) to Ability.entries.map { unattuned.saveBonus(it, SRD_RULEBOOK) + 1 }

        // When
        val attuned = aWizardWithTheRing().attunedTo(RING).player
        val actual = attuned.armorClass(SRD_RULEBOOK) to Ability.entries.map { attuned.saveBonus(it, SRD_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two rings carried and attuned to add one to the wizard's armor class of 12 between them`() {
        // Given
        val expected = 13

        // When
        val actual = aRunAs(SRD_WIZARD).withFound(listOf(RING, RING)).attunedTo(RING).player.armorClass(SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item attuned to that the character no longer carries adds nothing`() {
        // Given
        val bare = aRunAs(SRD_WIZARD).player
        val expected = bare.armorClass(SRD_RULEBOOK)

        // When
        val actual = aRunAs(SRD_WIZARD).attunedTo(RING).player.armorClass(SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest offers to change gear to a character who could only attune`() {
        // Given
        val expected = listOf("finish", "gear")

        // When
        val actual = aWizardWithTheRing().shortRestAsked().options.map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the policy attunes to what it can, and never ends an attunement`() {
        // Given
        val expected = Option.Id("attune:$RING") to Option.Id("done")

        // When
        val run = aWizardWithTheRing()
        val attuned = run.attunedTo(RING)
        val actual = THE_RULES.policy(run.gearAtRestAsked(), run, noDice()) to
            THE_RULES.policy(attuned.gearAtRestAsked(), attuned, noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the attuned ring turns a dying character's death save of 9 into a success at 10, unattuned it fails at 9`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.DeathSaveRolled(PLAYER, face(9), 10)),
            Occurrence.Own(DndEvent.DeathSaveRolled(PLAYER, face(9), 9)),
        )

        // When
        val dying = aWizardWithTheRing().withPlayer { it.copy(hp = 0) }
        val actual = listOf(dying.attunedTo(RING), dying).flatMap { it.player.deathSaving(it, ScriptedDice(listOf(9)), SRD_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }
}
