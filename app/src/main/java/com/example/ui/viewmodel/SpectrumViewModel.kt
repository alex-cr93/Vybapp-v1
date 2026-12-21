package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.MediaUtils
import com.example.core.VoicePlaybackManager
import com.example.data.model.PublicUser
import com.example.data.model.SpectrumDayStack
import com.example.data.model.SpectrumFilter
import com.example.data.model.SpectrumMemory
import com.example.data.model.SpectrumMemoryType
import com.example.data.model.SpectrumTimelineLogic
import com.example.data.model.SpectrumVisibility
import com.example.data.model.SpectrumYearRecap
import com.example.data.model.UiState
import com.example.data.repository.SpectrumRepository
import com.example.data.repository.UserRepository
import java.io.File
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Immutable
data class InlineAudioPlaybackState(
    val activeMemoryId: String? = null,
    val isLoading: Boolean = false,
    val isPlaying: Boolean = false,
    val progress: Float = 0f,
    val currentSec: Int = 0,
    val durationSec: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class SpectrumViewModel(
    application: Application,
    private val currentUid: String
) : AndroidViewModel(application) {

    private val repository = SpectrumRepository(application)
    private val userRepository = UserRepository(application)
    private val profileCache = ConcurrentHashMap<String, PublicUser>()
    private val voicePlayer = VoicePlaybackManager()
    private var progressJob: Job? = null
    private val countedViewIds = mutableSetOf<String>()

    private val initialYear = Calendar.getInstance().get(Calendar.YEAR)
    private val initialMonth = Calendar.getInstance().get(Calendar.MONTH) + 1
    private val _selectedYear = MutableStateFlow(initialYear)
    val selectedYear: StateFlow<Int> = _selectedYear.asStateFlow()

    private val _selectedMonth = MutableStateFlow(initialMonth)
    val selectedMonth: StateFlow<Int> = _selectedMonth.asStateFlow()

    private val _selectedFilter = MutableStateFlow(SpectrumFilter.ALL)
    val selectedFilter: StateFlow<SpectrumFilter> = _selectedFilter.asStateFlow()

    private val _isCompactView = MutableStateFlow(false)
    val isCompactView: StateFlow<Boolean> = _isCompactView.asStateFlow()

    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()

    private val _uploadProgress = MutableStateFlow(0f)
    val uploadProgress: StateFlow<Float> = _uploadProgress.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _inlineAudioState = MutableStateFlow(InlineAudioPlaybackState())
    val inlineAudioState: StateFlow<InlineAudioPlaybackState> = _inlineAudioState.asStateFlow()

    val ownMemoriesState: StateFlow<UiState<List<SpectrumMemory>>> =
        _selectedYear.flatMapLatest { year ->
            if (currentUid.isBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeOwnMemories(currentUid, year)
                    .map<List<SpectrumMemory>, UiState<List<SpectrumMemory>>> { UiState.Success(it) }
                    .catch { emit(UiState.Error(it.message ?: "No se pudo cargar tu Espectro VYB.")) }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    val ownDayStacks: StateFlow<List<SpectrumDayStack>> =
        combine(ownMemoriesState, _selectedFilter) { state, filter ->
            val items = (state as? UiState.Success)?.data.orEmpty()
            SpectrumTimelineLogic.groupMemoriesByDate(
                SpectrumTimelineLogic.filterMemories(items, filter)
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val ownYearRecap: StateFlow<SpectrumYearRecap> =
        combine(ownMemoriesState, _selectedYear) { state, year ->
            val items = (state as? UiState.Success)?.data.orEmpty()
            SpectrumTimelineLogic.buildYearRecap(year, items)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            SpectrumTimelineLogic.buildYearRecap(initialYear, emptyList())
        )

    fun availableYears(): List<Int> = SpectrumTimelineLogic.availableYears()

    fun selectYear(year: Int) {
        val safeYear = year.coerceIn(SpectrumTimelineLogic.MIN_YEAR, SpectrumTimelineLogic.MAX_YEAR)
        if (_selectedYear.value != safeYear) {
            stopInlineAudio()
            _selectedYear.value = safeYear
        }
    }

    fun selectMonth(month: Int) {
        val safeMonth = month.coerceIn(1, 12)
        if (_selectedMonth.value != safeMonth) {
            stopInlineAudio()
            _selectedMonth.value = safeMonth
        }
    }

    fun selectFilter(filter: SpectrumFilter) {
        _selectedFilter.value = filter
    }

    fun toggleCompactView() {
        _isCompactView.value = !_isCompactView.value
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun observeVisitorMemories(ownerUid: String, year: Int): Flow<UiState<List<SpectrumMemory>>> {
        if (ownerUid.isBlank()) return flowOf(UiState.Success(emptyList()))
        return repository.observeVisitorMemories(ownerUid, currentUid, year)
            .map<List<SpectrumMemory>, UiState<List<SpectrumMemory>>> { UiState.Success(it) }
            .catch { emit(UiState.Error(it.message ?: "No se pudo cargar el Espectro VYB.")) }
    }

    suspend fun loadMediaFile(mediaId: String): Result<File> =
        repository.loadMediaFile(getApplication(), mediaId)

    fun uploadMediaMemory(
        type: SpectrumMemoryType,
        uri: Uri,
        year: Int,
        month: Int,
        day: Int,
        visibility: SpectrumVisibility,
        closeCircleUids: List<String>,
        caption: String?,
        chapterTitle: String?,
        onDone: (Boolean) -> Unit = {}
    ) {
        if (_isUploading.value) return
        viewModelScope.launch {
            _isUploading.value = true
            _uploadProgress.value = 0.05f
            try {
                val context = getApplication<Application>()
                val prep = MediaUtils.prepareMediaPayload(context, uri) { p ->
                    _uploadProgress.value = 0.05f + p * 0.25f
                }.getOrThrow()

                val durationSec = if (type == SpectrumMemoryType.MOMENT) {
                    (MediaUtils.readVideoDurationMs(context, uri) / 1000L).toInt().coerceIn(1, 600)
                } else {
                    0
                }

                repository.createMemory(
                    type = type,
                    media = prep,
                    year = year,
                    month = month,
                    day = day,
                    visibility = visibility,
                    closeCircleUids = closeCircleUids,
                    durationSec = durationSec,
                    caption = caption,
                    chapterTitle = chapterTitle,
                    onProgress = { _uploadProgress.value = it }
                ).getOrThrow()

                _selectedYear.value = year.coerceIn(SpectrumTimelineLogic.MIN_YEAR, SpectrumTimelineLogic.MAX_YEAR)
                _selectedMonth.value = month.coerceIn(1, 12)
                _feedbackMessage.value = "Recuerdo guardado en tu Espectro VYB"
                onDone(true)
            } catch (e: Exception) {
                _feedbackMessage.value = e.message ?: "No se pudo subir el recuerdo."
                onDone(false)
            } finally {
                _isUploading.value = false
                _uploadProgress.value = 0f
            }
        }
    }

    fun uploadAudioMemory(
        audioFile: File,
        durationSec: Int,
        year: Int,
        month: Int,
        day: Int,
        visibility: SpectrumVisibility,
        closeCircleUids: List<String>,
        caption: String?,
        chapterTitle: String?,
        onDone: (Boolean) -> Unit = {}
    ) {
        if (_isUploading.value) return
        viewModelScope.launch {
            _isUploading.value = true
            _uploadProgress.value = 0.1f
            try {
                val prep = MediaUtils.prepareAudioPayload(audioFile).getOrThrow()
                repository.createMemory(
                    type = SpectrumMemoryType.AUDIO,
                    media = prep,
                    year = year,
                    month = month,
                    day = day,
                    visibility = visibility,
                    closeCircleUids = closeCircleUids,
                    durationSec = durationSec.coerceIn(1, 600),
                    caption = caption,
                    chapterTitle = chapterTitle,
                    onProgress = { _uploadProgress.value = it }
                ).getOrThrow()
                runCatching { audioFile.delete() }
                _selectedYear.value = year.coerceIn(SpectrumTimelineLogic.MIN_YEAR, SpectrumTimelineLogic.MAX_YEAR)
                _selectedMonth.value = month.coerceIn(1, 12)
                _feedbackMessage.value = "Cápsula sonora guardada en tu Espectro VYB"
                onDone(true)
            } catch (e: Exception) {
                _feedbackMessage.value = e.message ?: "No se pudo subir la cápsula sonora."
                onDone(false)
            } finally {
                _isUploading.value = false
                _uploadProgress.value = 0f
            }
        }
    }

    fun updateMemoryMetadata(
        memory: SpectrumMemory,
        visibility: SpectrumVisibility,
        closeCircleUids: List<String>,
        caption: String?,
        chapterTitle: String?
    ) {
        viewModelScope.launch {
            val res = repository.updateMemoryMetadata(memory, visibility, closeCircleUids, caption, chapterTitle)
            _feedbackMessage.value = if (res.isSuccess) {
                "Recuerdo actualizado"
            } else {
                res.exceptionOrNull()?.message ?: "No se pudo actualizar el recuerdo."
            }
        }
    }

    fun deleteMemory(memory: SpectrumMemory, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            if (_inlineAudioState.value.activeMemoryId == memory.id) {
                stopInlineAudio()
            }
            val res = repository.deleteMemory(memory)
            if (res.isSuccess) {
                _feedbackMessage.value = "Recuerdo eliminado"
                onDone()
            } else {
                _feedbackMessage.value = res.exceptionOrNull()?.message ?: "No se pudo eliminar."
            }
        }
    }

    fun saveCloseCircle(uids: List<String>, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.syncCloseCircleUids(uids)
            if (res.isSuccess) {
                _feedbackMessage.value = "Círculo cercano actualizado"
                onDone()
            } else {
                _feedbackMessage.value = res.exceptionOrNull()?.message ?: "No se pudo guardar tu círculo cercano."
            }
        }
    }

    fun registerView(memory: SpectrumMemory) {
        if (memory.id.isBlank() || memory.ownerId == currentUid) return
        if (!countedViewIds.add(memory.id)) return
        viewModelScope.launch {
            repository.incrementViewCount(memory.id)
        }
    }

    fun toggleReaction(memoryId: String, reactionKey: String) {
        viewModelScope.launch {
            repository.toggleReaction(memoryId, reactionKey)
        }
    }

    suspend fun loadUserProfiles(uids: List<String>): Map<String, PublicUser> {
        val cleanUids = uids.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanUids.isEmpty()) return emptyMap()
        val result = linkedMapOf<String, PublicUser>()
        for (uid in cleanUids) {
            val cached = profileCache[uid]
            if (cached != null) {
                result[uid] = cached
            } else {
                val loaded = runCatching { userRepository.getPublicUser(uid) }.getOrNull()
                if (loaded != null) {
                    profileCache[uid] = loaded
                    result[uid] = loaded
                } else {
                    result[uid] = PublicUser(
                        id = uid,
                        userId = uid,
                        displayName = "Usuario VYB",
                        username = "vyb"
                    )
                }
            }
        }
        return result
    }

    fun toggleInlineAudio(memory: SpectrumMemory) {
        val mediaId = memory.mediaId ?: return
        val current = _inlineAudioState.value
        if (current.activeMemoryId == memory.id && (current.isPlaying || current.isLoading)) {
            stopInlineAudio()
            return
        }
        stopInlineAudio()
        _inlineAudioState.value = InlineAudioPlaybackState(
            activeMemoryId = memory.id,
            isLoading = true,
            isPlaying = false,
            progress = 0f,
            durationSec = memory.durationSec
        )
        viewModelScope.launch {
            val fileRes = repository.loadMediaFile(getApplication(), mediaId)
            val file = fileRes.getOrNull()
            if (file == null) {
                _inlineAudioState.value = InlineAudioPlaybackState()
                _feedbackMessage.value = "No se pudo cargar el audio."
                return@launch
            }
            registerView(memory)
            voicePlayer.play(
                key = memory.id,
                file = file,
                onPreparedDurationMs = { durationMs ->
                    _inlineAudioState.value = _inlineAudioState.value.copy(
                        isLoading = false,
                        isPlaying = true,
                        durationSec = (durationMs / 1000).coerceAtLeast(memory.durationSec.coerceAtLeast(1))
                    )
                    startAudioProgressTicker(memory.id)
                },
                onCompleted = {
                    stopInlineAudio()
                },
                onError = { err ->
                    stopInlineAudio()
                    _feedbackMessage.value = err
                }
            )
        }
    }

    fun seekInlineAudio(fraction: Float) {
        if (_inlineAudioState.value.activeMemoryId == null) return
        val posMs = voicePlayer.seekToFraction(fraction)
        val totalMs = voicePlayer.durationMs().coerceAtLeast(1)
        _inlineAudioState.value = _inlineAudioState.value.copy(
            progress = (posMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f),
            currentSec = posMs / 1000
        )
    }

    fun stopInlineAudio() {
        progressJob?.cancel()
        progressJob = null
        voicePlayer.stop()
        _inlineAudioState.value = InlineAudioPlaybackState()
    }

    private fun startAudioProgressTicker(memoryId: String) {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (isActive && voicePlayer.activeKey == memoryId) {
                val posMs = voicePlayer.currentPositionMs()
                val totalMs = voicePlayer.durationMs().coerceAtLeast(1)
                _inlineAudioState.value = _inlineAudioState.value.copy(
                    isLoading = false,
                    isPlaying = voicePlayer.isPlaying(),
                    progress = (posMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f),
                    currentSec = posMs / 1000,
                    durationSec = (totalMs / 1000).coerceAtLeast(1)
                )
                delay(120L)
            }
        }
    }

    override fun onCleared() {
        stopInlineAudio()
        super.onCleared()
    }
}
