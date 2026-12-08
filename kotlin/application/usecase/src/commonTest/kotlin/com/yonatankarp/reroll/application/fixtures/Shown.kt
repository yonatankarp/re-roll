package com.yonatankarp.reroll.application.fixtures

// How each scene of the lighthouse, the ambush and the parlour reads, as the player is shown it.

internal const val SHORE = "Waves break on the rocks below the lighthouse."
internal const val SHORE_AGAIN = "The tide has risen since you were last on the shore."
internal const val FOG = "Fog swallows the lighthouse."
internal const val STAIRS = "The iron stairs wind up into the dark."
internal const val STAIRS_AGAIN = "The stairs again, and your legs ache."
internal const val LOCKED = "The lamp room door is locked."
internal const val LIT = "The lamp blazes out over the sea."
internal const val QUIET_HARBOUR = "You tie up in the quiet harbour."
internal const val CHEERED_IN = "You tie up in the harbour, and the fishermen cheer you in."

internal const val ROAD = "Two dead horses block the trail, and the crows have not touched them."
internal const val FIGHT = "Arrows hiss out of the pines as the goblins rush the road."
internal const val SAFE_ROAD = "The road is quiet again, for now."
internal const val COST = "You win through, but at what cost?"

/** The shore's two choices. */
internal val AT_THE_SHORE = arrayOf(choice("0", "Climb the stairs"), choice("1", "Row back to the harbour"))

/** The stairs' two choices. */
internal val ON_THE_STAIRS = arrayOf(choice("0", "Go back down"), choice("1", "Light the lamp"))

internal const val RACING_CLOCK = "The parlour clock races."
