package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.input.shown.Shop
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush as the D&D game showed it, recorded once: a wizard's run from seed u8a (the treasure, the fight,
// level 2, the camp, a short rest changing gear, Tam's stall) and a hero built step by step from seed u8b.
// The fight is also read once the goblin warrior fell asleep, from seed u8d, and fought from u8a with the first attack
// each turn offers, from its start to its end.
class RecordedViewTest {
    /** Every view [view] holds, read. */
    private fun readAll(view: RecordedView): List<Any> = view.holds.map { name ->
        when (name) {
            "card" -> view.card
            "shop" -> view.shop
            "creation" -> view.creation
            "party" -> view.party
            "rests" -> view.rests
            "choices" -> view.choices
            "rolls" -> view.rolls
            "inputs" -> view.inputs
            "combat" -> view.combat
            "cues" -> view.cues
            else -> error("A recorded view no screen reads: $name")
        }
    }

    /** Every answer [view] holds that a screen would give: offered sheet answers, a stall's trades, a step's picks. */
    private fun answersOf(view: RecordedView): List<Option.Id> = view.holds.flatMap { name ->
        when (name) {
            "creation" -> answersOf(view.creation)
            "shop" -> view.shop.let { shop -> listOf(shop.leave) + (shop.buy + shop.sell).mapNotNull { it.option } }
            "party" -> view.party.flatMap { sheet -> sheet.sections.flatMap { it.rows } }.mapNotNull { it.answer?.takeIf(Sheet.Answer::offered)?.option }
            "rests" -> view.rests.map { it.option }
            "choices" -> view.choices.flatMap { group -> group.choices.map { it.option } }
            // A square's first answer is the decision's; those after it answer the decisions that follow.
            "combat" -> view.combat.fighters.flatMap { it.aimedAt } + view.combat.board?.spots.orEmpty().map { it.answers.first() } +
                view.combat.picking?.let { listOfNotNull(it.cast, it.back) }.orEmpty() + listOfNotNull(view.combat.endTurn)
            else -> emptyList()
        }
    }

    private fun answersOf(creation: Creation): List<Option.Id> {
        val picks = creation.choices + creation.groups.flatMap { it.choices } +
            creation.doors.flatMap { door -> door.choices + door.question?.answers.orEmpty().flatMap { it.choices } }
        return picks.map { it.option } + creation.steps.mapNotNull { it.answer } + creation.doors.mapNotNull { it.answer } +
            creation.steppers?.rows.orEmpty().flatMap { listOfNotNull(it.minus, it.plus) } + creation.review.mapNotNull { it.change } +
            listOfNotNull(creation.next?.answer)
    }

