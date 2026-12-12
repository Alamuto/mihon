package eu.kanade.domain.track.service

import tachiyomi.core.common.preference.Preference
import kotlin.time.Duration.Companion.minutes

/**
 * The tracker login the app last sent the user to the browser for. The login callback is exported, so any link can
 * open it, and only a callback for a login started here may sign the user in.
 */
class PendingOAuthLogin(
    private val preference: Preference<String>,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis,
) {

    fun start(callbackHost: String) {
        preference.set("$callbackHost$SEPARATOR${currentTimeMillis()}")
    }

    /** Whether a recent login is waiting for [callbackHost]. A matching callback uses the login up. */
    fun consume(callbackHost: String): Boolean {
        val pending = preference.get()
        val pendingHost = pending.substringBefore(SEPARATOR)
        val startedAt = pending.substringAfter(SEPARATOR, "").toLongOrNull() ?: return false
        if (pendingHost != callbackHost) return false

        preference.delete()
        val age = currentTimeMillis() - startedAt
        return age in 0..MAX_AGE_MILLIS
    }

    private companion object {
        const val SEPARATOR = '|'
        val MAX_AGE_MILLIS = 30.minutes.inWholeMilliseconds
    }
}
