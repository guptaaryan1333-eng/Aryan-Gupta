package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CoachMessageDoc
import com.example.data.GeminiAiService
import com.example.data.MistakeTrapDoc
import com.example.data.OmrBatchDoc
import com.example.data.OmrSummaryDoc
import com.example.data.SeedCurriculumData
import com.example.data.Slot4DrillDoc
import com.example.data.StudyConstants
import com.example.data.StudyDay
import com.example.data.StudyNoteDoc
import com.example.data.StudyProfile
import com.example.data.StudyRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "StudyViewModel"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface StreamState<out T> {
    data object Loading : StreamState<Nothing>
    data class Success<T>(val data: T) : StreamState<T>
    data class Error(val message: String) : StreamState<Nothing>
}

data class StudyDashboardData(
    val profile: StudyProfile = StudyProfile(),
    val days: List<StudyDay> = emptyList(),
    val notes: Map<String, StudyNoteDoc> = emptyMap(),
    val omrSummaries: Map<Int, OmrSummaryDoc> = emptyMap(),
    val omrBatches: Map<String, OmrBatchDoc> = emptyMap(),
    val slot4Drills: Map<Int, Slot4DrillDoc> = emptyMap(),
    val mistakes: List<MistakeTrapDoc> = emptyList(),
    val coachMessages: List<CoachMessageDoc> = emptyList()
)

data class AiOperationStatus(
    val generatingNotes: Boolean = false,
    val generatingOmr: Boolean = false,
    val generatingDrill: Boolean = false,
    val gradingNotebook: Boolean = false,
    val streamingEvaluation: String = "",
    val sendingCoach: Boolean = false,
    val streamingCoachReply: String = "",
    val errorMessage: String? = null
)

