package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import kotlin.time.Instant

/** The card of [session] saved by whoever [kind] names at [savedAt], from what the session shows. */
internal fun cardOf(session: Session, kind: SaveCard.Kind, savedAt: Instant): SaveCard = SaveCard(
    kind,
    savedAt,
    session.sceneTitle?.takeIf { it.isNotBlank() },
    session.picture,
    session.party.firstOrNull()?.let(::heroOf),
    session.ended != null,
    session.inputs.size,
)

/**
 * Who [sheet] shows, as a save's card names the hero: its title, with the line under it after a comma when it says
 * more, then its first figure, its value before its label ("Ash, Human fighter · 9 of 12 Hit points"); none when the
 * sheet says nothing.
 */
private fun heroOf(sheet: Sheet): String? = listOfNotNull(
    listOfNotNull(sheet.title, sheet.subtitle?.takeIf { it != sheet.title }).filter { it.isNotBlank() }.joinToString(", "),
    sheet.summary.firstOrNull()?.let { "${it.value} ${it.label}" },
).filter { it.isNotBlank() }.joinToString(" · ").takeIf { it.isNotBlank() }
