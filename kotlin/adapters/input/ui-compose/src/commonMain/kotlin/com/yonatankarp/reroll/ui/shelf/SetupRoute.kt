package com.yonatankarp.reroll.ui.shelf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.ReadPicture
import com.yonatankarp.reroll.application.port.input.content.SettingsFor
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.frame.LocalWidthClass

/**
 * The setup of a new run of [adventure] as the frame shows it: its holder over [settingsFor] and [readPicture], drawn
 * at the frame's width class, sending up the options chosen as the run begins ([onBegin]) and the way back ([onBack]).
 */
@Composable
fun SetupRoute(
    adventure: AdventureCard,
    settingsFor: SettingsFor,
    readPicture: ReadPicture,
    onBegin: (Map<SystemSetting.Id, Option.Id>) -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val holder = remember(adventure, settingsFor, readPicture) { SetupHolder(adventure, settingsFor, readPicture, scope) }
    val screen by holder.screen.collectAsState()
    Setup(screen, LocalWidthClass.current, holder::choose, onBegin, onBack)
}
