package eu.kanade.tachiyomi.ui.manga.track

import androidx.compose.material3.SelectableDates
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.navigation3.runtime.NavKey
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import eu.kanade.domain.track.model.toDbTrack
import eu.kanade.presentation.track.TrackDateSelector
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.util.lang.convertEpochMillisZone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import mihon.core.metro.AppCoroutineScope
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.Navigator
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.domain.track.model.Track
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.time.Clock
import kotlin.time.Instant

@Serializable
data class TrackDateSelectorRoute(
    val track: Track,
    val serviceId: Long,
    val start: Boolean,
) : NavKey

@Composable
fun TrackDateSelectorScreen(
    track: Track,
    serviceId: Long,
    start: Boolean,
) {
    val navigator = LocalNavigator.current
    val viewModel = assistedMetroViewModel<TrackDateSelectorViewModel, TrackDateSelectorViewModel.Factory> {
        create(track = track, trackerId = serviceId, start = start)
    }

    val selectableDates = remember(track, serviceId, start) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val targetDate = Instant.fromEpochMilliseconds(utcTimeMillis).toLocalDateTime(TimeZone.UTC)

                // Disallow future dates
                if (targetDate > Clock.System.now().toLocalDateTime(TimeZone.UTC)) return false

                val finishDate = track.finishDate?.toLocalDateTime(TimeZone.UTC)
                val startDate = track.startDate?.toLocalDateTime(TimeZone.UTC)
                return when {
                    // Disallow setting start date after finish date
                    start && finishDate != null -> {
                        targetDate <= finishDate
                    }
                    // Disallow setting finish date before start date
                    !start && startDate != null -> {
                        startDate <= targetDate
                    }
                    else -> {
                        true
                    }
                }
            }

            override fun isSelectableYear(year: Int): Boolean {
                // Disallow future years
                if (year > Clock.System.now().toLocalDateTime(TimeZone.UTC).year) return false

                val finishDate = track.finishDate?.toLocalDateTime(TimeZone.UTC)
                val startDate = track.startDate?.toLocalDateTime(TimeZone.UTC)
                return when {
                    // Disallow setting start year after finish year
                    start && finishDate != null -> {
                        year <= finishDate.year
                    }
                    // Disallow setting finish year before start year
                    !start && startDate != null -> {
                        startDate.year <= year
                    }
                    else -> {
                        true
                    }
                }
            }
        }
    }

    val canRemove = if (start) {
        track.startDate != null
    } else {
        track.finishDate != null
    }
    TrackDateSelector(
        title = if (start) {
            stringResource(MR.strings.track_started_reading_date)
        } else {
            stringResource(MR.strings.track_finished_reading_date)
        },
        initialSelectedDateMillis = viewModel.initialSelection,
        selectableDates = selectableDates,
        onConfirm = {
            viewModel.setDate(it)
            navigator.pop()
        },
        onRemove = { viewModel.confirmRemoveDate(navigator) }.takeIf { canRemove },
        onDismissRequest = navigator::pop,
    )
}

@AssistedInject
class TrackDateSelectorViewModel(
    @Assisted private val track: Track,
    @Assisted private val trackerId: Long,
    @Assisted private val start: Boolean,
    @AppCoroutineScope private val appScope: CoroutineScope,
    trackerManager: TrackerManager,
) : ViewModel() {

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(track: Track, trackerId: Long, start: Boolean): TrackDateSelectorViewModel
    }

    private val tracker = trackerManager.get(trackerId)!!

    // In UTC
    val initialSelection: Long
        get() {
            val date = (if (start) track.startDate else track.finishDate) ?: Clock.System.now()
            return date.toEpochMilliseconds().convertEpochMillisZone(TimeZone.currentSystemDefault(), TimeZone.UTC)
        }

    // In UTC
    fun setDate(millis: Long) {
        // Convert to local time
        val localMillis = millis.convertEpochMillisZone(TimeZone.UTC, TimeZone.currentSystemDefault())
        appScope.launch {
            if (start) {
                tracker.setRemoteStartDate(track.toDbTrack(), localMillis)
            } else {
                tracker.setRemoteFinishDate(track.toDbTrack(), localMillis)
            }
        }
    }

    fun confirmRemoveDate(navigator: Navigator) {
        navigator.push(TrackDateRemoverRoute(track, tracker.id, start))
    }
}