    @Test
    fun `every recorded moment is read into what a session shows`() {
        // Given
        val expected = listOf(
            "camp", "camp-after-the-rest", "card-spoils", "card-treasure", "combat-aiming", "combat-begun", "combat-dying", "combat-first-round", "combat-first-turn", "combat-gained", "combat-lit", "combat-moving", "combat-picked",
            "combat-picking", "combat-round-two", "combat-struck", "combat-walked", "combat-won", "creation-abilities", "creation-background",
            "creation-class", "creation-name", "creation-review", "creation-skills", "creation-species", "creation-ways-in",
            "level-up-hit-points", "level-up-skill", "level-up-spell", "rolls", "sheet-changing-gear", "sheet-in-a-fight", "shop", "shop-after-buying",
            "short-rest",
        )

        // When
        val actual = RecordedView.names.filter { readAll(RecordedView.of(it)).isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the treasure found on the road reads as recorded`() {
        // Given
        val expected = Card("Found", Card.Icon.Coin, listOf("12 gp", "Spell Scroll (Magic Missile)"), "Purse: 12 gp")

        // When
        val actual = RecordedView.of("card-treasure").card

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every answer a moment holds is an option of its decision unless the decision takes answers typed in`() {
        // Given
        val expected = emptyMap<String, List<Option.Id>>()

        // When
        val actual = RecordedView.names.map(RecordedView::of).zip(RecordedView.names)
            .filterNot { (view, _) -> view.decision.takesTyped }
            .associate { (view, name) -> name to answersOf(view).filterNot(view.decision.options::contains) }
            .filterValues { it.isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `changing gear at a rest reads the shortbow offered and the potion not offered saying why`() {
        // Given
        val expected = listOf(
            Sheet.Answer(Option.Id("stow:srd52:item/shortbow"), "Stow", "Change gear between choices, outside a fight", offered = true),
            Sheet.Answer(Option.Id("drink:srd52:item/potion-of-healing"), "Drink", "Already at full health", offered = false),
        )

        // When
        val actual = RecordedView.of("sheet-changing-gear").party.first().sections.single { it.title == "Equipment" }.rows
            .filter { it.label in setOf("Shortbow", "Potion of Healing") }.mapNotNull { it.answer }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rolls read a list for each input the run had taken`() {
        // Given
        val expected = RecordedView.of("rolls").inputs

        // When
        val actual = RecordedView.of("rolls").rolls.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rolls read each roll at the input it came in with whether it succeeded or hit`() {
        // Given
        val firstVolley = 5
        val expected = listOf(
            Roll("Bram", "Guiding Bolt → Goblin Warrior", "19 + 4 = 23 vs AC 17", Roll.Outcome.Hit),
            Roll("Goblin Warrior", "Damage taken", "13 radiant", Roll.Outcome.None),
            Roll("Oren", "Heavy Crossbow → Goblin Chief", "5 + 5 = 10 vs AC 15", Roll.Outcome.Miss),
            Roll("Goblin Chief", "Scimitar → Tobin", "12 + 4 = 16 vs AC 18", Roll.Outcome.Miss),
        )

        // When
        val actual = RecordedView.of("rolls").rolls[firstVolley]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tams stall reads a ware with the option that trades it and none for the potion the purse cannot pay`() {
        // Given
        val expected = listOf(
            Shop.Ware("Potion of Healing", "Heals 2d4 + 2", "50 gp", "Not enough gold", null),
            Shop.Ware("Dagger", "1d4 piercing, Finesse, Light, Thrown", "2 gp", null, Option.Id("buy:srd52:item/dagger")),
        )

        // When
        val actual = RecordedView.of("shop").shop.buy.take(expected.size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sheet in a fight reads its saving throws marked proficient`() {
        // Given
        val expected = Sheet.Section(
            "Saving throws", Sheet.Section.Layout.Marks, "proficient",
            listOf(
                Sheet.Row("Strength", "-1", null, null, marked = false),
                Sheet.Row("Dexterity", "+2", null, null, marked = false),
                Sheet.Row("Constitution", "+2", null, null, marked = false),
                Sheet.Row("Intelligence", "+5", null, null, marked = true),
                Sheet.Row("Wisdom", "+3", null, null, marked = true),
                Sheet.Row("Charisma", "+0", null, null, marked = false),
            ),
        )

        // When
        val actual = RecordedView.of("sheet-in-a-fight").party.first().sections.single { it.title == "Saving throws" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight on the road reads its turn order with whose turn it is where each stands the goblins pictures and what can be done to each`() {
        // Given
        val halfCover = HALF_COVER
        val expected = listOf(
            Combat.Fighter(ActorId("companion-2"), "Bram", Combat.Side.Ally, acting = false, listOf("HP 11 of 11"), Combat.Square(5, 6), Likeness(PicturePath.of("plugins/rules/srd52/assets/cleric.webp")), reach = 1, health = 1f),
            Combat.Fighter(
                ActorId("companion-1"), "Tobin", Combat.Side.Ally, acting = false, listOf("HP 12 of 12", "concentrating on Bless"), Combat.Square(9, 6), Likeness(PicturePath.of("plugins/rules/srd52/assets/paladin.webp")),
                reach = 1, cover = halfCover, health = 1f,
            ),
            Combat.Fighter(
                ActorId("companion-3"), "Oren", Combat.Side.Ally, acting = false, listOf("HP 12 of 12", "concentrating on Hunter’s Mark"), Combat.Square(4, 5), Likeness(PicturePath.of("plugins/rules/srd52/assets/ranger.webp")),
                options("spell:srd52:spell/mage-armor|companion-3", "tactic:help|companion-3"), reach = 1, health = 1f,
            ),
            Combat.Fighter(
                ActorId("rearguard:goblin-warrior-1"), "Goblin Warrior", Combat.Side.Enemy, acting = false, listOf("Down", "dead"), Combat.Square(10, 2),
                Likeness(PicturePath.of("plugins/adventures/goblin-ambush/assets/goblin-warrior.webp")), whyNot = "Goblin Warrior is out of reach. Move closer first.",
                health = 0f, kind = Combat.Fighter.Kind("Goblin Warrior", PicturePath.of("plugins/adventures/goblin-ambush/assets/goblin-warrior.webp")),
                armour = "Armor Class 15",
            ),
            Combat.Fighter(
                ActorId("rearguard:chief-1"), "Goblin Chief", Combat.Side.Enemy, acting = false, listOf("Unhurt"), Combat.Square(10, 7),
                Likeness(PicturePath.of("plugins/adventures/goblin-ambush/assets/goblin-chief.webp")),
                options(
                    "throw:srd52:item/dagger|rearguard:chief-1", "weapon:srd52:item/shortbow|rearguard:chief-1",
                    "item:srd52:item/spell-scroll-magic-missile|rearguard:chief-1", "spell:srd52:spell/fire-bolt|rearguard:chief-1",
                    "spell:srd52:spell/ray-of-frost|rearguard:chief-1", "spell:srd52:spell/magic-missile|rearguard:chief-1",
                ),
                reach = 1, cover = halfCover, health = 1f,
                kind = Combat.Fighter.Kind("Goblin Chief", PicturePath.of("plugins/adventures/goblin-ambush/assets/goblin-chief.webp")),
                armour = "Armor Class 17, with half cover",
            ),
            Combat.Fighter(
                ActorId.PLAYER, "Corin Vale", Combat.Side.Ally, acting = true, listOf("HP 8 of 8"), Combat.Square(5, 4), Likeness(PicturePath.of("plugins/rules/srd52/assets/wizard.webp")),
                options(
                    "item:srd52:item/spell-scroll-magic-missile|pick", "item:srd52:item/spell-scroll-magic-missile|all", "spell:srd52:spell/light|player",
                    "spell:srd52:spell/magic-missile|pick", "spell:srd52:spell/magic-missile|all", "spell:srd52:spell/sleep|aim",
                    "spell:srd52:spell/mage-armor|player", "tactic:dash", "tactic:dodge", "tactic:disengage", "flee", "pass",
                ),
                health = 1f,
            ),
        )

        // When
        val actual = RecordedView.of("combat-first-turn").combat.fighters

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight on the road reads its board whole on the road map with its pines rocks and brambles`() {
        // Given
        val walls = setOf(
            Combat.Square(0, 0), Combat.Square(0, 1), Combat.Square(0, 2), Combat.Square(0, 8), Combat.Square(0, 9), Combat.Square(0, 10),
            Combat.Square(1, 0), Combat.Square(1, 1), Combat.Square(1, 9), Combat.Square(1, 10), Combat.Square(2, 0), Combat.Square(2, 10),
            Combat.Square(3, 0), Combat.Square(3, 10), Combat.Square(6, 0), Combat.Square(7, 0), Combat.Square(7, 10), Combat.Square(8, 0),
            Combat.Square(8, 1), Combat.Square(8, 10), Combat.Square(9, 0), Combat.Square(9, 1), Combat.Square(9, 10), Combat.Square(10, 10),
            Combat.Square(13, 0), Combat.Square(13, 9), Combat.Square(13, 10), Combat.Square(14, 0), Combat.Square(14, 1), Combat.Square(14, 8),
            Combat.Square(14, 9), Combat.Square(14, 10), Combat.Square(15, 0), Combat.Square(15, 1), Combat.Square(15, 8), Combat.Square(15, 9),
            Combat.Square(15, 10),
        )
        val ground = listOf(
            Combat.Board.Ground(Combat.Square(8, 2), Combat.Board.Ground.Kind.Difficult),
            Combat.Board.Ground(Combat.Square(9, 2), Combat.Board.Ground.Kind.Difficult),
            Combat.Board.Ground(Combat.Square(11, 7), Combat.Board.Ground.Kind.Difficult),
            Combat.Board.Ground(Combat.Square(12, 7), Combat.Board.Ground.Kind.Difficult),
            Combat.Board.Ground(Combat.Square(4, 9), Combat.Board.Ground.Kind.Difficult),
            Combat.Board.Ground(Combat.Square(5, 9), Combat.Board.Ground.Kind.Difficult),
            Combat.Board.Ground(Combat.Square(4, 1), Combat.Board.Ground.Kind.HalfCover),
            Combat.Board.Ground(Combat.Square(12, 1), Combat.Board.Ground.Kind.HalfCover),
            Combat.Board.Ground(Combat.Square(1, 3), Combat.Board.Ground.Kind.HalfCover),
            Combat.Board.Ground(Combat.Square(13, 3), Combat.Board.Ground.Kind.HalfCover),
            Combat.Board.Ground(Combat.Square(6, 5), Combat.Board.Ground.Kind.HalfCover),
            Combat.Board.Ground(Combat.Square(7, 5), Combat.Board.Ground.Kind.HalfCover),
            Combat.Board.Ground(Combat.Square(2, 7), Combat.Board.Ground.Kind.HalfCover),
            Combat.Board.Ground(Combat.Square(6, 8), Combat.Board.Ground.Kind.HalfCover),
            Combat.Board.Ground(Combat.Square(9, 9), Combat.Board.Ground.Kind.HalfCover),
        )
        val risky = setOf(Combat.Square(10, 9), Combat.Square(11, 9), Combat.Square(11, 10))
        val map = Combat.Board.BattleMap(PicturePath.of("plugins/adventures/goblin-ambush/assets/road-map.webp"), Combat.Board.BattleMap.Crop(0, 0, 1600, 1100))
        val expected = Combat.Board(16, 11, map, walls, ground, risky)

        // When
        val actual = RecordedView.of("combat-first-turn").combat.board?.let { Combat.Board(it.columns, it.rows, it.map, it.walls, it.ground, it.risky) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight on the road reads the six corners among the trees as never seen and every other square seen now`() {
        // Given
        val corners = setOf(Combat.Square(0, 0), Combat.Square(0, 10), Combat.Square(14, 10), Combat.Square(15, 0), Combat.Square(15, 9), Combat.Square(15, 10))
        val inSight = (0 until 11).flatMap { y -> (0 until 16).map { x -> Combat.Square(x, y) } }.toSet() - corners
        val expected = Combat.Board.Fog(revealed = inSight, seen = inSight)

        // When
        val actual = RecordedView.of("combat-first-turn").combat.board?.fog

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the light the wizard casts reads as lit squares within its reach as far as the board goes`() {
        // Given
        val expected = (0..8).flatMap { y -> (1..9).map { x -> Combat.Square(x, y) } }.toSet()

        // When
        val actual = RecordedView.of("combat-lit").combat.board?.ground.orEmpty().filter { it.kind == Combat.Board.Ground.Kind.Lit }.map { it.square }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the wizard has cast the light each goblin reads that no attack is left this turn`() {
        // Given
        val expected = listOf("You have no attack left this turn.", "You have no attack left this turn.")

        // When
        val actual = RecordedView.of("combat-lit").combat.fighters.filter { it.side == Combat.Side.Enemy }.map { it.whyNot }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every option aimed at a fighter is one of the choices drawn so a narrowed list loses none`() {
        // Given
        val recordings = listOf("combat-first-turn", "combat-lit", "combat-moving", "combat-picking", "combat-picked", "combat-aiming")
        val expected = emptyList<Option.Id>()

        // When
        val actual = recordings.flatMap { recorded ->
            val drawn = RecordedView.of(recorded).choices.flatMap { group -> group.choices.map { it.option } }.toSet()
            RecordedView.of(recorded).combat.fighters.flatMap { it.aimedAt }.filterNot { it in drawn }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the wizards turn the square by the pines answers move and then the square by the route walked there spending two thirds of the movement`() {
        // Given
        val expected = Combat.Board.Spot(
            Combat.Square(4, 0), options("move", "4,0"), "20 ft", "20 ft", listOf(Combat.Square(4, 3), Combat.Square(3, 2), Combat.Square(3, 1), Combat.Square(4, 0)),
            spends = 2f / 3,
        )

        // When
        val actual = RecordedView.of("combat-first-turn").combat.board?.spots?.first { it.square == expected.square }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked where to move each square answers itself alone`() {
        // Given
        val expected = Combat.Board.Spot(Combat.Square(9, 7), options("9,7"), "J8 (20 ft)", "20 ft", emptyList(), spends = 2f / 3)

        // When
        val actual = RecordedView.of("combat-moving").combat.board?.spots?.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once ten feet are walked the square beside the wizard spends a sixth of the turns whole movement`() {
        // Given
        val expected = 1f / 6

        // When
        val actual = RecordedView.of("combat-walked").combat.board?.spots?.first { it.square == Combat.Square(8, 4) }?.spends

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square an area is aimed at spends none of the movement`() {
        // Given
        val expected: Float? = null

        // When
        val actual = RecordedView.of("combat-aiming").combat.board?.spots?.first()?.spends

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizards first turn reads nothing spent all thirty feet left and end your turn marked`() {
        // Given
        val marks = listOf(Combat.Turn.Mark("Action", spent = false), Combat.Turn.Mark("Bonus action", spent = false), Combat.Turn.Mark("Reaction", spent = false))
        val expected = Combat.Turn(marks, Combat.Turn.Movement(1f, "30 of 30 ft left")) to Option.Id("pass")

        // When
        val fight = RecordedView.of("combat-first-turn").combat
        val actual = fight.turn to fight.endTurn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizards turn once ten feet are walked reads two thirds of the movement left`() {
        // Given
        val expected = Combat.Turn.Movement(2f / 3, "20 of 30 ft left")

        // When
        val actual = RecordedView.of("combat-walked").combat.turn?.movement

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizards turn once light is cast reads the action spent and the rest not`() {
        // Given
        val expected = listOf("Action" to true, "Bonus action" to false, "Reaction" to false)

        // When
        val actual = RecordedView.of("combat-lit").combat.turn?.marks.orEmpty().map { it.said to it.spent }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `move asking where to reads no end turn marked since the decision offers none`() {
        // Given
        val expected: Option.Id? = null

        // When
        val actual = RecordedView.of("combat-moving").combat.endTurn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one dart of magic missile at the chief reads one of three chosen with no cast yet and the chief chosen once`() {
        // Given
        val expected = Combat.Picking("1 of 3 chosen", null, Option.Id("back")) to listOf("Goblin Chief" to 1)

        // When
        val fight = RecordedView.of("combat-picking").combat
        val actual = fight.picking to fight.fighters.filter { it.chosen > 0 }.map { it.name to it.chosen }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `all three darts at the chief read three of three chosen with cast offered and the chief chosen three times`() {
        // Given
        val expected = Combat.Picking("3 of 3 chosen", Option.Id("cast"), Option.Id("back")) to listOf("Goblin Chief" to 3)

        // When
        val fight = RecordedView.of("combat-picked").combat
        val actual = fight.picking to fight.fighters.filter { it.chosen > 0 }.map { it.name to it.chosen }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sleep aimed at the chiefs square reads the square answering itself saying whom it catches and landing on the nine round it`() {
        // Given
        val chief = Combat.Square(10, 7)
        val expected = Combat.Board.Spot(
            chief, options("10,7"), "K8: catches Goblin Chief", null, emptyList(),
            area = (6..8).flatMap { y -> (9..11).map { x -> Combat.Square(x, y) } }.toSet(),
        )

        // When
        val actual = RecordedView.of("combat-aiming").combat.board?.spots?.first { it.square == chief }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sleep aimed at the corner lands only on the squares the board has`() {
        // Given
        val expected = setOf(Combat.Square(0, 0), Combat.Square(1, 0), Combat.Square(0, 1), Combat.Square(1, 1))

        // When
        val actual = RecordedView.of("combat-aiming").combat.board?.spots?.first { it.square == Combat.Square(0, 0) }?.area

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sleep aimed reads the bar asking where it lands and back with nothing to cast`() {
        // Given
        val expected = Combat.Picking("Choose where it lands", null, Option.Id("back"))

        // When
        val actual = RecordedView.of("combat-aiming").combat.picking

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight once the goblin warrior fell asleep reads what the last answer brought about in order`() {
        // Given
        val warrior = ActorId("rearguard:goblin-warrior-1")
        val chief = ActorId("rearguard:chief-1")
        val expected = listOf(
            Cue.Rolled(warrior, ActorId.PLAYER, Roll("Goblin Warrior", "Shortbow → Corin Vale", "3 + 4 = 7 vs AC 12", Roll.Outcome.Miss, Roll.Kept(20, 3), foe = true)),
            Cue.Rolled(chief, ActorId.PLAYER, Roll("Goblin Chief", "Scimitar → Corin Vale", "1 + 4 = 5 vs AC 12, natural 1", Roll.Outcome.Miss, Roll.Kept(20, 1), foe = true)),
            Cue.Gained(warrior, "Prone", "Goblin Warrior is prone."),
            Cue.Gained(warrior, "Incapacitated", "Goblin Warrior is incapacitated."),
            Cue.Hurt(chief, 5, "Goblin Chief takes 5 psychic damage."),
        )

        // When
        val actual = RecordedView.of("combat-gained").cues

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin warrior asleep reads each condition it is under by its mark and its name`() {
        // Given
        val expected = listOf(Combat.Condition("Pr", "Prone"), Combat.Condition("In", "Incapacitated"))

        // When
        val actual = RecordedView.of("combat-gained").combat.fighters.single { it.name == "Goblin Warrior" }.conditions

        // Then
        assertEquals(expected, actual)
    }

    private fun options(vararg ids: String): List<Option.Id> = ids.map(Option::Id)
}

private val HALF_COVER = Combat.Cover("+2", "Half cover: +2 to AC and Dexterity saves")
