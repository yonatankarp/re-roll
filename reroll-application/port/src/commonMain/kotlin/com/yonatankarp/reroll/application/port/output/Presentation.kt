package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.library.BookSection
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import com.yonatankarp.reroll.story.scene.Scene

/**
 * How an adventure's scenes are shown, kept beside its story since no rule reads it: the title of each scene that
 * writes one ([titles]), the painting of each that shows one ([pictures]), the sound heard behind each of a scene's
 * texts ([ambiences]), where the recorded reading of each text any scene shows would be ([readings]), and the picture
 * of the adventure's [map], if it draws one. Its maps are
 * kept as they are now whatever becomes of those given. What each scene links of the books for the DM ([sections]) is
 * worked out when it is first asked for.
 */
class Presentation(
    titles: Map<Scene.Id, String>,
    pictures: Map<Scene.Id, PicturePath>,
    ambiences: Map<Scene.Id, Map<String, Ambience>> = emptyMap(),
    readings: Map<String, SoundPath> = emptyMap(),
    chapters: Map<Scene.Id, PicturePath> = emptyMap(),
    private val linked: (Scene.Id) -> List<BookSection> = { emptyList() },
    /** The picture of the adventure's map, its scenes pinned on it, or none where it draws none. */
    val map: PicturePath? = null,
) {
    private val titles: Map<Scene.Id, String> = titles.toMap()
    private val pictures: Map<Scene.Id, PicturePath> = pictures.toMap()
    private val ambiences: Map<Scene.Id, Map<String, Ambience>> = ambiences.mapValues { it.value.toMap() }
    private val readings: Map<String, SoundPath> = readings.toMap()
    private val chapters: Map<Scene.Id, PicturePath> = chapters.toMap()

    /** The title of [scene]: its own, or else its id read as words, each dash a space and the first letter a capital. */
    fun title(scene: Scene.Id): String =
        titles[scene] ?: scene.toString().replace('-', ' ').replaceFirstChar { it.uppercase() }

    /** The picture of the chapter [scene] opens, or none where it opens none. */
    fun chapterPicture(scene: Scene.Id): PicturePath? = chapters[scene]

    /** The painting [scene] shows, or none. */
    fun picture(scene: Scene.Id): PicturePath? = pictures[scene]

    /** The sound heard behind [scene] while it reads as [text]; quiet for a text it never shows. */
    fun ambience(scene: Scene.Id, text: String): Ambience = ambiences[scene]?.get(text) ?: Ambience.None

    /** The sections of the books [scene] links for the DM who runs it, in the order its content names them. */
    fun sections(scene: Scene.Id): List<BookSection> = linked(scene)

    /** This presentation, its scenes linking the books' [sections] in place of those it links. */
    fun linking(sections: (Scene.Id) -> List<BookSection>): Presentation =
        Presentation(titles, pictures, ambiences, readings, chapters, sections, map)

    /** Where the recorded reading of [text] would be, or none for a text no scene shows; the file may not be there. */
    fun reading(text: String): SoundPath? = readings[text]
}