class StudyViewModel(
    private val repository: StudyRepository,
    private val aiService: GeminiAiService,
    private val currentUserId: String
) : ViewModel() {

    private val _aiStatus = MutableStateFlow(AiOperationStatus())
    val aiStatus: StateFlow<AiOperationStatus> = _aiStatus.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private fun <T> Flow<T>.toStreamState(fallbackLabel: String): Flow<StreamState<T>> =
        map<T, StreamState<T>> { StreamState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $fallbackLabel", rootError)
                emit(StreamState.Error(rootError.message ?: "Failed to load $fallbackLabel"))
            }

    private val coreFlow = combine(
        repository.observeProfile(currentUserId).toStreamState("profile"),
        repository.observeDays(currentUserId).toStreamState("timetable"),
        repository.observeNotes(currentUserId).toStreamState("notes"),
        repository.observeOmrSummaries(currentUserId).toStreamState("OMR summaries")
    ) { profile, days, notes, summaries ->
        CoreBundle(profile, days, notes, summaries)
    }

    private val secondaryFlow = combine(
        repository.observeOmrBatches(currentUserId).toStreamState("OMR batches"),
        repository.observeSlot4Drills(currentUserId).toStreamState("Slot 4 drills"),
        repository.observeMistakes(currentUserId).toStreamState("Mistake Bank"),
        repository.observeCoachMessages(currentUserId).toStreamState("Coach chat")
    ) { batches, drills, mistakes, coach ->
        SecondaryBundle(batches, drills, mistakes, coach)
    }

    val studyState: StateFlow<StreamState<StudyDashboardData>> = combine(coreFlow, secondaryFlow) { core, sec ->
        val errors = listOf(
            core.profile, core.days, core.notes, core.summaries,
            sec.batches, sec.drills, sec.mistakes, sec.coach
        ).filterIsInstance<StreamState.Error>()

        if (errors.isNotEmpty()) {
            return@combine StreamState.Error(errors.first().message)
        }

        val allReady = listOf(
            core.profile, core.days, core.notes, core.summaries,
            sec.batches, sec.drills, sec.mistakes, sec.coach
        ).all { it is StreamState.Success }

        if (!allReady) {
            return@combine StreamState.Loading
        }

        val profileDoc = (core.profile as StreamState.Success).data ?: StudyProfile(userId = currentUserId)
        val daysList = (core.days as StreamState.Success).data
        val notesMap = (core.notes as StreamState.Success).data.associateBy { "${it.dayNumber}-${it.slotNumber}" }
        val summariesMap = (core.summaries as StreamState.Success).data.associateBy { it.dayNumber }
        val batchesMap = (sec.batches as StreamState.Success).data.associateBy { "${it.dayNumber}-${it.batchNumber}" }
        val drillsMap = (sec.drills as StreamState.Success).data.associateBy { it.dayNumber }
        val mistakesList = (sec.mistakes as StreamState.Success).data
        val coachList = (sec.coach as StreamState.Success).data

        StreamState.Success(
            StudyDashboardData(
                profile = profileDoc,
                days = daysList,
                notes = notesMap,
                omrSummaries = summariesMap,
                omrBatches = batchesMap,
                slot4Drills = drillsMap,
                mistakes = mistakesList,
                coachMessages = coachList
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = StreamState.Loading
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded(currentUserId).onFailure { err ->
                Log.e(TAG, "Failed to seed initial curriculum", err)
                _toastEvents.tryEmit(err.localizedMessage ?: "Failed to initialize study data.")
            }
        }
    }

    fun clearAiError() {
        _aiStatus.value = _aiStatus.value.copy(errorMessage = null)
    }

    fun setActiveDay(dayNumber: Int) {
        viewModelScope.launch {
            repository.updateActiveDay(currentUserId, dayNumber)
                .onSuccess {
                    _toastEvents.tryEmit("Active day set to Day ${dayNumber.toString().padStart(2, '0')}")
                }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to update active day.") }
        }
    }

    fun toggleTheme(currentlyDark: Boolean) {
        viewModelScope.launch {
            val nextMode = if (currentlyDark) "light" else "dark"
            repository.updateThemeMode(currentUserId, nextMode)
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to switch theme.") }
        }
    }

    fun toggleSlotStatus(day: StudyDay, slotIndex: Int) {
        viewModelScope.launch {
            val next = !day.isSlotDone(slotIndex)
            repository.setSlotCompleted(currentUserId, day.dayNumber, slotIndex, next)
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to update slot status.") }
        }
    }

    fun generateStudyNotes(day: StudyDay, slotNumber: Int) {
        if (_aiStatus.value.generatingNotes) return
        val topic = if (slotNumber == 1) day.slot1Topic else day.slot2Topic
        viewModelScope.launch {
            _aiStatus.value = _aiStatus.value.copy(generatingNotes = true, errorMessage = null)
            try {
                val generated = aiService.generateStudyNotes(day.dayNumber, slotNumber, topic)
                repository.saveStudyNote(currentUserId, generated)
                    .onSuccess { _toastEvents.tryEmit("AI Long-Form BSEB Notes generated & saved!") }
                    .onFailure { e ->
                        _aiStatus.value = _aiStatus.value.copy(errorMessage = e.localizedMessage ?: "Failed to save notes.")
                    }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Notes generation timed out", e)
                _aiStatus.value = _aiStatus.value.copy(errorMessage = "Notes generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Notes generation failed", e)
                _aiStatus.value = _aiStatus.value.copy(errorMessage = e.localizedMessage ?: "Failed to generate notes.")
            } finally {
                _aiStatus.value = _aiStatus.value.copy(generatingNotes = false)
            }
        }
    }

    fun generateOmrBatch(day: StudyDay, batchNumber: Int) {
        if (_aiStatus.value.generatingOmr) return
        viewModelScope.launch {
            _aiStatus.value = _aiStatus.value.copy(generatingOmr = true, errorMessage = null)
            try {
                val questions = aiService.generateOmrBatch(day, batchNumber)
                val emptyAnswers = List(questions.size) { "" }
                repository.saveOmrBatch(
                    userId = currentUserId,
                    dayNumber = day.dayNumber,
                    batchNumber = batchNumber,
                    questions = questions,
                    userAnswers = emptyAnswers,
                    graded = false,
                    score = 0
                ).onSuccess {
                    _toastEvents.tryEmit("Batch $batchNumber (${questions.size} MCQs) generated!")
                }.onFailure { e ->
                    _aiStatus.value = _aiStatus.value.copy(errorMessage = e.localizedMessage ?: "Failed to save OMR batch.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "OMR generation timed out", e)
                _aiStatus.value = _aiStatus.value.copy(errorMessage = "OMR generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "OMR generation failed", e)
                _aiStatus.value = _aiStatus.value.copy(errorMessage = e.localizedMessage ?: "Failed to generate MCQs.")
            } finally {
                _aiStatus.value = _aiStatus.value.copy(generatingOmr = false)
            }
        }
    }

    fun selectOmrOption(batch: OmrBatchDoc, questionIndex: Int, option: String) {
        if (batch.graded || questionIndex !in batch.questions.indices) return
        viewModelScope.launch {
            val updatedAnswers = MutableList(batch.questions.size) { idx ->
                batch.userAnswers.getOrElse(idx) { "" }
            }
            updatedAnswers[questionIndex] = option
            repository.saveOmrBatch(
                userId = currentUserId,
                dayNumber = batch.dayNumber,
                batchNumber = batch.batchNumber,
                questions = batch.questions,
                userAnswers = updatedAnswers,
                graded = false,
                score = 0
            )
        }
    }

    fun applyQuickOmr(batch: OmrBatchDoc, rawLine: String) {
        if (batch.graded) return
        val tokens = rawLine.uppercase().split(Regex("[\\s,]+")).filter { it.isNotBlank() }
        val updatedAnswers = MutableList(batch.questions.size) { idx ->
            batch.userAnswers.getOrElse(idx) { "" }
        }
        var applied = 0
        tokens.take(batch.questions.size).forEachIndexed { idx, ans ->
            if (ans in listOf("A", "B", "C", "D")) {
                updatedAnswers[idx] = ans
                applied++
            }
        }
        viewModelScope.launch {
            repository.saveOmrBatch(
                userId = currentUserId,
                dayNumber = batch.dayNumber,
                batchNumber = batch.batchNumber,
                questions = batch.questions,
                userAnswers = updatedAnswers,
                graded = false,
                score = 0
            ).onSuccess {
                _toastEvents.tryEmit("Filled $applied OMR bubbles from quick bar!")
            }
        }
    }

    fun gradeOmrBatch(batch: OmrBatchDoc) {
        if (batch.graded) return
        viewModelScope.launch {
            var score = 0
            var trapsAdded = 0
            batch.questions.forEachIndexed { idx, q ->
                val userAns = batch.userAnswers.getOrElse(idx) { "" }
                if (userAns == q.correct) {
                    score++
                } else {
                    val trapNote = q.trapNote.ifBlank {
                        "${q.question} → Correct: (${q.correct}) ${q.optionText(q.correct)}"
                    }
                    repository.addMistakeTrap(currentUserId, q.subject, trapNote)
                    trapsAdded++
                }
            }
            repository.saveOmrBatch(
                userId = currentUserId,
                dayNumber = batch.dayNumber,
                batchNumber = batch.batchNumber,
                questions = batch.questions,
                userAnswers = batch.userAnswers,
                graded = true,
                score = score
            ).onSuccess {
                val msg = if (trapsAdded > 0) {
                    "Batch ${batch.batchNumber} Graded: $score/${batch.questions.size}! $trapsAdded trap(s) saved to Mistake Bank."
                } else {
                    "Batch ${batch.batchNumber} Graded: Perfect $score/${batch.questions.size}!"
                }
                _toastEvents.tryEmit(msg)
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Failed to save graded batch.")
            }
        }
    }

    fun generateCustomSlot4Drill(day: StudyDay, mistakes: List<MistakeTrapDoc>) {
        if (_aiStatus.value.generatingDrill) return
        viewModelScope.launch {
            _aiStatus.value = _aiStatus.value.copy(generatingDrill = true, errorMessage = null)
            try {
                val unmastered = mistakes.filter { !it.mastered }
                val questions = aiService.generateCustomSlot4Drill(day, unmastered)
                repository.saveSlot4Drill(
                    userId = currentUserId,
                    dayNumber = day.dayNumber,
                    questions = questions,
                    evaluation = ""
                ).onSuccess {
                    _toastEvents.tryEmit("Custom Slot 4 Drill generated targeting your Mistake Bank!")
                }.onFailure { e ->
                    _aiStatus.value = _aiStatus.value.copy(errorMessage = e.localizedMessage ?: "Failed to save drill.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Slot 4 drill generation timed out", e)
                _aiStatus.value = _aiStatus.value.copy(errorMessage = "Drill generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Slot 4 drill generation failed", e)
                _aiStatus.value = _aiStatus.value.copy(errorMessage = e.localizedMessage ?: "Failed to generate drill.")
            } finally {
                _aiStatus.value = _aiStatus.value.copy(generatingDrill = false)
            }
        }
    }

    fun gradeSlot4Notebook(
        day: StudyDay,
        currentDrill: Slot4DrillDoc?,
        typedAnswers: String,
        notebookBitmap: Bitmap?
    ) {
        if (_aiStatus.value.gradingNotebook) return
        if (notebookBitmap == null && typedAnswers.isBlank()) {
            _toastEvents.tryEmit("Please upload a notebook photo or type your answers first.")
            return
        }
        val questions = currentDrill?.questions.orEmpty()
        viewModelScope.launch {
            _aiStatus.value = _aiStatus.value.copy(
                gradingNotebook = true,
                streamingEvaluation = "",
                errorMessage = null
            )
            try {
                val feedback = aiService.gradeSlot4Notebook(
                    questions = questions,
                    typedAnswers = typedAnswers,
                    notebookBitmap = notebookBitmap,
                    onStreamingChunk = { partial ->
                        _aiStatus.value = _aiStatus.value.copy(streamingEvaluation = partial)
                    }
                )
                repository.saveSlot4Drill(
                    userId = currentUserId,
                    dayNumber = day.dayNumber,
                    questions = questions,
                    evaluation = feedback
                )
                repository.setSlotCompleted(currentUserId, day.dayNumber, 3, true)
                _toastEvents.tryEmit("Notebook graded by AI Examiner! Slot 4 marked complete.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Notebook grading timed out", e)
                _aiStatus.value = _aiStatus.value.copy(errorMessage = "Notebook grading timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Notebook grading failed", e)
                _aiStatus.value = _aiStatus.value.copy(errorMessage = e.localizedMessage ?: "AI grading failed.")
            } finally {
                _aiStatus.value = _aiStatus.value.copy(gradingNotebook = false, streamingEvaluation = "")
            }
        }
    }

    fun addCustomMistake(subject: String, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.addMistakeTrap(currentUserId, subject, text)
                .onSuccess { _toastEvents.tryEmit("Added to Mistake Bank!") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to add mistake trap.") }
        }
    }

    fun toggleMistakeMastered(mistake: MistakeTrapDoc) {
        viewModelScope.launch {
            repository.toggleMistakeMastered(currentUserId, mistake.id, !mistake.mastered)
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to update trap status.") }
        }
    }

    fun deleteMistake(mistakeId: String) {
        viewModelScope.launch {
            repository.deleteMistake(currentUserId, mistakeId)
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to delete trap.") }
        }
    }

    fun sendCoachMessage(history: List<CoachMessageDoc>, prompt: String) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty() || _aiStatus.value.sendingCoach) return
        val nextIndex = (history.maxOfOrNull { it.orderIndex } ?: 0) + 1
        viewModelScope.launch {
            _aiStatus.value = _aiStatus.value.copy(
                sendingCoach = true,
                streamingCoachReply = "",
                errorMessage = null
            )
            repository.addCoachMessage(currentUserId, "user", cleanPrompt, nextIndex)
            try {
                val reply = aiService.sendCoachMessage(
                    historyMessages = history,
                    userPrompt = cleanPrompt,
                    onStreamingChunk = { partial ->
                        _aiStatus.value = _aiStatus.value.copy(streamingCoachReply = partial)
                    }
                )
                repository.addCoachMessage(currentUserId, "model", reply, nextIndex + 1)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Coach chat timed out", e)
                _aiStatus.value = _aiStatus.value.copy(errorMessage = "AI Coach timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Coach chat failed", e)
                _aiStatus.value = _aiStatus.value.copy(errorMessage = e.localizedMessage ?: "AI Coach failed to respond.")
            } finally {
                _aiStatus.value = _aiStatus.value.copy(sendingCoach = false, streamingCoachReply = "")
            }
        }
    }

    fun clearCoachChat(existingMessages: List<CoachMessageDoc>) {
        viewModelScope.launch {
            repository.clearCoachChat(currentUserId, existingMessages.map { it.id })
                .onSuccess { _toastEvents.tryEmit("Coach chat cleared.") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to clear chat.") }
        }
    }

    fun buildBackupJson(data: StudyDashboardData): String =
        repository.buildBackupJson(
            profile = data.profile,
            days = data.days,
            notes = data.notes.values.toList(),
            mistakes = data.mistakes
        )

    fun importBackupJson(jsonText: String) {
        viewModelScope.launch {
            repository.importBackupJson(currentUserId, jsonText)
                .onSuccess { _toastEvents.tryEmit("Study OS backup restored successfully!") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Invalid backup JSON file.") }
        }
    }

    private data class CoreBundle(
        val profile: StreamState<StudyProfile?>,
        val days: StreamState<List<StudyDay>>,
        val notes: StreamState<List<StudyNoteDoc>>,
        val summaries: StreamState<List<OmrSummaryDoc>>
    )

    private data class SecondaryBundle(
        val batches: StreamState<List<OmrBatchDoc>>,
        val drills: StreamState<List<Slot4DrillDoc>>,
        val mistakes: StreamState<List<MistakeTrapDoc>>,
        val coach: StreamState<List<CoachMessageDoc>>
    )
}
