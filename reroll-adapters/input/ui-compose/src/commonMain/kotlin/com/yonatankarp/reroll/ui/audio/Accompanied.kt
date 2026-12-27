package com.yonatankarp.reroll.ui.audio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.yonatankarp.reroll.application.port.input.sound.ReadSound
import kotlin.coroutines.CoroutineContext

/**
 * The sound of the game's runs, played on the speakers [speakers] opens for as long as the game is shown, at the
 * player's [sound] as it is now, recordings read through [readSound] on [worker]; or none where no speakers open, and
 * the game is played in silence.
 */
@Composable
fun accompanied(
    speakers: (fill: (frames: Int) -> FloatArray) -> Speaker?,
    readSound: ReadSound,
    sound: SoundSettings,
    worker: CoroutineContext,
): Accompanist? {
    val scope = rememberCoroutineScope()
    val mixer = remember { Mixer(sound.volume) }
    val speaker = remember(speakers) { speakers(mixer::render) }
    DisposableEffect(speaker) { onDispose { speaker?.close() } }
    val accompaniment = remember(speaker, readSound) {
        speaker?.let { Accompaniment(mixer, readSound, ::gameSound, scope, worker, sound) }
    }
    LaunchedEffect(accompaniment, sound) { accompaniment?.settle(sound) }
    return accompaniment
}
