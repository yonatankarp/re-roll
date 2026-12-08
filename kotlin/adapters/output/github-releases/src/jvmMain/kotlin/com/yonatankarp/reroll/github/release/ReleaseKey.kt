package com.yonatankarp.reroll.github.release

import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * The public half of the game's release key, an Ed25519 key: only [parse] and [of] build one, from its X.509 form in
 * base64, as `openssl pkey -pubout -outform DER | base64` writes it.
 */
class ReleaseKey private constructor(private val key: PublicKey) {
    /** Whether [signature], in base64, is this key's signature of [bytes]; never, for a signature that is not one. */
    fun signs(bytes: ByteArray, signature: String): Boolean = try {
        Signature.getInstance(ED25519).run {
            initVerify(key)
            update(bytes)
            verify(Base64.getDecoder().decode(signature))
        }
    } catch (_: GeneralSecurityException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    }

    companion object {
        fun parse(text: String): ReleaseKey? = try {
            ReleaseKey(KeyFactory.getInstance(ED25519).generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(text.trim()))))
        } catch (_: GeneralSecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

        /** For a key written in code, where a bad one is a programming error. */
        fun of(text: String): ReleaseKey = requireNotNull(parse(text)) { "Not an Ed25519 public key: $text" }
    }
}

private const val ED25519 = "Ed25519"
