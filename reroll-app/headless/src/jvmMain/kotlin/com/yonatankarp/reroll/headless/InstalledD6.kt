package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6Entry
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.fixtures.d6.save.D6Records
import com.yonatankarp.reroll.fixtures.d6.view.D6View
import com.yonatankarp.reroll.fixtures.d6.yaml.D6Files
import com.yonatankarp.reroll.installed.Bound
import com.yonatankarp.reroll.installed.InstalledSystem
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.yaml.adventure.StoryFiles
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.SystemFiles
import com.yonatankarp.reroll.yaml.library.BookSections

/** d6 as the harness installs it: read from its own files, every run played, saved and shown by the same three. */
object InstalledD6 : InstalledSystem<D6State, D6Check, D6Encounter, D6Frame, GainLuck, HasLuck, LuckChanged, ChooseCost, D6Entry> {
    override val definition = D6System.definition
    override val files: SystemFiles<D6Entry> = D6Files
    override val story: StoryFiles<GainLuck, HasLuck, D6Check, D6Encounter> = D6Files

    override fun bound(
        id: PluginId,
        adventure: Adventure<GainLuck, HasLuck, D6Check, D6Encounter>,
        content: Content.Read<D6Entry, GainLuck, HasLuck, D6Check, D6Encounter>,
        sections: BookSections,
    ): Bound<D6State, D6Check, D6Encounter, D6Frame, GainLuck, HasLuck, LuckChanged, ChooseCost> = Bound.Ready(D6System, D6Records, D6View)
}
