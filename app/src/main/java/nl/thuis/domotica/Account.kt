package nl.thuis.domotica

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class Account(val name: String, val email: String)

/**
 * Lokaal account: alleen op deze telefoon bewaard. Het wachtwoord wordt nooit opgeslagen,
 * alleen een PBKDF2-hash met een willekeurige salt.
 */
class AccountStore(context: Context) {
    private val prefs = context.getSharedPreferences("thuis_account", Context.MODE_PRIVATE)

    val account: Account?
        get() {
            val email = prefs.getString("email", null) ?: return null
            return Account(prefs.getString("name", "") ?: "", email)
        }

    var loggedIn: Boolean
        get() = account != null && prefs.getBoolean("loggedIn", false)
        set(v) { prefs.edit().putBoolean("loggedIn", v).apply() }

    fun create(name: String, email: String, password: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs.edit()
            .putString("name", name.trim())
            .putString("email", email.trim().lowercase())
            .putString("salt", b64(salt))
            .putString("hash", b64(hash(password, salt)))
            .putBoolean("loggedIn", true)
            .apply()
    }

    fun check(email: String, password: String): Boolean {
        val a = account ?: return false
        if (!a.email.equals(email.trim(), ignoreCase = true)) return false
        val salt = Base64.decode(prefs.getString("salt", "") ?: "", Base64.NO_WRAP)
        val stored = Base64.decode(prefs.getString("hash", "") ?: "", Base64.NO_WRAP)
        return MessageDigest.isEqual(stored, hash(password, salt))
    }

    fun changePassword(password: String) {
        val a = account ?: return
        val loggedIn = loggedIn
        create(a.name, a.email, password)
        this.loggedIn = loggedIn
    }

    fun clear() = prefs.edit().clear().apply()

    private fun hash(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun b64(b: ByteArray) = Base64.encodeToString(b, Base64.NO_WRAP)

    companion object {
        private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$")

        /** Geeft een foutmelding terug, of null als alles klopt. */
        fun validate(name: String, email: String, password: String, repeat: String): String? = when {
            name.isBlank() -> "Vul je naam in"
            !EMAIL.matches(email.trim()) -> "Vul een geldig e-mailadres in"
            password.length < 8 -> "Je wachtwoord moet minstens 8 tekens hebben"
            password != repeat -> "De wachtwoorden zijn niet hetzelfde"
            else -> null
        }
    }
}
