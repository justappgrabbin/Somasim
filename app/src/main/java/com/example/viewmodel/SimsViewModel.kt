package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ProceduralShotDoc
import com.example.data.RpgCampaignDoc
import com.example.data.RpgFirestoreMapper
import com.example.data.RpgFirestoreRepository
import com.example.data.SimsPaperRepository
import com.example.data.VisualBiblePlanner
import com.example.engine.KleinTr183Engine
import com.example.engine.ProceduralPhotoRenderer
import com.example.model.AppTab
import com.example.model.CampaignSummary
import com.example.model.CloudSyncStatus
import com.example.model.CodeTargetFormat
import com.example.model.CompiledRpgProgram
import com.example.model.ContinuityVerificationReport
import com.example.model.FsmState
import com.example.model.HsiParadigm
import com.example.model.MotionStyle
import com.example.model.PhotoFilterStyle
import com.example.model.PlannedVisualShot
import com.example.model.ProceduralPhotoRecord
import com.example.model.RpgActionType
import com.example.model.RpgCameraPreset
import com.example.model.RpgChoice
import com.example.model.RpgStats
import com.example.model.SemanticNode
import com.example.model.SemanticTriple
import com.example.model.SimulationMode
import com.example.model.StochasticRule
import com.example.model.StoryLogEntry
import com.example.model.VideoLightingMood
import com.example.model.VisualBibleEntry
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface CloudStreamState<out T> {
    data object Loading : CloudStreamState<Nothing>
    data class Success<T>(val data: T) : CloudStreamState<T>
    data class Error(val message: String) : CloudStreamState<Nothing>
}

