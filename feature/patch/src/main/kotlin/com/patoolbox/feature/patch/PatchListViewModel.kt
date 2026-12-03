package com.patoolbox.feature.patch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patoolbox.core.data.PatchSheetRepository
import com.patoolbox.core.model.PatchSheet
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PatchListUiState(
    val sheets: List<PatchSheet> = emptyList(),
)

@HiltViewModel
class PatchListViewModel @Inject constructor(
    private val repository: PatchSheetRepository,
) : ViewModel() {

    val uiState: StateFlow<PatchListUiState> = repository.observeAll()
        .map { sheets -> PatchListUiState(sheets = sheets) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = PatchListUiState(),
        )

    /** パッチ表を新規作成する。 */
    fun create(name: String, channelCount: Int, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = repository.create(
                name = name.ifBlank { DEFAULT_NAME },
                jobId = null,
                channelCount = channelCount.coerceIn(MIN_CHANNELS, MAX_CHANNELS),
            )
            onCreated(id)
        }
    }

    fun delete(sheet: PatchSheet) {
        viewModelScope.launch { repository.delete(sheet) }
    }

    companion object {
        const val MIN_CHANNELS = 1
        const val MAX_CHANNELS = 64
        const val DEFAULT_CHANNELS = 16
        private const val DEFAULT_NAME = "無題のパッチ表"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
