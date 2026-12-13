package eu.kanade.tachiyomi.ui.manga.track

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.navigation3.runtime.NavKey
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import eu.kanade.domain.track.model.toDbTrack
import eu.kanade.presentation.track.TrackStatusSelector
import eu.kanade.tachiyomi.data.track.TrackerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import mihon.core.metro.AppCoroutineScope
import mihon.core.navigation.LocalNavigator
import tachiyomi.domain.track.model.Track

@Serializable
data class TrackStatusSelectorRoute(
    val track: Track,
    val serviceId: Long,
) : NavKey

@Composable
fun TrackStatusSelectorScreen(track: Track, serviceId: Long) {
    val navigator = LocalNavigator.current
    val viewModel =
        assistedMetroViewModel<TrackStatusSelectorViewModel, TrackStatusSelectorViewModel.Factory> {
            create(track = track, trackerId = serviceId)
        }
    val state by viewModel.state.collectAsState()
    TrackStatusSelector(
        selection = state.selection,
        onSelectionChange = viewModel::setSelection,
        selections = remember { viewModel.getSelections() },
        onConfirm = {
            viewModel.setStatus()
            navigator.pop()
        },
        onDismissRequest = navigator::pop,
    )
}

@AssistedInject
class TrackStatusSelectorViewModel(
    @Assisted private val track: Track,
    @Assisted private val trackerId: Long,
    @AppCoroutineScope private val appScope: CoroutineScope,
    trackerManager: TrackerManager,
) : ViewModel() {

    val state: StateFlow<TrackStatusSelectorViewModel.State>
        field = MutableStateFlow<TrackStatusSelectorViewModel.State>(State(track.status))

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(track: Track, trackerId: Long): TrackStatusSelectorViewModel
    }

    val tracker = trackerManager.get(trackerId)!!

    fun getSelections(): Map<Long, StringResource?> {
        return tracker.getStatusList().associateWith { tracker.getStatus(it) }
    }

    fun setSelection(selection: Long) {
        state.update { it.copy(selection = selection) }
    }

    fun setStatus() {
        appScope.launch {
            tracker.setRemoteStatus(track.toDbTrack(), state.value.selection)
        }
    }

    @Immutable
    data class State(
        val selection: Long,
    )
}
