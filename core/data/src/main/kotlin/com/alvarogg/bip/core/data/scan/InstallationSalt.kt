package com.alvarogg.bip.core.data.scan

import android.content.Context
import android.util.Base64
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

/** Random bytes created the first time they are needed and kept until the app is uninstalled. */
internal interface InstallationSalt {
    fun get(): ByteArray
}

/** Kept in its own preferences file, which the backup rules leave out. */
@Singleton
internal class PreferencesInstallationSalt @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : InstallationSalt {

    @Synchronized
    override fun get(): ByteArray {
        val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        preferences.getString(KEY, null)?.let { return Base64.decode(it, Base64.NO_WRAP) }

        val salt = ByteArray(SIZE_BYTES).also { SecureRandom().nextBytes(it) }
        // commit: a hash must never be stored with a salt that could still be lost.
        preferences.edit(commit = true) { putString(KEY, Base64.encodeToString(salt, Base64.NO_WRAP)) }
        return salt
    }

    private companion object {
        const val FILE = "nfc_salt"
        const val KEY = "salt"
        const val SIZE_BYTES = 32
    }
}
