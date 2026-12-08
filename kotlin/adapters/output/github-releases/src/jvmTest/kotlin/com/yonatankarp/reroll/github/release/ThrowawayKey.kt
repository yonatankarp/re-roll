package com.yonatankarp.reroll.github.release

import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64

/** An Ed25519 key pair made for one test and thrown away after it, standing in for the game's release key. */
internal class ThrowawayKey {
    private val pair: KeyPair = KeyPairGenerator.getInstance("Ed25519").generateKeyPair()

    /** The public half as the game holds it: X.509, in base64. */
    val public: String = Base64.getEncoder().encodeToString(pair.public.encoded)

    /** This key's signature of [bytes], in base64, as the release workflow writes it into latest.json. */
    fun sign(bytes: ByteArray): String = Base64.getEncoder().encodeToString(
        Signature.getInstance("Ed25519").run {
            initSign(pair.private)
            update(bytes)
            sign()
        },
    )
}
