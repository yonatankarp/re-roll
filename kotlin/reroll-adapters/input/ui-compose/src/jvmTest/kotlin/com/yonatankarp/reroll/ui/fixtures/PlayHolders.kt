package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.ui.audio.Accompanist
import com.yonatankarp.reroll.ui.frame.PictureCache
import com.yonatankarp.reroll.ui.table.Opening
import com.yonatankarp.reroll.ui.table.PlayHolder
import com.yonatankarp.reroll.ui.table.RunCases
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock

/** A [PlayHolder] of a run of [adventure], its pictures decoded through a cache of its own over [cases]' pictures. */
fun playHolder(
    adventure: AdventureCard,
    opening: Opening,
    cases: RunCases,
    scope: CoroutineScope,
    worker: CoroutineContext = Dispatchers.Default,
    clock: Clock = Clock.System,
    accompanist: Accompanist? = null,
) = PlayHolder(adventure, opening, cases, scope, worker, clock, accompanist, PictureCache(cases.readPicture))
