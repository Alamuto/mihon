package eu.kanade.domain.track.service

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import kotlin.time.Duration.Companion.minutes

class PendingOAuthLoginTest {

    private var now = 1_000_000L
    private val pendingLogin = PendingOAuthLogin(
        InMemoryPreferenceStore().getString("pending_oauth_login", ""),
        currentTimeMillis = { now },
    )

    @Test
    fun `rejects a callback when no login was started`() {
        pendingLogin.consume("anilist-auth") shouldBe false
    }

    @Test
    fun `accepts the callback for the started login only once`() {
        pendingLogin.start("anilist-auth")

        pendingLogin.consume("anilist-auth") shouldBe true
        pendingLogin.consume("anilist-auth") shouldBe false
    }

    @Test
    fun `a callback for another tracker leaves the started login waiting`() {
        pendingLogin.start("anilist-auth")

        pendingLogin.consume("myanimelist-auth") shouldBe false
        pendingLogin.consume("anilist-auth") shouldBe true
    }

    @Test
    fun `rejects a callback for a login started too long ago`() {
        pendingLogin.start("anilist-auth")
        now += 31.minutes.inWholeMilliseconds

        pendingLogin.consume("anilist-auth") shouldBe false
    }

    @Test
    fun `rejects a callback when the clock went back`() {
        pendingLogin.start("anilist-auth")
        now -= 1

        pendingLogin.consume("anilist-auth") shouldBe false
    }
}
