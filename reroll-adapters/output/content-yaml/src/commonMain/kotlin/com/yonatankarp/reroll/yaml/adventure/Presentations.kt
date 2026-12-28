package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import com.yonatankarp.reroll.application.port.output.Presentation

// The one voice the recorded readings are kept for.
private const val VOICE = "af_heart"

/**
 * How the adventure in the plugin at [root] shows its [scenes]: each one's title where it writes one; its painting
 * where its picture, under the plugin's folder, is one a picture is read as, a picture of another kind showing
 * nothing; the sound behind each of its texts, the one it names, else the one the text suggests, else the sound of the
 * place it stands in; and where in the plugin's narration folder the recorded reading of each text would be, named for
 * the text's hash, none for an empty text; and the adventure's [map], under the plugin's folder, if it draws one.
 */
internal fun presentationOf(root: String, scenes: List<SceneDraft>, chapters: Map<String, PicturePath> = emptyMap(), adventure: String = "", map: String? = null): Presentation {
    val places = placesOf(scenes)
    return Presentation(
        scenes.mapNotNull { scene -> scene.title?.let { scene.id to it } }.toMap(),
        scenes.mapNotNull { scene -> scene.art?.let { PicturePath.parse("$root/$it") }?.let { scene.id to it } }.toMap(),
        scenes.associate { scene ->
            scene.id to scene.texts.associateWith { text -> soundOf(scene.ambience, text, places.getValue(scene.id)) }
        },
        scenes.flatMap { it.texts }.filter { it.isNotEmpty() }.mapNotNull { text ->
            SoundPath.parse("$root/narration/$VOICE/${textHash(text)}.ogg")?.let { text to it }
        }.toMap(),
        scenes.mapNotNull { scene -> chapters["$adventure:${scene.id}"]?.let { scene.id to it } }.toMap(),
        map = map?.let { PicturePath.parse("$root/$it") },
    )
}

// Every text a scene can show: its own and each of its variants'.
private val SceneDraft.texts: List<String> get() = listOf(text) + textVariants.map { it.second }

// What a scene names, else what its text suggests, else the sound of the place it stands in.
private fun soundOf(named: Ambience?, text: String, place: Ambience): Ambience =
    named ?: guessAmbience(text).takeUnless { it == Ambience.None } ?: place
