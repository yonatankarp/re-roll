package com.yonatankarp.reroll.save.run

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.log.Save
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.save.record.Flawed
import com.yonatankarp.reroll.save.record.Stored
import com.yonatankarp.reroll.save.system.SystemRecords

/**
 * Saves of runs under one rule system stored as records and read back, the system's own things through its [system]
 * seam, for a save format to encode: whose run a save is, and its log, each input with everything it brought about,
 * every input, event, frame and effect a record naming its kind. Another system's save, a kind nothing here knows, and
 * a field missing or of another shape each leave the record unreadable, for the first found. Which version of its
 * layout a save is in is its format's to say, as the format writes it.
 */
class StoredSaves<S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent>(
    private val system: SystemRecords<S, F, R, E, V>,
) {
    private val run = RunRecords(system)

    /** [save], as a record. */
    fun write(save: Save<S, F, R, E, V>): Stored.Record = Stored.Record(
        mapOf(
            "system" to Stored.Text(save.header.system.toString()),
            "adventure" to Stored.Text(save.header.adventure.toString()),
            "seed" to Stored.Text(save.header.seed.toString()),
            "log" to Stored.Listed(save.log.map(::write)),
        ),
    )

    /** The save [record] holds, as it was written, or the first flaw found in it. */
    fun read(record: Stored.Record): SaveFormat.Read<S, F, R, E, V> = when (val read = Fields.read(record, ::readSave)) {
        is Fields.Read.Value -> SaveFormat.Read.Saved(read.value)
        is Fields.Read.Refused -> SaveFormat.Read.Unreadable(read.flaw)
    }

    private fun readSave(fields: Fields): Save<S, F, R, E, V> {
        val saved = fields.text("system")
        if (saved != system.system.toString()) throw Flawed(SaveFlaw.AnotherSystem(saved, system.system))
        val header = Save.Header(system.system, fields.value("adventure", PluginId::parse), fields.value("seed", Seed::parse))
        return Save(header, fields.list("log", Item.record(::readEntry)))
    }

    private fun write(entry: LogEntry<S, F, R, E, V>): Stored.Record =
        Stored.Record(mapOf("input" to write(entry.input), "events" to Stored.Listed(entry.events.map(run::write))))

    private fun readEntry(fields: Fields) =
        LogEntry(fields.record("input", ::readInput), fields.list("events", Item.record(run::readHappened)))

    private val inputs = KindTable<Input>()
    private val start = inputs.kind(
        "start",
        { input: Input.Start ->
            listOf(
                "settings" to Stored.Record(
                    input.settings.entries.associate { (setting, option) -> setting.value to Stored.Text(option.value) },
                ),
            )
        },
    ) { fields -> Input.Start(fields.map("settings", SystemSetting::Id, Item.value(Option::Id))) }
    private val answer = inputs.kind(
        "answer",
        { input: Input.Answer -> listOf("decision" to Stored.Text(input.decision), "option" to Stored.Text(input.option.value)) },
    ) { fields -> Input.Answer(fields.text("decision"), fields.value("option", Option::Id)) }

    private fun write(input: Input): Stored.Record = when (input) {
        is Input.Start -> start.write(input)
        is Input.Answer -> answer.write(input)
    }

    private fun readInput(fields: Fields): Input = fields.ofKind { kind -> inputs.read(kind, fields) }
}
