package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.Cost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * A view of d6 that words and gathers as the chronicle does and shows the party with answers on their rows, whether
 * or not the decision waited on offers them: the hero's gear and the hound's tricks, as [theHerosGear] and
 * [theHoundsTricks] give them.
 */
internal object Outfitter : SystemView<D6State, D6Frame, ChooseCost, LuckChanged> by Chronicle {
    override fun party(state: D6State): List<Sheet> = listOf(theHerosGear(), theHoundsTricks())
}

/** The rows of the hero's gear, each with its answer as given: [luck], [time], [lantern] and [rope]. */
internal fun theHerosGear(
    luck: Sheet.Answer? = Sheet.Answer(Cost.SpendLuck.option, "Spend", null),
    time: Sheet.Answer? = Sheet.Answer(Cost.TakeTime.option, "Take", "Between fights"),
    lantern: Sheet.Answer? = Sheet.Answer(Option.Id("light"), "Light", "In the dark"),
    rope: Sheet.Answer? = Sheet.Answer(Option.Id("climb"), "Climb", null),
) = Sheet(
    ActorId.PLAYER, "The hero", "A wanderer", listOf(Sheet.Row("Luck", "0")), listOf("Rested"),
    listOf(
        Sheet.Section(
            "Gear", Sheet.Section.Layout.List, null,
            listOf(
                Sheet.Row("Luck", "A coin", answer = luck),
                Sheet.Row("Time", "An hourglass", note = "Sand running", answer = time),
                Sheet.Row("Lantern", "Unlit", detail = "Burns for an hour", answer = lantern),
                Sheet.Row("Rope", "50 feet", marked = true, answer = rope),
            ),
        ),
        Sheet.Section("Virtues", Sheet.Section.Layout.Marks, "practised", listOf(Sheet.Row("Patience", "+1", marked = true))),
    ),
)

/** The rows of the hound's tricks, each with its answer as given: [bite] and [fetch]. */
internal fun theHoundsTricks(
    bite: Sheet.Answer? = Sheet.Answer(Cost.SpendLuck.option, "Bite", null),
    fetch: Sheet.Answer? = Sheet.Answer(Cost.TakeTime.option, "Fetch", "When called"),
) = Sheet(
    ActorId("hound"), "The hound", null, emptyList(), emptyList(),
    listOf(Sheet.Section("Tricks", Sheet.Section.Layout.Boxes, null, listOf(Sheet.Row("Bite", "1d4", answer = bite), Sheet.Row("Fetch", "Good", answer = fetch)))),
)
