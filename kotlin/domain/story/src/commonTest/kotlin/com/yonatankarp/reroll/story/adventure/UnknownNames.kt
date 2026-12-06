package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.finding.Reference
import com.yonatankarp.reroll.story.finding.ReferenceOrigin
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.InScene
import com.yonatankarp.reroll.story.finding.UnknownReference
import com.yonatankarp.reroll.story.fixtures.clockId
import com.yonatankarp.reroll.story.fixtures.npcId
import com.yonatankarp.reroll.story.fixtures.resourceId
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.secretId

// A name an adventure uses and does not declare, and where it uses it: an unknown clock "x13" is aClock("x13").
internal fun aScene(id: String) = Reference.Scene(sceneId(id))

internal fun aClock(id: String) = Reference.Clock(clockId(id))

internal fun anNpc(id: String) = Reference.Npc(npcId(id))

internal fun aResource(id: String) = Reference.Resource(resourceId(id))

internal fun anEncounter(id: String) = Reference.Encounter(Encounter.Id(id))

internal fun aSecret(id: String) = Reference.Secret(secretId(id))

internal infix fun Reference.from(origin: ReferenceOrigin) = UnknownReference(this, origin)

internal val HALL = InScene(sceneId("hall"))
