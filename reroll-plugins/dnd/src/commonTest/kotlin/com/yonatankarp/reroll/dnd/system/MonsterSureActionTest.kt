package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's actions that land with no attack roll and no save (the mender, SureFixture): its Bolt's darts each
// dealt to one foe, its Mend's Hit Points given to one of its side, its Haul pulling in the foe its Snare holds. The
// mender on 5,1, its turn, and the fighter 20 feet south on 5,5 unless a test puts it elsewhere.

private val MENDER = ActorId("mender")
private val FRIEND = ActorId("friend")
private val PLAYER = ActorId.PLAYER
private val BOLT = Option.Id("monster:1|player")
private val HAUL = Option.Id("monster:4|player")
private val MEND_FRIEND = Option.Id("monster:2|friend")
private val MENDS_USE = Actor.Resource.of(THE_MENDS_USE.name)

private fun theMender(mendSpent: Boolean = false, statBlock: ContentId = A_MENDER, effects: List<ActiveEffect> = emptyList()) =
    fighter(MENDER, Actor.Side.Enemy, hp = 30, statBlock = statBlock, effects = effects)
        .copy(spent = if (mendSpent) Actor.Spent(mapOf(MENDS_USE to 1)) else Actor.Spent.Nothing)

private fun aFriend(hp: Int) = fighter(FRIEND, Actor.Side.Enemy, hp = hp, statBlock = A_MENDER)

private fun theMenderFacing(
    fighter: Actor = thePlayer(SRD_FIGHTER),
    at: Square = Square(5, 5),
    mender: Actor = theMender(),
    vararg others: Pair<Actor, Square>,
): DndState = anArena(mender to Square(5, 1), fighter to at, *others)

// The fighter Restrained by the mender's action printed at [place].
private fun heldAt(place: Int) = ActiveEffect(
    ActiveEffect.Source.ofPrinted(place), MENDER, ActiveEffect.What.Has(Condition.Restrained), ActiveEffect.Lasts.UntilEnded,
)

// Something that bars the mender from spells, as Rage does.
private val BARRED = ActiveEffect(ActiveEffect.Source.of("test:rage"), MENDER, ActiveEffect.What.Changes(Modifier.NoSpells), ActiveEffect.Lasts.UntilEnded)

// A mender on [side] with no character build, as a companion's or a summon's stat block would be.
private fun aMenderOn(side: Actor.Side, id: ActorId, hp: Int) = Actor(
    id, side, hp, 0, Actor.DeathSaves(0, 0), emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
    build = null, heroicInspiration = false, monster = Monster.Id(A_MENDER),
)

private fun DndState.answering(answer: Option.Id, vararg faces: Int): List<Occurrence<DndEvent>> =
    played(requireNotNull(ARENA_RULES.nextDecision(this)).answered(answer), *faces).events

private fun DndState.offered(): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("monster:") }

private fun DndState.chosen(): Option.Id = ARENA_RULES.policy(requireNotNull(ARENA_RULES.nextDecision(this)), this, noDice())

private fun own(event: DndEvent): Occurrence<DndEvent> = Occurrence.Own(event)

