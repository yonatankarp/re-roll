package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.ability.ScoreMethod
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.Sheet
import com.yonatankarp.reroll.dnd.system.SheetChange
import com.yonatankarp.reroll.dnd.system.sheetOf
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.save.record.Stored

/**
 * A hero's sheet as a save holds it: the part looked at, how its scores are set, its class, species and background by
 * id, its scores and increase, each choice's picks by the choice's key, and the name typed, if any. It is read back
 * as the [rulebook] completes such a sheet, so a sheet the rules would not hold as written is refused. What is picked
 * is written by [builds].
 */
internal class SheetRecords(private val rulebook: Rulebook, private val builds: BuildRecords) {
    fun write(sheet: Sheet): Stored.Record = fieldsOf(
        "at" to sheet.at.name.stored,
        "method" to sheet.method.name.stored,
        "class" to sheet.characterClass.id.toString().stored,
        "species" to sheet.species.id.toString().stored,
        "background" to sheet.background.id.toString().stored,
        "base" to sheet.base.stored,
        "increase" to written(sheet.increase),
        "picks" to objects(sheet.picks.entries) { (slot, picks) ->
            fieldsOf("slot" to slot.stored, "picks" to objects(picks, builds::write))
        },
        "originPicks" to objects(sheet.originPicks.entries) { (slot, picks) ->
            fieldsOf("slot" to slot.stored, "picks" to objects(picks, builds::write))
        },
        "name" to sheet.name?.stored,
    )

    fun sheet(fields: Fields): Sheet = requireNotNull(
        rulebook.sheetOf(
            fields.value("at", ::section),
            fields.value("method", ::method),
            fields.value("class", builds::characterClass),
            fields.value("species", ::species),
            fields.value("background", ::background),
            abilityScores(fields.map("base", ::ability, Item.whole)),
            fields.map("increase", ::ability, Item.whole),
            fields.list("picks", Item.record { it.value("slot") { slot -> slot } to it.list("picks", Item.record(builds::pick)) }).toMap(),
            fields.list("originPicks", Item.record { it.value("slot") { slot -> slot } to it.list("picks", Item.record(builds::originPick)) }).toMap(),
            fields.textOrNull("name"),
        ),
    ) { "A sheet the rules would not hold as written" }

    fun write(change: SheetChange): Stored.Record = when (change) {
        is SheetChange.Next -> tagged("next", "section" to change.section.name.stored)
        SheetChange.Accept -> tagged("accept")
        is SheetChange.Look -> tagged("look", "section" to change.section.name.stored)
        is SheetChange.ChooseSpecies -> tagged("chooseSpecies", "species" to change.species.id.toString().stored)
        is SheetChange.ChooseClass -> tagged("chooseClass", "class" to change.characterClass.id.toString().stored)
        is SheetChange.ChooseBackground -> tagged("chooseBackground", "background" to change.background.id.toString().stored)
        is SheetChange.ChooseMethod -> tagged("chooseMethod", "method" to change.method.name.stored)
        is SheetChange.ChooseScores -> tagged("chooseScores", "scores" to change.scores.stored)
        is SheetChange.ChooseIncrease -> tagged("chooseIncrease", "increase" to written(change.increase))
        is SheetChange.ChoosePicks ->
            tagged("choosePicks", "slot" to change.slot.stored, "picks" to objects(change.picks, builds::write))
        is SheetChange.ChooseOriginPicks ->
            tagged("chooseOriginPicks", "slot" to change.slot.stored, "picks" to objects(change.picks, builds::write))
        is SheetChange.Name -> tagged("name", "name" to change.name.stored)
    }

    fun change(fields: Fields): SheetChange = fields.oneOf(changes)

    private val changes: Map<String, (Fields) -> SheetChange> = mapOf(
        "next" to { fields -> SheetChange.Next(fields.value("section", ::section)) },
        "accept" to { _ -> SheetChange.Accept },
        "look" to { fields -> SheetChange.Look(fields.value("section", ::section)) },
        "chooseSpecies" to { fields -> SheetChange.ChooseSpecies(fields.value("species", ::species)) },
        "chooseClass" to { fields -> SheetChange.ChooseClass(fields.value("class", builds::characterClass)) },
        "chooseBackground" to { fields -> SheetChange.ChooseBackground(fields.value("background", ::background)) },
        "chooseMethod" to { fields -> SheetChange.ChooseMethod(fields.value("method", ::method)) },
        "chooseScores" to { fields -> SheetChange.ChooseScores(abilityScores(fields.map("scores", ::ability, Item.whole))) },
        "chooseIncrease" to { fields -> SheetChange.ChooseIncrease(fields.map("increase", ::ability, Item.whole)) },
        "choosePicks" to { fields ->
            SheetChange.ChoosePicks(fields.value("slot") { it }, fields.list("picks", Item.record(builds::pick)))
        },
        "chooseOriginPicks" to { fields ->
            SheetChange.ChooseOriginPicks(fields.value("slot") { it }, fields.list("picks", Item.record(builds::originPick)))
        },
        "name" to { fields -> SheetChange.Name(fields.value("name") { it.takeIf(SheetChange.Name.TYPED::takes) }) },
    )

    private fun species(text: String) = ContentId.parse(text)?.let(rulebook::species)

    private fun background(text: String) = ContentId.parse(text)?.let(rulebook::background)

    private fun section(name: String): Sheet.Section? = named(Sheet.Section.entries, name)

    private fun method(name: String): ScoreMethod? = named(ScoreMethod.entries, name)
}
