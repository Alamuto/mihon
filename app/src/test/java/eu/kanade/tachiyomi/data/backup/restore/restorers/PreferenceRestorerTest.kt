package eu.kanade.tachiyomi.data.backup.restore.restorers

import eu.kanade.tachiyomi.data.backup.models.BackupCategory
import eu.kanade.tachiyomi.data.backup.models.BackupPreference
import eu.kanade.tachiyomi.data.backup.models.IntPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.StringPreferenceValue
import io.kotest.matchers.maps.shouldContainExactly
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.domain.category.interactor.GetCategories
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.library.service.LibraryPreferences

class PreferenceRestorerTest {

    private val restored = mutableMapOf<String, Any>()
    private var currentValues = emptyMap<String, Any?>()

    private val preferenceStore = mockk<PreferenceStore> {
        every { getAll() } answers { currentValues }
        every { getString(any(), any()) } answers { recordingPreference(firstArg(), secondArg<String>()) }
        every { getInt(any(), any()) } answers { recordingPreference(firstArg(), secondArg<Int>()) }
    }

    private val getCategories = mockk<GetCategories>()

    private val restorer = PreferenceRestorer(mockk(relaxed = true), getCategories, preferenceStore)

    private inline fun <reified T : Any> recordingPreference(key: String, value: T): Preference<T> = mockk(
        relaxed = true,
    ) {
        every { get() } returns value
        every { set(any()) } answers { restored[key] = firstArg<T>() }
    }

    @Test
    fun `restores preferences`() = runTest {
        restorer.restorePreferences(
            listOf(BackupPreference("theme", StringPreferenceValue("dark"))),
            preferenceStore,
        )

        restored shouldContainExactly mapOf("theme" to "dark")
    }

    @Test
    fun `skips app state, which backups never contain`() = runTest {
        restorer.restorePreferences(
            listOf(BackupPreference(Preference.appStateKey("onboarding_complete"), StringPreferenceValue("true"))),
            preferenceStore,
        )

        restored shouldContainExactly emptyMap()
    }

    @Test
    fun `skips a value of another type than the stored preference`() = runTest {
        currentValues = mapOf("theme" to 1)

        restorer.restorePreferences(
            listOf(BackupPreference("theme", StringPreferenceValue("dark"))),
            preferenceStore,
        )

        restored shouldContainExactly emptyMap()
    }

    @Test
    fun `points the default category at the category with the same name`() = runTest {
        coEvery { getCategories.await() } returns listOf(Category(id = 2, name = "Reading", order = 0, flags = 0))

        restorer.restorePreferences(
            listOf(BackupPreference(LibraryPreferences.DEFAULT_CATEGORY_PREF_KEY, IntPreferenceValue(5))),
            preferenceStore,
            backupCategories = listOf(BackupCategory(name = "Reading", id = 5)),
        )

        restored shouldContainExactly mapOf(LibraryPreferences.DEFAULT_CATEGORY_PREF_KEY to 2)
    }

    @Test
    fun `leaves the default category alone when its category is missing`() = runTest {
        coEvery { getCategories.await() } returns emptyList()

        restorer.restorePreferences(
            listOf(BackupPreference(LibraryPreferences.DEFAULT_CATEGORY_PREF_KEY, IntPreferenceValue(5))),
            preferenceStore,
            backupCategories = listOf(BackupCategory(name = "Reading", id = 5)),
        )

        restored shouldContainExactly emptyMap()
    }
}
