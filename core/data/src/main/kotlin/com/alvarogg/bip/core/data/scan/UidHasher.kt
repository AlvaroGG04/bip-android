package com.alvarogg.bip.core.data.scan

import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject

/**
 * Turns a card's UID into a value that says "same card as before" without saying which card.
 * The random salt of [InstallationSalt] makes the hash useless on any other device: without it, the
 * few billion 4-byte UIDs could be hashed once and looked up.
 */
internal class UidHasher @Inject constructor(
    private val salt: InstallationSalt,
) {

    fun hash(uid: String): String {
        val mac = Mac.getInstance(ALGORITHM)
        mac.init(SecretKeySpec(salt.get(), ALGORITHM))
        return mac.doFinal(uid.encodeToByteArray()).joinToString("") { String.format(Locale.ROOT, "%02x", it) }
    }

    private companion object {
        const val ALGORITHM = "HmacSHA256"
    }
}
