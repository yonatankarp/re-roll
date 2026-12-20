package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Yaml

/** An entry a rule system makes from the declared entry [from], as one version of an item, [written] as its file would. */
class Derived(val from: ContentId, val written: Yaml.Mapping)
