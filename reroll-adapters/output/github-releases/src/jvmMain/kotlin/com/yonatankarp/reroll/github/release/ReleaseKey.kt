package com.yonatankarp.reroll.github.release

import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * The public half of the game's release key, an Ed25519 key: only [parse] builds one, from its X.509 form in
 * base64, as `openssl pkey -pubout -outform DER | base64` writes it.
 */
class ReleaseKey private constructor(private val key: PublicKey) {
    /** Whether [signature], raw as `openssl pkeyutl -sign` writes it, is this key's of [bytes]; never, for one that isn't. */
    fun signs(bytes: ByteArray, signature: ByteArray): Boolean = try {
        Signature.getInstance(ED25519).run {
            initVerify(key)
            update(bytes)
            verify(signature)
        }
    } catch (_: GeneralSecurityException) {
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
    }
}

private const val ED25519 = "Ed25519"
