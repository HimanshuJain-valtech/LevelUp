package com.levelup2027.ui.coach

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.levelup2027.ai.CoachError
import com.levelup2027.ai.CoachException
import com.levelup2027.ai.CoachProviderId
import com.levelup2027.ai.CoachUsage
import com.levelup2027.ai.KeyInfo
import com.levelup2027.data.AppContainer
import com.levelup2027.data.PlanData
import com.levelup2027.data.RunLog
import com.levelup2027.data.StrengthSet
import com.levelup2027.domain.AppDay
import com.levelup2027.domain.AppSettings
import com.levelup2027.domain.CoachPrompt
import com.levelup2027.domain.CoachPromptInput
import com.levelup2027.domain.CoachReplyParser
import com.levelup2027.domain.CoachRoutine
import com.levelup2027.domain.EventType
import com.levelup2027.domain.MetricType
import com.levelup2027.domain.RoutinePlan
import com.levelup2027.domain.RoutineProblem
import com.levelup2027.domain.RoutineValidator
import com.levelup2027.ui.UiMessage
import java.time.LocalDateTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CoachData(
    val plan: PlanData,
    val runs: List<RunLog>,
    val sets: List<StrengthSet>,
    val weightKg: Double?,
    val settings: AppSettings,
    val today: Long,
) {
    val provider: CoachProviderId =
        CoachProviderId.entries.firstOrNull { it.name == settings.coachProvider } ?: CoachProviderId.CLAUDE

    val model: String = when (provider) {
        CoachProviderId.CLAUDE -> settings.coachClaudeModel
        CoachProviderId.OPENAI -> settings.coachOpenAiModel
    }

    val raceDate: Long? = plan.events
        .filter { it.type == EventType.RACE_10K }
        .mapNotNull { it.date }
        .filter { it >= today }
        .minOrNull()

    val defaultGoal: String = settings.coachGoal.ifEmpty {
        plan.events.firstOrNull { it.date != null && it.date == raceDate }?.goal.orEmpty()
    }

    val defaultEquipment: String = settings.coachEquipment.ifEmpty {
        plan.exercises.filter { !it.archived && it.equipment.isNotBlank() }
            .flatMap { it.equipment.split(",") }
            .map { it.trim().lowercase() }
            .distinct()
            .joinToString()
    }

    /** The next routine in the coming week, offered as the one to replace. */
    val defaultRoutineId: String? =
        (today..today + 6).firstNotNullOfOrNull { RoutinePlan.routine(it, plan)?.id }
}

/** What the user typed. Null fields follow the defaults. */
data class CoachForm(
    val goal: String? = null,
    val equipment: String? = null,
    val message: String = "",
    val includeWeight: Boolean = false,
    val routineChosen: Boolean = false,
    val routineId: String? = null,
)

/** The exact text of one request, built once so the preview is what gets sent. */
data class CoachRequest(val system: String, val user: String, val replacedId: String?)

data class CoachUi(
    val busy: Boolean = false,
    val error: CoachError? = null,
    val problems: List<RoutineProblem> = emptyList(),
    val usage: CoachUsage? = null,
    val draft: CoachRoutine? = null,
    val replacedId: String? = null,
    val connected: Boolean = false,
    val keySaveFailed: Boolean = false,
    val models: List<String> = emptyList(),
    val keys: Map<CoachProviderId, KeyInfo> = emptyMap(),
)

class CoachViewModel(private val container: AppContainer) : ViewModel() {
    private val coach = container.coach
    private val now = MutableStateFlow(LocalDateTime.now())
    private val messageChannel = Channel<UiMessage>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()
    private var job: Job? = null

    private val uiState = MutableStateFlow(CoachUi())
    val ui: StateFlow<CoachUi> = uiState.asStateFlow()

    private val formState = MutableStateFlow(CoachForm())
    val form: StateFlow<CoachForm> = formState.asStateFlow()

    private val logs = combine(
        container.train.runs,
        container.train.sets,
        container.db.lifeDao().bodyMetrics(),
    ) { runs, sets, metrics -> Triple(runs, sets, metrics) }

    val data: StateFlow<CoachData?> = combine(
        container.plans.plan,
        logs,
        container.settings.flow,
        now,
    ) { plan, (runs, sets, metrics), settings, time ->
        val weight = metrics.filter { it.type == MetricType.WEIGHT_KG }.maxByOrNull { it.date }?.value
        val today = AppDay.today(time, settings.rolloverMin).toEpochDay()
        CoachData(plan, runs.filter { !it.hidden }, sets, weight, settings, today)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        refreshKeys()
    }

    fun onResume() {
        now.value = LocalDateTime.now()
        refreshKeys()
    }

    private fun refreshKeys() {
        viewModelScope.launch {
            val keys = CoachProviderId.entries.associateWith { coach.keyInfo(it) }
            uiState.update { it.copy(keys = keys) }
        }
    }