class MonsterSureActionTest {
    @Test
    fun `each dart of a bolt is rolled and dealt to the one foe in turn`() {
        // Given
        val expected = listOf(
            own(DndEvent.BudgetSpent(MENDER, Actor.Budget.Part.Action)),
            own(DndEvent.Damaged(PLAYER, 3, false, false, DamageType.Force)),
            own(DndEvent.Damaged(PLAYER, 4, false, false, DamageType.Force)),
            own(DndEvent.Damaged(PLAYER, 5, false, false, DamageType.Force)),
        )

        // When
        val actual = theMenderFacing().answering(BOLT, 2, 3, 4).take(4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the darts after the foe drops are lost`() {
        // Given
        val expected = 2

        // When
        val events = theMenderFacing(fighter = thePlayer(SRD_FIGHTER, hp = 5)).answering(BOLT, 2, 3, 4, 10, 10, 10)
        val actual = events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.Damaged>().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bolt reaches a foe within its feet and none beyond`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf(Square(5, 13), Square(5, 14)).map { BOLT.value in theMenderFacing(at = it).offered() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bolt that is a spell is not offered while the monster is barred from spells`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf(A_MENDER, A_SPELL_MENDER).map {
            BOLT.value in theMenderFacing(mender = theMender(statBlock = it, effects = listOf(BARRED))).offered()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mend takes the bonus action and its use and gives the hit points rolled`() {
        // Given
        val expected = listOf(
            own(DndEvent.BudgetSpent(MENDER, Actor.Budget.Part.BonusAction)),
            own(DndEvent.ResourceSpent(MENDER, MENDS_USE, 1)),
            own(DndEvent.Healed(FRIEND, 9)),
        )

        // When
        val actual = theMenderFacing(others = arrayOf(aFriend(hp = 10) to Square(6, 1))).answering(MEND_FRIEND, 3, 4).take(3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mend gives no more than the hit points its target has room for`() {
        // Given
        val expected = own(DndEvent.Healed(FRIEND, 2))

        // When
        val actual = theMenderFacing(others = arrayOf(aFriend(hp = 28) to Square(6, 1))).answering(MEND_FRIEND, 3, 4)[2]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mend spent for the day is not offered`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf(false, true).map {
            MEND_FRIEND.value in theMenderFacing(mender = theMender(mendSpent = it), others = arrayOf(aFriend(hp = 10) to Square(6, 1))).offered()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a haul pulls the foe its snare holds straight toward it, stopping beside it`() {
        // Given
        val path = listOf(Square(5, 5), Square(5, 4), Square(5, 3), Square(5, 2))
        val expected = listOf(
            own(DndEvent.BudgetSpent(MENDER, Actor.Budget.Part.BonusAction)),
            own(DndEvent.Moved(PLAYER, Square(5, 2), 0, path)),
        )

        // When
        val actual = theMenderFacing(fighter = thePlayer(SRD_FIGHTER, effects = listOf(heldAt(3)))).answering(HAUL).take(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a haul pulls no farther than its feet`() {
        // Given
        val expected = Square(5, 3)

        // When
        val events = theMenderFacing(fighter = thePlayer(SRD_FIGHTER, effects = listOf(heldAt(3))), at = Square(5, 7)).answering(HAUL)
        val actual = events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.Moved>().single().to

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a haul reaches only a foe restrained by its snare`() {
        // Given
        val expected = listOf(true, false, false)

        // When
        val held = listOf(listOf(heldAt(3)), listOf(heldAt(1)), listOf(given(Condition.Restrained, MENDER)))
        val actual = held.map { HAUL.value in theMenderFacing(fighter = thePlayer(SRD_FIGHTER, effects = it)).offered() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the monster mends a bloodied friend before it attacks`() {
        // Given
        val expected = MEND_FRIEND

        // When
        val actual = theMenderFacing(at = Square(5, 2), others = arrayOf(aFriend(hp = 15) to Square(6, 1))).chosen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the monster mends no friend that is not bloodied`() {
        // Given
        val expected = Option.Id("monster:0|player")

        // When
        val actual = theMenderFacing(at = Square(5, 2), others = arrayOf(aFriend(hp = 16) to Square(6, 1))).chosen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the monster hauls in the foe its snare holds before it attacks`() {
        // Given
        val expected = HAUL

        // When
        val actual = theMenderFacing(fighter = thePlayer(SRD_FIGHTER, effects = listOf(heldAt(3)))).chosen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a foe beyond its claw and its snare the monster bolts it rather than move`() {
        // Given
        val expected = BOLT

        // When
        val actual = theMenderFacing(at = Square(5, 8)).chosen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mend reaches no friend the monster cannot see, itself still`() {
        // Given
        val expected = listOf(listOf(true, true), listOf(false, true))

        // When
        val actual = listOf(emptyList(), listOf(given(Condition.Blinded, MENDER))).map { blinded ->
            val offered = theMenderFacing(mender = theMender(effects = blinded), others = arrayOf(aFriend(hp = 10) to Square(6, 1))).offered()
            listOf(MEND_FRIEND.value in offered, "monster:2|mender" in offered)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a haul stops before a wall or a creature in the way`() {
        // Given
        val expected = listOf(Square(5, 4), Square(5, 4))
        val held = thePlayer(SRD_FIGHTER, effects = listOf(heldAt(3)))
        val walled = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(5, 3)))

        // When
        val fights = listOf(
            anArena(theMender() to Square(5, 1), held to Square(5, 5), terrain = walled),
            theMenderFacing(fighter = held, others = arrayOf(aFriend(hp = 30) to Square(5, 3))),
        )
        val actual = fights.map { fight ->
            fight.answering(HAUL).filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.Moved>().single().to
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a haul that would slip between two walls meeting at a corner is not offered`() {
        // Given
        val expected = listOf(true, false)
        val held = thePlayer(SRD_FIGHTER, effects = listOf(heldAt(3)))
        val corner = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(6, 3), Square(7, 2)))

        // When
        val actual = listOf(openGround(30, 30), corner).map {
            HAUL.value in anArena(theMender() to Square(5, 1), held to Square(7, 3), terrain = it).offered()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a haul reaches no foe held by another monster's snare`() {
        // Given
        val expected = listOf(true, false)
        val byTheFriend = ActiveEffect(
            ActiveEffect.Source.ofPrinted(3), FRIEND, ActiveEffect.What.Has(Condition.Restrained), ActiveEffect.Lasts.UntilEnded,
        )

        // When
        val actual = listOf(heldAt(3), byTheFriend).map {
            HAUL.value in theMenderFacing(fighter = thePlayer(SRD_FIGHTER, effects = listOf(it)), others = arrayOf(aFriend(hp = 30) to Square(9, 1))).offered()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bolt reaches no foe the monster cannot see`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf(emptyList(), listOf(given(Condition.Blinded, MENDER))).map {
            BOLT.value in theMenderFacing(mender = theMender(effects = it)).offered()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bolt reaches no foe behind total cover`() {
        // Given
        val expected = listOf(true, false)
        val wall = terrainOf(List(30) { ".".repeat(30) }.marked('#', *Array(30) { Square(it, 3) }))

        // When
        val actual = listOf(openGround(30, 30), wall).map {
            BOLT.value in anArena(theMender() to Square(5, 1), thePlayer(SRD_FIGHTER) to Square(5, 5), terrain = it).offered()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mend gives nothing to a friend that cannot regain hit points`() {
        // Given
        val expected = emptyList<DndEvent.Healed>()
        val rotting = ActiveEffect(ActiveEffect.Source.of("test:rot"), FRIEND, ActiveEffect.What.Changes(Modifier.NoHealing), ActiveEffect.Lasts.UntilEnded)
        val friend = fighter(FRIEND, Actor.Side.Enemy, hp = 10, effects = listOf(rotting), statBlock = A_MENDER)

        // When
        val events = theMenderFacing(others = arrayOf(friend to Square(6, 1))).answering(MEND_FRIEND, 3, 4)
        val actual = events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.Healed>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block of the party takes no sure action`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf(Actor.Side.Enemy, Actor.Side.Party).map { side ->
            val mender = aMenderOn(side, MENDER, hp = 30)
            val fight = anArena(mender to Square(5, 1), aMenderOn(side, FRIEND, hp = 10) to Square(6, 1))
            mender.sureActions(fight, ARENA_RULEBOOK).any { it.target == FRIEND }
        }

        // Then
        assertEquals(expected, actual)
    }
}
