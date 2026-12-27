package com.yonatankarp.reroll.yaml.install

/** Why a game with nothing installed would refuse [zip], or none if it would install it. */
fun zipRefusal(zip: ByteArray): String? = when (val listing = Listing.of(zip)) {
    Listing.NotAZip -> "That file isn't a zip the game can read."
    Listing.TooBig -> "The zip unpacks to more than 4 GB, which is too big."
    is Listing.Read -> (planInstall(listing, emptyMap()) as? Planned.Refused)?.said
}