    fun editForm(change: (CoachForm) -> CoachForm) = formState.update(change)

    fun chooseProvider(provider: CoachProviderId) {
        cancel()
        uiState.update {
            it.copy(error = null, usage = null, connected = false, keySaveFailed = false, models = emptyList())
        }
        viewModelScope.launch { container.settings.update { it.copy(coachProvider = provider.name) } }
    }

    fun saveModel(provider: CoachProviderId, model: String) {
        uiState.update { it.copy(error = null, connected = false) }
        viewModelScope.launch {
            container.settings.update {
                when (provider) {
                    CoachProviderId.CLAUDE -> it.copy(coachClaudeModel = model.trim())
                    CoachProviderId.OPENAI -> it.copy(coachOpenAiModel = model.trim())
                }
            }
        }
    }

    fun saveKey(provider: CoachProviderId, apiKey: String) {
        viewModelScope.launch {
            val saved = coach.saveKey(provider, apiKey)
            uiState.update { it.copy(keySaveFailed = !saved, error = null, connected = false) }
            refreshKeys()
        }
    }

    fun deleteKey(provider: CoachProviderId) {
        cancel()
        viewModelScope.launch {
            coach.deleteKey(provider)
            uiState.update { it.copy(connected = false, models = emptyList()) }
            refreshKeys()
        }
    }

    fun test() {
        val current = data.value ?: return
        request {
            coach.test(current.provider, current.model)
            uiState.update { it.copy(connected = true) }
        }
    }

    fun loadModels() {
        val current = data.value ?: return
        request {
            val models = coach.models(current.provider)
            uiState.update { it.copy(models = models) }
        }
    }

    /** Null while there is nothing to ask. */
    fun buildRequest(): CoachRequest? {
        val current = data.value ?: return null
        val typed = formState.value
        if (typed.message.isBlank()) return null
        val routineId = if (typed.routineChosen) typed.routineId else current.defaultRoutineId
        val input = CoachPromptInput(
            goal = typed.goal ?: current.defaultGoal,
            equipment = typed.equipment ?: current.defaultEquipment,
            weightKg = current.weightKg.takeIf { typed.includeWeight },
            routineId = routineId,
            plan = current.plan,
            runs = current.runs,
            sets = current.sets,
            today = current.today,
            message = typed.message,
        )
        return CoachRequest(CoachPrompt.system, CoachPrompt.user(input), routineId)
    }

    fun send(request: CoachRequest) {
        val current = data.value ?: return
        val typed = formState.value
        request {
            container.settings.update {
                it.copy(
                    coachGoal = typed.goal?.trim() ?: it.coachGoal,
                    coachEquipment = typed.equipment?.trim() ?: it.coachEquipment,
                    coachPreviewSeen = it.coachPreviewSeen + current.provider.name,
                )
            }
            val response = coach.complete(current.provider, current.model, request.system, request.user)
            val routine = CoachReplyParser.parse(response.text)
                ?: throw CoachException(CoachError.BAD_REPLY, response.usage)
            val problems = RoutineValidator.problems(routine)
            uiState.update {
                if (problems.isEmpty()) {
                    it.copy(draft = routine, replacedId = request.replacedId, usage = response.usage)
                } else {
                    it.copy(error = CoachError.BAD_REPLY, problems = problems, usage = response.usage)
                }
            }
        }
    }

    private fun request(block: suspend () -> Unit) {
        if (job?.isActive == true) return
        uiState.update {
            it.copy(busy = true, error = null, problems = emptyList(), usage = null, connected = false)
        }
        job = viewModelScope.launch {
            try {
                block()
            } catch (e: CoachException) {
                uiState.update { it.copy(error = e.error, usage = e.usage) }
            } finally {
                uiState.update { it.copy(busy = false) }
            }
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        uiState.update { it.copy(busy = false) }
    }

    fun editDraft(draft: CoachRoutine) = uiState.update { it.copy(draft = draft) }

    fun discardDraft() = uiState.update { it.copy(draft = null) }

    fun apply() {
        val current = data.value ?: return
        val draft = uiState.value.draft ?: return
        if (RoutineValidator.problems(draft).isNotEmpty()) return
        val replacedId = uiState.value.replacedId
        // Cleared first, so a second tap cannot apply twice.
        uiState.update { it.copy(draft = null) }
        viewModelScope.launch {
            container.train.applyCoachRoutine(draft, replacedId, current.today)
            messageChannel.send(UiMessage.PLAN_UPDATED)
        }
    }

    fun undo() {
        viewModelScope.launch {
            val done = container.plans.undoLast()
            messageChannel.send(if (done) UiMessage.UNDONE else UiMessage.NOTHING_TO_UNDO)
        }
    }
}
