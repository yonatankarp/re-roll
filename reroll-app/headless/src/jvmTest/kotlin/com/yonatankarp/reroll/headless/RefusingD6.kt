package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6Entry
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.installed.Bound
import com.yonatankarp.reroll.installed.InstalledSystem
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.library.BookSections

/** d6 read as the harness reads it, but finding every run's content unplayable, for each of [issues]. */
class RefusingD6(private val issues: List<Issue>) :
    InstalledSystem<D6State, D6Check, D6Encounter, D6Frame, GainLuck, HasLuck, LuckChanged, ChooseCost, D6Entry> by InstalledD6 {
    override fun bound(
        id: PluginId,
        adventure: Adventure<GainLuck, HasLuck, D6Check, D6Encounter>,
        content: Content.Read<D6Entry, GainLuck, HasLuck, D6Check, D6Encounter>,
        sections: BookSections,
    ): Bound<D6State, D6Check, D6Encounter, D6Frame, GainLuck, HasLuck, LuckChanged, ChooseCost> = Bound.Refused(issues)
}