data class SimsUiState(
    val activeTab: AppTab = AppTab.STORYLINES,
    val darkTheme: Boolean = true,

    // Cloud Sync & Campaigns (Firestore)
    val activeCampaignId: String = "manor_default",
    val activeCampaignTitle: String = "The Clockwork Manor Mystery",
    val isActiveCampaignInCloud: Boolean = false,
    val savedCampaigns: List<CampaignSummary> = emptyList(),
    val cloudShots: List<ProceduralShotDoc> = emptyList(),
    val syncStatus: CloudSyncStatus = CloudSyncStatus.LOADING,
    val syncErrorMessage: String? = null,

    // Way 2: AutoNovel (TR183 Semantic Network RPG)
    val nodes: List<SemanticNode> = KleinTr183Engine.initialNodes,
    val triples: List<SemanticTriple> = KleinTr183Engine.initialTriples,
    val storyLog: List<StoryLogEntry> = KleinTr183Engine.initialStoryLog,
    val rpgStats: RpgStats = RpgStats(),
    val selectedNodeId: String = "hero",
    val proceduralChoices: List<RpgChoice> = KleinTr183Engine.buildProceduralChoices(
        KleinTr183Engine.initialRules,
        KleinTr183Engine.initialTriples,
        KleinTr183Engine.initialNodes
    ),

    // Way 1: AutoCode (TR183 Meta-Compiler & COLING Auto-Inference)
    val rules: List<StochasticRule> = KleinTr183Engine.initialRules,
    val codeFormat: CodeTargetFormat = CodeTargetFormat.KOTLIN_SIMS_FSM,
    val customSubjectId: String = "hero",
    val customRelation: String = "INVESTIGATES",
    val customObjectId: String = "cipher",
    val compiledProgram: CompiledRpgProgram = KleinTr183Engine.compileGrammarProgram(
        version = 1,
        format = CodeTargetFormat.KOTLIN_SIMS_FSM,
        rules = KleinTr183Engine.initialRules,
        triples = KleinTr183Engine.initialTriples,
        currentTick = 1
    ),
    val compiledCode: String = compiledProgram.sourceCode,
    val lastExecutedTrace: String? = null,

    // Way 3: AutoVisual (Visual Bible + Procedural Visual Planner + Synthesizer)
    val visualBible: List<VisualBibleEntry> = VisualBiblePlanner.defaultBible,
    val simulationMode: SimulationMode = SimulationMode.SIMS_STYLIZED,
    val simulationStyle: MotionStyle = MotionStyle.CAUTIOUS,
    val activeActionType: RpgActionType = RpgActionType.INSPECT_RELIC,
    val lightingMood: VideoLightingMood = VideoLightingMood.CANDLELIT_MANOR,
    val cameraPreset: RpgCameraPreset = RpgCameraPreset.WIDE_ROOM,
    val photoFilter: PhotoFilterStyle = PhotoFilterStyle.PLOTTER_1973,
    val isVideoPlaying: Boolean = true,
    val videoProgress: Float = 0.15f,
    val customBackdropBitmap: Bitmap? = null,
    val hasCustomBackdrop: Boolean = false,
    val capturedPhotos: List<ProceduralPhotoRecord> = emptyList(),
    val isRenderingPhoto: Boolean = false,
    val previewPhoto: ProceduralPhotoRecord? = null,
    val plannedShot: PlannedVisualShot = VisualBiblePlanner.buildShotSpec(
        tick = 1,
        latestTriple = KleinTr183Engine.initialTriples.lastOrNull(),
        actionType = RpgActionType.INSPECT_RELIC,
        style = MotionStyle.CAUTIOUS,
        camera = RpgCameraPreset.WIDE_ROOM,
        lighting = VideoLightingMood.CANDLELIT_MANOR,
        bible = VisualBiblePlanner.defaultBible
    ),
    val continuityReport: ContinuityVerificationReport? = null,

    // Mesh & §2 Papers Reference
    val selectedParadigm: HsiParadigm = HsiParadigm.ALL,
    val expandedMethodId: String? = "sims_ours",
    val selectedAxisIndex: Int = 0,
    val expandedPaperSectionId: String = "klein_autoinfer"
) {
    val activeFsmState: FsmState
        get() = when {
            simulationMode == SimulationMode.PRIOR_PHYSICS && videoProgress > 0.48f -> FsmState.IDLE
            videoProgress < 0.10f -> FsmState.IDLE
            videoProgress < 0.34f -> FsmState.NAVIGATE
            videoProgress < 0.56f -> FsmState.AVOID_OBSTACLE
            videoProgress < 0.72f -> FsmState.APPROACH_SEAT
            videoProgress < 0.86f -> FsmState.INTERACT_PROP
            else -> FsmState.REST_STYLIZED
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SimsViewModel(
    private val repository: RpgFirestoreRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(SimsUiState())
    val uiState: StateFlow<SimsUiState> = _uiState.asStateFlow()
    private var stochasticSeed = 1973
    private var hasHydratedInitialCloud = false
    private var latestCloudDocs: List<RpgCampaignDoc> = emptyList()

    // Two-Tier Flow Error Unwrapping for campaigns stream
    private val campaignsStreamState: StateFlow<CloudStreamState<List<RpgCampaignDoc>>> =
        repository.observeCampaigns(currentUserId)
            .map<List<RpgCampaignDoc>, CloudStreamState<List<RpgCampaignDoc>>> { CloudStreamState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing campaigns", rootError)
                emit(CloudStreamState.Error(rootError.message ?: "Failed to observe cloud campaigns"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = CloudStreamState.Loading
            )

    private val shotsStreamState: StateFlow<CloudStreamState<List<ProceduralShotDoc>>> =
        _uiState.map { it.activeCampaignId }
            .distinctUntilChanged()
            .flatMapLatest { campaignId ->
                repository.observeShots(currentUserId, campaignId)
                    .map<List<ProceduralShotDoc>, CloudStreamState<List<ProceduralShotDoc>>> {
                        CloudStreamState.Success(it)
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing procedural shots", rootError)
                        emit(CloudStreamState.Error(rootError.message ?: "Failed to observe shots"))
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = CloudStreamState.Loading
            )

    init {
        viewModelScope.launch {
            campaignsStreamState.collect { stream ->
                when (stream) {
                    is CloudStreamState.Loading -> {
                        _uiState.update { it.copy(syncStatus = CloudSyncStatus.LOADING, syncErrorMessage = null) }
                    }
                    is CloudStreamState.Error -> {
                        _uiState.update {
                            it.copy(
                                syncStatus = CloudSyncStatus.ERROR,
                                syncErrorMessage = stream.message
                            )
                        }
                    }
                    is CloudStreamState.Success -> {
                        latestCloudDocs = stream.data
                        val summaries = stream.data.map { doc ->
                            CampaignSummary(
                                id = doc.id,
                                title = doc.title,
                                tick = doc.tick.toInt(),
                                cluesFound = doc.cluesFound.toInt()
                            )
                        }
                        _uiState.update { state ->
                            val inCloud = stream.data.any { it.id == state.activeCampaignId }
                            state.copy(
                                savedCampaigns = summaries,
                                isActiveCampaignInCloud = inCloud,
                                syncStatus = if (inCloud) CloudSyncStatus.SYNCED else CloudSyncStatus.LOCAL_DRAFT,
                                syncErrorMessage = null
                            )
                        }
                        if (!hasHydratedInitialCloud) {
                            hasHydratedInitialCloud = true
                            val targetDoc = stream.data.firstOrNull { it.id == _uiState.value.activeCampaignId }
                                ?: stream.data.firstOrNull()
                            if (targetDoc != null) {
                                hydrateFromCampaignDoc(targetDoc)
                            }
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            shotsStreamState.collect { stream ->
                if (stream is CloudStreamState.Success) {
                    _uiState.update { it.copy(cloudShots = stream.data) }
                }
            }
        }
    }

    private fun hydrateFromCampaignDoc(doc: RpgCampaignDoc) {
        val triples = RpgFirestoreMapper.mapsToTriples(doc.triples)
        val rules = RpgFirestoreMapper.mapsToRules(doc.rules)
        val storyLog = RpgFirestoreMapper.mapsToStoryLog(doc.storyLog)
        val visualBible = RpgFirestoreMapper.mapsToVisualBible(doc.visualBible)
        val simMode = SimulationMode.entries.firstOrNull { it.name == doc.simulationMode }
            ?: SimulationMode.SIMS_STYLIZED
        val simStyle = MotionStyle.entries.firstOrNull { it.name == doc.simulationStyle }
            ?: MotionStyle.CAUTIOUS
        val actionType = RpgActionType.entries.firstOrNull { it.name == doc.activeActionType }
            ?: RpgActionType.INSPECT_RELIC
        val stats = RpgStats(
            tick = doc.tick.toInt().coerceAtLeast(1),
            resolve = doc.resolve.toInt().coerceIn(0, 100),
            suspicion = doc.suspicion.toInt().coerceIn(0, 100),
            cluesFound = doc.cluesFound.toInt().coerceAtLeast(0),
            activeLocation = doc.activeLocation.ifBlank { "Clockwork Study" },
            learnedMetaRules = doc.learnedMetaRules.ifEmpty { listOf("RULE_VERIFY_ALIBI") }
        )

        _uiState.update { state ->
            refreshDerivedState(
                state.copy(
                    activeCampaignId = doc.id,
                    activeCampaignTitle = doc.title.ifBlank { "The Clockwork Manor Mystery" },
                    isActiveCampaignInCloud = true,
                    syncStatus = CloudSyncStatus.SYNCED,
                    triples = triples,
                    rules = rules,
                    storyLog = storyLog,
                    visualBible = visualBible,
                    rpgStats = stats,
                    selectedNodeId = doc.selectedNodeId.ifBlank { "hero" },
                    simulationMode = simMode,
                    simulationStyle = simStyle,
                    activeActionType = actionType
                )
            )
        }
    }

    private fun refreshDerivedState(
        state: SimsUiState,
        bumpProgramVersion: Boolean = false
    ): SimsUiState {
        val nextVersion = if (bumpProgramVersion) state.compiledProgram.version + 1 else state.compiledProgram.version
        val program = KleinTr183Engine.compileGrammarProgram(
            version = nextVersion,
            format = state.codeFormat,
            rules = state.rules,
            triples = state.triples,
            currentTick = state.rpgStats.tick
        )
        return state.copy(
            proceduralChoices = KleinTr183Engine.buildProceduralChoices(
                rules = state.rules,
                triples = state.triples,
                nodes = state.nodes
            ),
            compiledProgram = program,
            compiledCode = program.sourceCode,
            plannedShot = VisualBiblePlanner.buildShotSpec(
                tick = state.rpgStats.tick,
                latestTriple = state.triples.lastOrNull(),
                actionType = state.activeActionType,
                style = state.simulationStyle,
                camera = state.cameraPreset,
                lighting = state.lightingMood,
                bible = state.visualBible
            )
        )
    }

    private fun persistActiveCampaign() {
        val snapshot = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(syncStatus = CloudSyncStatus.SYNCING, syncErrorMessage = null) }
            val result = repository.saveCampaign(
                campaignId = snapshot.activeCampaignId,
                isExistingInCloud = snapshot.isActiveCampaignInCloud,
                title = snapshot.activeCampaignTitle,
                stats = snapshot.rpgStats,
                selectedNodeId = snapshot.selectedNodeId,
                triples = snapshot.triples,
                rules = snapshot.rules,
                storyLog = snapshot.storyLog,
                visualBible = snapshot.visualBible,
                simulationMode = snapshot.simulationMode,
                simulationStyle = snapshot.simulationStyle,
                activeActionType = snapshot.activeActionType
            )
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isActiveCampaignInCloud = true,
                        syncStatus = CloudSyncStatus.SYNCED,
                        syncErrorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        syncStatus = CloudSyncStatus.ERROR,
                        syncErrorMessage = err.localizedMessage ?: "Cloud sync failed"
                    )
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleTheme() {
        _uiState.update { it.copy(darkTheme = !it.darkTheme) }
    }

    // --- Cloud Campaign Management ---

    fun syncNow() {
        persistActiveCampaign()
    }

    fun createNewCampaign(rawTitle: String) {
        val cleanTitle = rawTitle.trim().take(80).ifEmpty { "Manor Run #${latestCloudDocs.size + 1}" }
        val newId = "run_${System.currentTimeMillis()}"
        _uiState.update { state ->
            refreshDerivedState(
                state.copy(
                    activeCampaignId = newId,
                    activeCampaignTitle = cleanTitle,
                    isActiveCampaignInCloud = false,
                    triples = KleinTr183Engine.initialTriples,
                    rules = KleinTr183Engine.initialRules,
                    storyLog = KleinTr183Engine.initialStoryLog,
                    visualBible = VisualBiblePlanner.defaultBible,
                    rpgStats = RpgStats(),
                    selectedNodeId = "hero",
                    simulationMode = SimulationMode.SIMS_STYLIZED,
                    simulationStyle = MotionStyle.CAUTIOUS,
                    activeActionType = RpgActionType.INSPECT_RELIC,
                    continuityReport = null
                )
            )
        }
        persistActiveCampaign()
    }

    fun selectCampaign(campaignId: String) {
        val target = latestCloudDocs.firstOrNull { it.id == campaignId } ?: return
        hydrateFromCampaignDoc(target)
    }

    fun deleteCampaign(campaignId: String) {
        viewModelScope.launch {
            val result = repository.deleteCampaign(campaignId)
            result.onFailure { err ->
                _uiState.update {
                    it.copy(
                        syncStatus = CloudSyncStatus.ERROR,
                        syncErrorMessage = err.localizedMessage ?: "Failed to delete campaign"
                    )
                }
            }
        }
    }

    // --- AutoNovel (Generative Grammar -> Procedural RPG) Actions ---

    fun selectGraphNode(nodeId: String) {
        _uiState.update { it.copy(selectedNodeId = nodeId) }
    }

    fun generateGrammarStoryBeat() {
        stochasticSeed += 23
        _uiState.update { state ->
            val nextTick = state.rpgStats.tick + 1
            val execution = KleinTr183Engine.executeCompiledRpgProgram(
                program = state.compiledProgram,
                triples = state.triples,
                nodes = state.nodes,
                nextTick = nextTick,
                seed = stochasticSeed
            )
            val op = execution.executedInstruction
            val updatedMeta = if (op.metaPass && op.ruleId !in state.rpgStats.learnedMetaRules) {
                state.rpgStats.learnedMetaRules + op.ruleId
            } else {
                state.rpgStats.learnedMetaRules
            }
            val updatedStats = state.rpgStats.copy(
                tick = nextTick,
                resolve = (state.rpgStats.resolve + op.resolveDelta).coerceIn(0, 100),
                suspicion = (state.rpgStats.suspicion + op.suspicionDelta).coerceIn(0, 100),
                cluesFound = state.rpgStats.cluesFound + op.clueGain,
                learnedMetaRules = updatedMeta
            )
            refreshDerivedState(
                state.copy(
                    triples = state.triples + execution.emittedTriple,
                    storyLog = listOf(execution.storyEntry) + state.storyLog,
                    rpgStats = updatedStats,
                    selectedNodeId = execution.emittedTriple.objectId,
                    simulationStyle = op.simsStyle,
                    activeActionType = op.actionType,
                    lastExecutedTrace = execution.traceLine
                )
            )
        }
        persistActiveCampaign()
    }

    fun chooseRpgAction(choice: RpgChoice) {
        _uiState.update { state ->
            val nextTick = state.rpgStats.tick + 1
            val matchingRuleId = state.compiledProgram.instructions
                .firstOrNull { "g_${it.ruleId.lowercase()}" == choice.id }
                ?.ruleId
            if (matchingRuleId != null) {
                val execution = KleinTr183Engine.executeCompiledRpgProgram(
                    program = state.compiledProgram,
                    triples = state.triples,
                    nodes = state.nodes,
                    nextTick = nextTick,
                    seed = stochasticSeed,
                    preferredRuleId = matchingRuleId
                )
                val op = execution.executedInstruction
                val updatedMeta = if (choice.metaRulePassed != null && choice.metaRulePassed !in state.rpgStats.learnedMetaRules) {
                    state.rpgStats.learnedMetaRules + choice.metaRulePassed
                } else {
                    state.rpgStats.learnedMetaRules
                }
                val updatedStats = state.rpgStats.copy(
                    tick = nextTick,
                    resolve = (state.rpgStats.resolve + choice.resolveDelta).coerceIn(0, 100),
                    suspicion = (state.rpgStats.suspicion + choice.suspicionDelta).coerceIn(0, 100),
                    cluesFound = state.rpgStats.cluesFound + choice.clueGain,
                    learnedMetaRules = updatedMeta
                )
                refreshDerivedState(
                    state.copy(
                        triples = state.triples + execution.emittedTriple,
                        storyLog = listOf(execution.storyEntry) + state.storyLog,
                        rpgStats = updatedStats,
                        selectedNodeId = execution.emittedTriple.objectId,
                        simulationStyle = op.simsStyle,
                        activeActionType = op.actionType,
                        lastExecutedTrace = execution.traceLine
                    )
                )
            } else {
                val newTriple = SemanticTriple(
                    id = "t_${nextTick}_${choice.id}",
                    subjectId = choice.subjectId,
                    relation = choice.relation,
                    objectId = choice.objectId,
                    timestamp = nextTick,
                    isMetaRule = choice.metaRulePassed != null
                )
                val newLog = KleinTr183Engine.compileProse(
                    triple = newTriple,
                    previousTriple = state.triples.lastOrNull(),
                    nodes = state.nodes,
                    baseEvent = choice.proseEvent,
                    currentTick = nextTick
                )
                val updatedTriples = state.triples + newTriple
                val updatedMeta = if (choice.metaRulePassed != null && choice.metaRulePassed !in state.rpgStats.learnedMetaRules) {
                    state.rpgStats.learnedMetaRules + choice.metaRulePassed
                } else {
                    state.rpgStats.learnedMetaRules
                }
                val updatedStats = state.rpgStats.copy(
                    tick = nextTick,
                    resolve = (state.rpgStats.resolve + choice.resolveDelta).coerceIn(0, 100),
                    suspicion = (state.rpgStats.suspicion + choice.suspicionDelta).coerceIn(0, 100),
                    cluesFound = state.rpgStats.cluesFound + choice.clueGain,
                    learnedMetaRules = updatedMeta
                )
                refreshDerivedState(
                    state.copy(
                        triples = updatedTriples,
                        storyLog = listOf(newLog) + state.storyLog,
                        rpgStats = updatedStats,
                        selectedNodeId = choice.objectId,
                        simulationStyle = choice.style,
                        activeActionType = choice.actionType,
                        lastExecutedTrace = "Direct Turn -> (${newTriple.subjectId}, ${newTriple.relation}, ${newTriple.objectId}) -> SIMS(${choice.style.name})"
                    )
                )
            }
        }
        persistActiveCampaign()
    }

    fun stageCurrentBeatInMeshVideo() {
        _uiState.update {
            refreshDerivedState(
                it.copy(
                    activeTab = AppTab.VIDEO_PHOTOS,
                    simulationMode = SimulationMode.SIMS_STYLIZED,
                    videoProgress = 0f,
                    isVideoPlaying = true
                )
            )
        }
    }

    fun resetStoryCampaign() {
        _uiState.update { state ->
            refreshDerivedState(
                state.copy(
                    triples = KleinTr183Engine.initialTriples,
                    storyLog = KleinTr183Engine.initialStoryLog,
                    rpgStats = RpgStats(),
                    selectedNodeId = "hero",
                    continuityReport = null
                )
            )
        }
        persistActiveCampaign()
    }

    // --- AutoCode & Auto-Inference Actions ---

    fun selectCodeFormat(format: CodeTargetFormat) {
        _uiState.update { state ->
            state.copy(
                codeFormat = format,
                compiledCode = KleinTr183Engine.compileRulesToCode(
                    format,
                    state.rules,
                    state.triples,
                    state.rpgStats.tick
                )
            )
        }
    }

    fun toggleRuleEnabled(ruleId: String) {
        _uiState.update { state ->
            val updatedRules = state.rules.map {
                if (it.id == ruleId) it.copy(enabled = !it.enabled) else it
            }
            refreshDerivedState(state.copy(rules = updatedRules), bumpProgramVersion = true)
        }
        persistActiveCampaign()
    }

    fun updateRuleProbability(ruleId: String, probability: Float) {
        _uiState.update { state ->
            val updatedRules = state.rules.map {
                if (it.id == ruleId) it.copy(probability = probability.coerceIn(0.1f, 1.0f)) else it
            }
            refreshDerivedState(state.copy(rules = updatedRules), bumpProgramVersion = true)
        }
    }

    fun autoInferRuleFromCurrentTriples() {
        _uiState.update { state ->
            val inferred = KleinTr183Engine.inferRuleFromTriples(state.triples, state.rules)
            val updatedRules = listOf(inferred) + state.rules
            refreshDerivedState(state.copy(rules = updatedRules), bumpProgramVersion = true)
        }
        persistActiveCampaign()
    }

    fun updateCustomRelation(relation: String) {
        _uiState.update { it.copy(customRelation = relation) }
    }

    fun cycleCustomSubject() {
        _uiState.update { state ->
            val ids = state.nodes.map { it.id }
            val next = ids[(ids.indexOf(state.customSubjectId) + 1) % ids.size]
            state.copy(customSubjectId = next)
        }
    }

    fun cycleCustomObject() {
        _uiState.update { state ->
            val ids = state.nodes.map { it.id }
            val next = ids[(ids.indexOf(state.customObjectId) + 1) % ids.size]
            state.copy(customObjectId = next)
        }
    }

    fun injectCustomTriple() {
        _uiState.update { state ->
            val nextTick = state.rpgStats.tick + 1
            val rel = state.customRelation.trim().uppercase().replace(' ', '_').ifEmpty { "OBSERVES" }
            val triple = SemanticTriple(
                id = "t_custom_$nextTick",
                subjectId = state.customSubjectId,
                relation = rel,
                objectId = state.customObjectId,
                timestamp = nextTick
            )
            val updatedTriples = state.triples + triple
            val log = KleinTr183Engine.compileProse(
                triple = triple,
                previousTriple = state.triples.lastOrNull(),
                nodes = state.nodes,
                baseEvent = "Injected triple from AutoCode IDE: (${triple.subjectId}, $rel, ${triple.objectId}).",
                currentTick = nextTick
            )
            refreshDerivedState(
                state.copy(
                    triples = updatedTriples,
                    storyLog = listOf(log) + state.storyLog,
                    rpgStats = state.rpgStats.copy(tick = nextTick)
                )
            )
        }
        persistActiveCampaign()
    }

    fun runStochasticRuleTick() {
        stochasticSeed += 17
        _uiState.update { state ->
            val nextTick = state.rpgStats.tick + 1
            val execution = KleinTr183Engine.executeCompiledRpgProgram(
                program = state.compiledProgram,
                triples = state.triples,
                nodes = state.nodes,
                nextTick = nextTick,
                seed = stochasticSeed
            )
            val op = execution.executedInstruction
            val updatedMeta = if (op.metaPass && op.ruleId !in state.rpgStats.learnedMetaRules) {
                state.rpgStats.learnedMetaRules + op.ruleId
            } else {
                state.rpgStats.learnedMetaRules
            }
            val updatedStats = state.rpgStats.copy(
                tick = nextTick,
                resolve = (state.rpgStats.resolve + op.resolveDelta).coerceIn(0, 100),
                suspicion = (state.rpgStats.suspicion + op.suspicionDelta).coerceIn(0, 100),
                cluesFound = state.rpgStats.cluesFound + op.clueGain,
                learnedMetaRules = updatedMeta
            )
            refreshDerivedState(
                state.copy(
                    triples = state.triples + execution.emittedTriple,
                    storyLog = listOf(execution.storyEntry) + state.storyLog,
                    rpgStats = updatedStats,
                    selectedNodeId = execution.emittedTriple.objectId,
                    simulationStyle = op.simsStyle,
                    activeActionType = op.actionType,
                    lastExecutedTrace = execution.traceLine
                )
            )
        }
        persistActiveCampaign()
    }

    // --- AutoVisual: Visual Bible, Planner, Video & Photo Synthesizer Actions ---

    fun toggleBibleLock(entryId: String) {
        _uiState.update { state ->
            val updated = state.visualBible.map {
                if (it.id == entryId) it.copy(continuityLocked = !it.continuityLocked) else it
            }
            refreshDerivedState(state.copy(visualBible = updated))
        }
        persistActiveCampaign()
    }

    fun verifyShotContinuity() {
        _uiState.update { state ->
            val report = VisualBiblePlanner.verifyShotContinuity(
                shot = state.plannedShot,
                latestStory = state.storyLog.firstOrNull(),
                fsmCode = state.activeFsmState.code
            )
            state.copy(continuityReport = report)
        }
    }

    fun selectSimulationMode(mode: SimulationMode) {
        _uiState.update { it.copy(simulationMode = mode) }
    }

    fun selectSimulationStyle(style: MotionStyle) {
        _uiState.update { refreshDerivedState(it.copy(simulationStyle = style)) }
    }

    fun selectRpgActionType(actionType: RpgActionType) {
        _uiState.update {
            refreshDerivedState(it.copy(activeActionType = actionType, videoProgress = 0f, isVideoPlaying = true))
        }
    }

    fun selectLightingMood(mood: VideoLightingMood) {
        _uiState.update { refreshDerivedState(it.copy(lightingMood = mood)) }
    }

    fun selectCameraPreset(preset: RpgCameraPreset) {
        _uiState.update { refreshDerivedState(it.copy(cameraPreset = preset)) }
    }

    fun selectPhotoFilter(filter: PhotoFilterStyle) {
        _uiState.update { it.copy(photoFilter = filter) }
    }

    fun toggleVideoPlaying() {
        _uiState.update { it.copy(isVideoPlaying = !it.isVideoPlaying) }
    }

    fun updateVideoProgress(progress: Float) {
        _uiState.update { it.copy(videoProgress = progress.coerceIn(0f, 1f)) }
    }

    fun resetVideoLoop() {
        _uiState.update { it.copy(videoProgress = 0f, isVideoPlaying = true) }
    }

    fun loadPickedBackdrop(context: Context, uri: Uri) {
        viewModelScope.launch {
            val bmp = ProceduralPhotoRenderer.loadDownsampledBackdrop(context, uri)
            if (bmp != null) {
                _uiState.update { it.copy(customBackdropBitmap = bmp, hasCustomBackdrop = true) }
            }
        }
    }

    fun clearBackdrop() {
        _uiState.update { it.copy(customBackdropBitmap = null, hasCustomBackdrop = false) }
    }

    fun captureProceduralPhoto(onCaptured: () -> Unit = {}) {
        val snapshot = _uiState.value
        if (snapshot.isRenderingPhoto) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRenderingPhoto = true) }
            val latestTriple = snapshot.triples.lastOrNull()?.let {
                "(${it.subjectId}, ${it.relation}, ${it.objectId}, t=${it.timestamp})"
            } ?: "(hero, LOCATED_IN, study)"
            val bmp = ProceduralPhotoRenderer.renderProceduralScenePhoto(
                tick = snapshot.rpgStats.tick,
                progress = snapshot.videoProgress,
                motionStyle = snapshot.simulationStyle,
                actionType = snapshot.activeActionType,
                filter = snapshot.photoFilter,
                tripleTag = latestTriple,
                backdrop = snapshot.customBackdropBitmap
            )
            val shotDocId = "shot_${System.currentTimeMillis()}"
            val title = "${snapshot.plannedShot.shotId} · ${snapshot.photoFilter.label}"
            val caption = "${snapshot.activeActionType.label} (${snapshot.simulationStyle.label})"
            val tripleTag = "$latestTriple · Locks:${snapshot.plannedShot.continuityLocks.size}"
            val record = ProceduralPhotoRecord(
                id = shotDocId,
                title = title,
                caption = caption,
                tick = snapshot.rpgStats.tick,
                filterStyle = snapshot.photoFilter,
                tripleTag = tripleTag,
                bitmap = bmp
            )
            _uiState.update {
                it.copy(
                    capturedPhotos = listOf(record) + it.capturedPhotos,
                    isRenderingPhoto = false
                )
            }
            onCaptured()

            // Ensure parent campaign doc exists in Firestore before creating subcollection shot doc
            if (!snapshot.isActiveCampaignInCloud) {
                val saveRes = repository.saveCampaign(
                    campaignId = snapshot.activeCampaignId,
                    isExistingInCloud = false,
                    title = snapshot.activeCampaignTitle,
                    stats = snapshot.rpgStats,
                    selectedNodeId = snapshot.selectedNodeId,
                    triples = snapshot.triples,
                    rules = snapshot.rules,
                    storyLog = snapshot.storyLog,
                    visualBible = snapshot.visualBible,
                    simulationMode = snapshot.simulationMode,
                    simulationStyle = snapshot.simulationStyle,
                    activeActionType = snapshot.activeActionType
                )
                if (saveRes.isSuccess) {
                    _uiState.update { it.copy(isActiveCampaignInCloud = true, syncStatus = CloudSyncStatus.SYNCED) }
                }
            }
            repository.saveProceduralShot(
                campaignId = snapshot.activeCampaignId,
                shotDocId = shotDocId,
                shotId = snapshot.plannedShot.shotId,
                title = title,
                caption = caption,
                tick = snapshot.rpgStats.tick,
                filterStyle = snapshot.photoFilter,
                tripleTag = tripleTag,
                compiledPromptSpec = snapshot.plannedShot.compiledPromptSpec
            )
        }
    }

    fun openPhotoPreview(record: ProceduralPhotoRecord?) {
        _uiState.update { it.copy(previewPhoto = record) }
    }

    // --- Mesh & §2 Paper Actions ---

    fun selectParadigm(paradigm: HsiParadigm) {
        _uiState.update { state ->
            val firstMatching = SimsPaperRepository.relatedWorks.firstOrNull {
                paradigm == HsiParadigm.ALL || it.paradigm == paradigm
            }?.id
            state.copy(selectedParadigm = paradigm, expandedMethodId = firstMatching)
        }
    }

    fun toggleMethodExpanded(methodId: String) {
        _uiState.update { state ->
            state.copy(expandedMethodId = if (state.expandedMethodId == methodId) null else methodId)
        }
    }

    fun selectCapabilityAxis(index: Int) {
        _uiState.update { it.copy(selectedAxisIndex = index) }
    }

    fun selectPaperSection(sectionId: String) {
        _uiState.update { state ->
            state.copy(expandedPaperSectionId = if (state.expandedPaperSectionId == sectionId) "" else sectionId)
        }
    }

    private companion object {
        const val TAG = "SimsViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
