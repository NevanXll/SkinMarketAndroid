package cl.skinmarket.app.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import cl.skinmarket.app.data.auth.SessionVault
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Solo el refresh se persiste, cifrado AES/GCM con clave no exportable de Android Keystore. */
class AndroidSessionVault(context: Context) : SessionVault {
    private val prefs = context.getSharedPreferences("session_encrypted", Context.MODE_PRIVATE)
    @Volatile override var accessToken: String? = null

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey("skinmarket_refresh", null) as? SecretKey)?.let {
            return it
        }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            .apply {
                init(
                    KeyGenParameterSpec.Builder(
                            "skinmarket_refresh",
                            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                        )
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .build()
                )
            }
            .generateKey()
    }

    override fun saveCookie(value: String?) {
        if (value == null) {
            prefs.edit().clear().commit()
            return
        }
        val cipher =
            Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        val result = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        prefs
            .edit()
            .putString("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString("value", Base64.encodeToString(result, Base64.NO_WRAP))
            .commit()
    }

    override fun readCookie(): String? =
        try {
            val value = prefs.getString("value", null)
            if (value == null) null
            else {
                val iv = Base64.decode(prefs.getString("iv", ""), Base64.NO_WRAP)
                val cipher =
                    Cipher.getInstance("AES/GCM/NoPadding").apply {
                        init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
                    }
                String(cipher.doFinal(Base64.decode(value, Base64.NO_WRAP)), Charsets.UTF_8)
            }
        } catch (_: Exception) {
            prefs.edit().clear().commit()
            null
        }
}
