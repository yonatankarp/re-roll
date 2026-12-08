package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug

/** The road scene's own choice, as the story asks it: any answer resolves the road's choice. */
object TheRoadsChoice : Resume<StoryFrame.ResolveChoice> {
    private val ROAD = Scene.Id(requireNotNull(Slug.parse("road")))

    override fun answered(answer: Option.Id): StoryFrame.ResolveChoice = StoryFrame.ResolveChoice(ROAD, answer)
}
