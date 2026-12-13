package eu.kanade.tachiyomi.ui.deeplink

import android.app.Activity
import android.app.SearchManager
import android.content.Intent
import android.os.Bundle
import eu.kanade.tachiyomi.ui.main.MainActivity

class DeepLinkActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Other apps reach MainActivity through here, so only what the search and settings actions read is passed on
        val action = intent.action?.takeIf { it in FORWARDED_ACTIONS }
        val forwardedIntent = Intent(applicationContext, MainActivity::class.java).apply {
            this.action = action
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            FORWARDED_EXTRAS.forEach { key ->
                intent.getStringExtra(key)?.let { putExtra(key, it) }
            }
        }
        startActivity(forwardedIntent)
        finish()
    }

    private companion object {
        val FORWARDED_ACTIONS = setOf(
            Intent.ACTION_SEARCH,
            "com.google.android.gms.actions.SEARCH_ACTION",
            MainActivity.INTENT_SEARCH,
            Intent.ACTION_SEND,
            Intent.ACTION_APPLICATION_PREFERENCES,
        )

        val FORWARDED_EXTRAS = listOf(
            SearchManager.QUERY,
            Intent.EXTRA_TEXT,
            MainActivity.INTENT_SEARCH_QUERY,
            MainActivity.INTENT_SEARCH_FILTER,
        )
    }
}
