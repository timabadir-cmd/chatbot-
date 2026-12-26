package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiLegalRepository
import com.example.data.ai.CaseReadinessAssessment
import com.example.data.ai.JudicialTemplates
import com.example.data.firestore.ZemeniFirestoreRepository
import com.example.data.model.AppLanguage
import com.example.data.model.CaseJudicialMeta
import com.example.data.model.ChatMessage
import com.example.data.model.DraftGrade
import com.example.data.model.DraftType
import com.example.data.model.JudicialTemplateType
import com.example.data.model.LegalCase
import com.example.data.model.MessageRole
import com.example.data.model.StyleDoc
import com.example.data.model.UserSettingsDoc
import com.example.data.model.ZemeniModelOption
import com.example.data.preferences.KnownGoogleAccount
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.i18n.ZemeniI18n
import com.example.util.AttachedCaseDocument
import com.example.util.CourtDecisionData
import com.example.util.CourtDecisionDocxExporter
import com.example.util.DocumentImportHelper
import com.example.util.DraftHistoryStack
import com.example.util.DraftVersionEntry
import com.example.util.EthiopianCalendarHelper
import com.example.util.EthiopianDate
import com.example.util.ExtractedDocumentInput
import com.example.util.HearingReminder
import com.example.util.HearingReminderManager
import com.example.util.ImageScanProcessor
import com.example.util.LocalOfflineCache
import com.example.util.LockedPdfPayload
import com.example.util.ZemeniNotificationHelper
import com.example.voice.ZemenaiVoiceController
import com.example.voice.ZemenaiVoiceState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ZemeniTab {
    WORKSPACE,
    CHAT,
    ARCHIVES,
}

enum class VoiceDictationTarget {
    JUDGE_DIRECTION,
    PLAINTIFF_NOTES,
    DEFENDANT_NOTES,
}

data class DraftRefineTurn(
    val id: String,
    val instruction: String,
    val resultNotice: String,
)

data class WorkspaceChatSyncInfo(
    val docketLabel: String,
    val photoCount: Int,
    val docCount: Int,
    val hasNotesOrSummary: Boolean,
    val hasDraft: Boolean,
) {
    val totalAttachments: Int get() = photoCount + docCount
}

sealed interface StreamLoadState<out T> {
    data object Loading : StreamLoadState<Nothing>
    data class Success<T>(val data: T) : StreamLoadState<T>
    data class Error(val message: String) : StreamLoadState<Nothing>
}

data class ZemeniUiState(
    val selectedTab: ZemeniTab = ZemeniTab.WORKSPACE,
    val language: AppLanguage = AppLanguage.AMHARIC,
    val model: ZemeniModelOption = ZemeniModelOption.HYDROGEN,
    val courtName: String = "",
    val activeCaseId: String = "",
    val caseMetaMap: Map<String, CaseJudicialMeta> = emptyMap(),
    val chatInput: String = "",
    val plaintiffPleadingsInput: String = "",
    val defendantPleadingsInput: String = "",
    val witnessNotesInput: String = "",
    val rawPleadingsInput: String = "",
    val summaryDraft: String = "",
    val draftEditorText: String = "",
    val selectedDraftType: DraftType = DraftType.RULING,
    val selectedDraftGrade: DraftGrade = DraftGrade.NONE,
    val refineInput: String = "",
    val draftRefineTurnsByCase: Map<String, List<DraftRefineTurn>> = emptyMap(),
    val styleGuideText: String = "",
    val archiveSearchQuery: String = "",
    val archiveCaseTypeFilter: String? = null,
    val isImportingDocs: Boolean = false,
    val chatPendingImages: List<Uri> = emptyList(),
    val plaintiffPendingImages: List<Uri> = emptyList(),
    val defendantPendingImages: List<Uri> = emptyList(),
    val witnessPendingImages: List<Uri> = emptyList(),
    val plaintiffPendingDocs: List<AttachedCaseDocument> = emptyList(),
    val defendantPendingDocs: List<AttachedCaseDocument> = emptyList(),
    val witnessPendingDocs: List<AttachedCaseDocument> = emptyList(),
    val summaryPendingImages: List<Uri> = emptyList(),
    val voiceDictationTarget: VoiceDictationTarget = VoiceDictationTarget.JUDGE_DIRECTION,
    val isTranscribingAudio: Boolean = false,
    val isAssessingReadiness: Boolean = false,
    val caseReadiness: CaseReadinessAssessment? = null,
    val isGenerating: Boolean = false,
    val isDirectDecisionGenerating: Boolean = false,
    val generatingTarget: ZemeniTab? = null,
    val streamingChatText: String? = null,
    val geminiApiKey: String = "",
    val isTestingConnection: Boolean = false,
    val connectionTestResult: String? = null,
    val knownAccounts: List<KnownGoogleAccount> = emptyList(),
    val devicePasscode: String = "",
    val isPasscodeLocked: Boolean = false,
    val isOnline: Boolean = true,
    val enhanceDocumentScan: Boolean = true,
    val preparedPhotoCount: Int = 0,
    val draftHistoryRevision: Int = 0,
    val canUndoDraft: Boolean = false,
    val canRedoDraft: Boolean = false,
    val hearingReminders: List<HearingReminder> = emptyList(),
    val offlineCachedCases: List<LegalCase> = emptyList(),
    val offlineCachedStyleDocs: List<StyleDoc> = emptyList(),
    val usingOfflineCache: Boolean = false,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
)

class ZemeniViewModel(
    private val firestoreRepo: ZemeniFirestoreRepository,
    private val aiRepo: AiLegalRepository,
    private val prefsRepo: UserPreferencesRepository,
    private val currentUserId: String,
    appContext: Context,
) : ViewModel() {

    private val appCtx: Context = appContext.applicationContext
    private val draftHistories = mutableMapOf<String, DraftHistoryStack>()
    private var lastChatStreamUiPushMs: Long = 0L
    private var lastDraftStreamUiPushMs: Long = 0L
    private var lastSnapshotSaveMs: Long = 0L

    private val voiceController = ZemenaiVoiceController(
        appContext = appCtx,
        scope = viewModelScope,
    )
    val voiceState: StateFlow<ZemenaiVoiceState> = voiceController.state

    private val _uiState = MutableStateFlow(ZemeniUiState())
    val uiState: StateFlow<ZemeniUiState> = _uiState.asStateFlow()

    val casesState: StateFlow<StreamLoadState<List<LegalCase>>> = firestoreRepo.observeCases(currentUserId)
        .map<List<LegalCase>, StreamLoadState<List<LegalCase>>> { StreamLoadState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing cases", rootError)
            emit(StreamLoadState.Error(rootError.localizedMessage ?: "Failed to load cases"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = StreamLoadState.Loading
        )

    val styleDocsState: StateFlow<StreamLoadState<List<StyleDoc>>> = firestoreRepo.observeStyleDocs(currentUserId)
        .map<List<StyleDoc>, StreamLoadState<List<StyleDoc>>> { StreamLoadState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing style docs", rootError)
            emit(StreamLoadState.Error(rootError.localizedMessage ?: "Failed to load style docs"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = StreamLoadState.Loading
        )

    private val userSettingsFlow: StateFlow<UserSettingsDoc?> = firestoreRepo.observeUserSettings(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing settings", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    @Suppress("OPT_IN_USAGE")
    val messagesState: StateFlow<StreamLoadState<List<ChatMessage>>> = _uiState
        .map { it.activeCaseId }
        .distinctUntilChanged()
        .flatMapLatest { caseId ->
            if (caseId.isBlank()) {
                flowOf(StreamLoadState.Success(emptyList()))
            } else {
                firestoreRepo.observeMessages(currentUserId, caseId)
                    .map<List<ChatMessage>, StreamLoadState<List<ChatMessage>>> {
                        StreamLoadState.Success(it)
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing messages", rootError)
                        emit(StreamLoadState.Error(rootError.localizedMessage ?: "Failed to load messages"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = StreamLoadState.Loading
        )

    private var syncedCaseId: String = ""
    private var syncedStyleFromServer: Boolean = false
    private var hasInitializedPasscodeGate: Boolean = false

    init {
        viewModelScope.launch {
            val snap = LocalOfflineCache.loadSnapshot(appCtx)
            val savedReminders = HearingReminderManager.loadReminders(appCtx)
            _uiState.update { cur ->
                cur.copy(
                    offlineCachedCases = snap.cases,
                    offlineCachedStyleDocs = snap.styleDocs,
                    usingOfflineCache = snap.cases.isNotEmpty() || snap.styleDocs.isNotEmpty(),
                    hearingReminders = savedReminders,
                )
            }
        }

        viewModelScope.launch {
            combine(casesState, styleDocsState) { c, s -> c to s }.collect { (c, s) ->
                val cList = (c as? StreamLoadState.Success)?.data
                val sList = (s as? StreamLoadState.Success)?.data
                if (cList != null || sList != null) {
                    val now = System.currentTimeMillis()
                    if (now - lastSnapshotSaveMs >= 8_000L || lastSnapshotSaveMs == 0L) {
                        lastSnapshotSaveMs = now
                        val casesToSave = cList ?: _uiState.value.offlineCachedCases
                        val docsToSave = sList ?: _uiState.value.offlineCachedStyleDocs
                        LocalOfflineCache.saveSnapshot(appCtx, casesToSave, docsToSave)
                        _uiState.update { cur ->
                            cur.copy(
                                offlineCachedCases = casesToSave,
                                offlineCachedStyleDocs = docsToSave,
                                usingOfflineCache = false,
                            )
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { local ->
                voiceController.setCustomApiKey(local.geminiApiKey)
                val shouldLock = if (!hasInitializedPasscodeGate) {
                    hasInitializedPasscodeGate = true
                    local.devicePasscode.isNotBlank()
                } else {
                    _uiState.value.isPasscodeLocked && local.devicePasscode.isNotBlank()
                }
                _uiState.update { cur ->
                    cur.copy(
                        language = local.language,
                        model = local.model,
                        courtName = cur.courtName.ifEmpty { local.courtName },
                        activeCaseId = cur.activeCaseId.ifEmpty { local.activeCaseId },
                        geminiApiKey = local.geminiApiKey,
                        knownAccounts = local.knownAccounts,
                        caseMetaMap = local.caseMetaMap,
                        devicePasscode = local.devicePasscode,
                        isPasscodeLocked = shouldLock,
                    )
                }
            }
        }

        viewModelScope.launch {
            val strings = ZemeniI18n.get(_uiState.value.language)
            val result = firestoreRepo.ensureBootstrap(
                userId = currentUserId,
                defaultLanguage = _uiState.value.language,
                defaultCaseTitle = strings.defaultCaseTitle,
                defaultCaseCategory = strings.defaultCaseCategory,
                welcomeBotText = strings.welcomeMessage,
            )
            result.onSuccess { defaultCaseId ->
                if (!defaultCaseId.isNullOrBlank() && _uiState.value.activeCaseId.isBlank()) {
                    selectCase(defaultCaseId)
                }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
        }

        viewModelScope.launch {
            userSettingsFlow.collect { settings ->
                if (settings != null && !syncedStyleFromServer) {
                    syncedStyleFromServer = true
                    _uiState.update { cur ->
                        cur.copy(
                            courtName = settings.courtName,
                            language = settings.languageEnum(),
                            model = settings.modelEnum(),
                            styleGuideText = settings.styleGuide,
                        )
                    }
                    prefsRepo.setLanguage(settings.languageEnum())
                    prefsRepo.setModel(settings.modelEnum())
                    prefsRepo.setCourtName(settings.courtName)
                }
            }
        }

        viewModelScope.launch {
            combine(casesState, _uiState.map { it.activeCaseId }.distinctUntilChanged()) { casesLoad, selectedId ->
                casesLoad to selectedId
            }.collect { (casesLoad, selectedId) ->
                if (casesLoad is StreamLoadState.Success) {
                    val list = casesLoad.data
                    val active = list.firstOrNull { it.id == selectedId } ?: list.firstOrNull()
                    if (active != null && active.id != selectedId) {
                        selectCase(active.id)
                    } else if (active != null && active.id != syncedCaseId) {
                        syncedCaseId = active.id
                        recordDraftHistory(active.id, "Loaded", active.draft)
                        _uiState.update {
                            it.copy(
                                summaryDraft = active.summary,
                                draftEditorText = active.draft,
                                selectedDraftType = active.draftTypeEnum(),
                                selectedDraftGrade = active.draftGradeEnum(),
                                draftHistoryRevision = it.draftHistoryRevision + 1,
                                canUndoDraft = historyFor(active.id).canUndo(),
                                canRedoDraft = historyFor(active.id).canRedo(),
                            )
                        }
                    } else if (active == null && selectedId.isNotBlank()) {
                        syncedCaseId = ""
                        _uiState.update {
                            it.copy(
                                activeCaseId = "",
                                summaryDraft = "",
                                draftEditorText = "",
                                selectedDraftGrade = DraftGrade.NONE,
                            )
                        }
                    }
                }
            }
        }
    }

    fun selectTab(tab: ZemeniTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setOnlineStatus(online: Boolean) {
        _uiState.update { it.copy(isOnline = online) }
    }

    fun selectCase(caseId: String) {
        val cases = (casesState.value as? StreamLoadState.Success)?.data
            ?: _uiState.value.offlineCachedCases
        val chosen = cases.firstOrNull { it.id == caseId }
        syncedCaseId = caseId
        val initialDraft = chosen?.draft ?: ""
        recordDraftHistory(caseId, "Opened", initialDraft)
        _uiState.update {
            it.copy(
                activeCaseId = caseId,
                summaryDraft = chosen?.summary ?: "",
                draftEditorText = initialDraft,
                selectedDraftType = chosen?.draftTypeEnum() ?: it.selectedDraftType,
                selectedDraftGrade = chosen?.draftGradeEnum() ?: DraftGrade.NONE,
                caseReadiness = null,
                draftHistoryRevision = it.draftHistoryRevision + 1,
                canUndoDraft = historyFor(caseId).canUndo(),
                canRedoDraft = historyFor(caseId).canRedo(),
            )
        }
        viewModelScope.launch {
            prefsRepo.setActiveCaseId(caseId)
        }
    }

    fun updateLanguage(language: AppLanguage) {
        _uiState.update { it.copy(language = language) }
        viewModelScope.launch {
            prefsRepo.setLanguage(language)
            firestoreRepo.upsertUserSettings(userId = currentUserId, language = language)
        }
    }

    fun updateSettings(
        language: AppLanguage,
        model: ZemeniModelOption,
        courtName: String,
        geminiApiKey: String = _uiState.value.geminiApiKey,
    ) {
        val cleanCourt = courtName.trim().take(120)
        val cleanKey = geminiApiKey.trim().take(256)
        voiceController.setCustomApiKey(cleanKey)
        _uiState.update {
            it.copy(
                language = language,
                model = model,
                courtName = cleanCourt,
                geminiApiKey = cleanKey,
                snackbarMessage = ZemeniI18n.get(language).savedNotice,
            )
        }
        viewModelScope.launch {
            prefsRepo.setLanguage(language)
            prefsRepo.setModel(model)
            prefsRepo.setCourtName(cleanCourt)
            prefsRepo.setGeminiApiKey(cleanKey)
            val res = firestoreRepo.upsertUserSettings(
                userId = currentUserId,
                courtName = cleanCourt,
                language = language,
                model = model,
            )
            res.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
        }
    }

    fun updateGeminiApiKey(apiKey: String) {
        val cleanKey = apiKey.trim().take(256)
        voiceController.setCustomApiKey(cleanKey)
        _uiState.update { it.copy(geminiApiKey = cleanKey, connectionTestResult = null) }
        viewModelScope.launch {
            prefsRepo.setGeminiApiKey(cleanKey)
        }
    }

    fun clearConnectionTestResult() {
        _uiState.update { it.copy(connectionTestResult = null) }
    }

    fun testGeminiConnection(overrideApiKey: String? = null) {
        val snapshot = _uiState.value
        if (snapshot.isTestingConnection) return
        val strings = ZemeniI18n.get(snapshot.language)
        val keyToTest = (overrideApiKey ?: snapshot.geminiApiKey).trim().take(256)

        _uiState.update {
            it.copy(
                isTestingConnection = true,
                connectionTestResult = strings.testingConnectionLabel,
            )
        }
        viewModelScope.launch {
            try {
                val elapsedMs = aiRepo.testAiConnection(
                    preferredModel = snapshot.model,
                    customApiKey = keyToTest,
                )
                _uiState.update {
                    it.copy(
                        isTestingConnection = false,
                        connectionTestResult = String.format(
                            Locale.getDefault(),
                            strings.connectionSuccessFormat,
                            elapsedMs,
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isTestingConnection = false,
                        connectionTestResult = "${strings.connectionFailedPrefix}${e.localizedMessage ?: "Error"}",
                    )
                }
            }
        }
    }

    fun setDevicePasscode(pin: String): Boolean {
        val clean = pin.trim().filter { it.isDigit() }.take(8)
        val strings = ZemeniI18n.get(_uiState.value.language)
        if (clean.isNotEmpty() && clean.length < 4) {
            _uiState.update { it.copy(snackbarMessage = strings.passcodeInvalidFormatNotice) }
            return false
        }
        _uiState.update {
            it.copy(
                devicePasscode = clean,
                isPasscodeLocked = false,
                snackbarMessage = strings.savedNotice,
            )
        }
        viewModelScope.launch {
            prefsRepo.setDevicePasscode(clean)
        }
        return true
    }

    fun unlockWithPasscode(pin: String): Boolean {
        val strings = ZemeniI18n.get(_uiState.value.language)
        val target = _uiState.value.devicePasscode
        if (target.isBlank() || pin.trim() == target) {
            _uiState.update { it.copy(isPasscodeLocked = false) }
            return true
        }
        _uiState.update { it.copy(snackbarMessage = strings.passcodeWrongNotice) }
        return false
    }

    fun bypassPasscodeViaGoogle() {
        _uiState.update { it.copy(isPasscodeLocked = false) }
    }

    fun activeCaseMeta(): CaseJudicialMeta {
        val s = _uiState.value
        val active = currentActiveCase()
        val stored = s.caseMetaMap[s.activeCaseId]
        if (stored != null) return stored
        val defaultTemplate = if (active?.draftTypeEnum() == DraftType.JUDGMENT) {
            JudicialTemplateType.DIRECT_JUDGMENT
        } else {
            JudicialTemplateType.RULING
        }
        return CaseJudicialMeta(
            fileNumber = active?.title.orEmpty(),
            ethiopianDate = EthiopianCalendarHelper.todayEthiopian().formatted(),
            templateType = defaultTemplate,
            judges = listOf(JudicialTemplates.DEFAULT_JUDGE),
            judgeDirection = "",
        )
    }

    fun updateActiveCaseMeta(updated: CaseJudicialMeta) {
        val caseId = _uiState.value.activeCaseId
        if (caseId.isBlank()) return
        val normalizedJudges = updated.judges.map { it.trim() }.filter { it.isNotEmpty() }
            .ifEmpty { listOf(JudicialTemplates.DEFAULT_JUDGE) }
        val cleanMeta = updated.copy(
            fileNumber = updated.fileNumber.take(120),
            ethiopianDate = updated.ethiopianDate.take(40),
            judges = normalizedJudges,
            judgeDirection = updated.judgeDirection.take(4000),
        )
        _uiState.update { cur ->
            cur.copy(
                caseMetaMap = cur.caseMetaMap + (caseId to cleanMeta),
                selectedDraftType = cleanMeta.templateType.draftType,
            )
        }
        viewModelScope.launch {
            prefsRepo.saveCaseJudicialMeta(caseId, cleanMeta)
            val currentCase = currentActiveCase()
            val newTitle = cleanMeta.fileNumber.trim().takeIf { it.isNotEmpty() && it != currentCase?.title }
            val newCat = cleanMeta.templateType.amharicLabel.takeIf { it != currentCase?.category }
            val newDraftType = cleanMeta.templateType.draftType.takeIf { it != currentCase?.draftTypeEnum() }
            if (newTitle != null || newCat != null || newDraftType != null) {
                firestoreRepo.updateCaseFields(
                    userId = currentUserId,
                    caseId = caseId,
                    title = newTitle,
                    category = newCat,
                    draftType = newDraftType,
                )
            }
        }
    }

    fun onChatInputChange(text: String) {
        _uiState.update { it.copy(chatInput = text) }
    }

    fun onPlaintiffPleadingsChange(text: String) {
        _uiState.update { it.copy(plaintiffPleadingsInput = text) }
    }

    fun onDefendantPleadingsChange(text: String) {
        _uiState.update { it.copy(defendantPleadingsInput = text) }
    }

    fun onWitnessNotesChange(text: String) {
        _uiState.update { it.copy(witnessNotesInput = text) }
    }

    private fun preProcessPendingImagesAsync(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val enhance = _uiState.value.enhanceDocumentScan
        viewModelScope.launch {
            ImageScanProcessor.preProcessImages(appCtx, uris, enhance)
            refreshPreparedPhotoCount()
        }
    }

    private fun refreshPreparedPhotoCount() {
        val s = _uiState.value
        val total = s.plaintiffPendingImages.size +
            s.defendantPendingImages.size +
            s.witnessPendingImages.size +
            s.chatPendingImages.size
        _uiState.update { it.copy(preparedPhotoCount = total) }
    }

    fun toggleEnhanceDocumentScan(enabled: Boolean) {
        _uiState.update { it.copy(enhanceDocumentScan = enabled) }
        val s = _uiState.value
        val allUris = (s.plaintiffPendingImages + s.defendantPendingImages + s.witnessPendingImages + s.chatPendingImages).distinct()
        if (allUris.isNotEmpty()) {
            viewModelScope.launch {
                ImageScanProcessor.preProcessImages(appCtx, allUris, enabled)
                refreshPreparedPhotoCount()
            }
        }
    }

    fun addPlaintiffImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _uiState.update { cur ->
            cur.copy(plaintiffPendingImages = (cur.plaintiffPendingImages + uris).distinct().take(15))
        }
        preProcessPendingImagesAsync(uris)
    }

    fun removePlaintiffImage(index: Int) {
        _uiState.update { cur ->
            val list = cur.plaintiffPendingImages.toMutableList()
            if (index in list.indices) list.removeAt(index)
            cur.copy(plaintiffPendingImages = list)
        }
        refreshPreparedPhotoCount()
    }

    fun addPlaintiffAttachments(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val imgUris = mutableListOf<Uri>()
        val docItems = mutableListOf<AttachedCaseDocument>()
        uris.forEach { uri ->
            if (DocumentImportHelper.isImageAttachment(context, uri)) {
                imgUris.add(uri)
            } else {
                docItems.add(DocumentImportHelper.inspectPickedAttachment(context, uri))
            }
        }
        _uiState.update { cur ->
            cur.copy(
                plaintiffPendingImages = (cur.plaintiffPendingImages + imgUris).distinct().take(15),
                plaintiffPendingDocs = (cur.plaintiffPendingDocs + docItems)
                    .distinctBy { it.uri }
                    .take(10),
            )
        }
        preProcessPendingImagesAsync(imgUris)
    }

    fun removePlaintiffDoc(index: Int) {
        _uiState.update { cur ->
            val list = cur.plaintiffPendingDocs.toMutableList()
            if (index in list.indices) list.removeAt(index)
            cur.copy(plaintiffPendingDocs = list)
        }
    }

    fun addDefendantImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _uiState.update { cur ->
            cur.copy(defendantPendingImages = (cur.defendantPendingImages + uris).distinct().take(15))
        }
        preProcessPendingImagesAsync(uris)
    }

    fun removeDefendantImage(index: Int) {
        _uiState.update { cur ->
            val list = cur.defendantPendingImages.toMutableList()
            if (index in list.indices) list.removeAt(index)
            cur.copy(defendantPendingImages = list)
        }
        refreshPreparedPhotoCount()
    }

    fun addDefendantAttachments(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val imgUris = mutableListOf<Uri>()
        val docItems = mutableListOf<AttachedCaseDocument>()
        uris.forEach { uri ->
            if (DocumentImportHelper.isImageAttachment(context, uri)) {
                imgUris.add(uri)
            } else {
                docItems.add(DocumentImportHelper.inspectPickedAttachment(context, uri))
            }
        }
        _uiState.update { cur ->
            cur.copy(
                defendantPendingImages = (cur.defendantPendingImages + imgUris).distinct().take(15),
                defendantPendingDocs = (cur.defendantPendingDocs + docItems)
                    .distinctBy { it.uri }
                    .take(10),
            )
        }
        preProcessPendingImagesAsync(imgUris)
    }

    fun removeDefendantDoc(index: Int) {
        _uiState.update { cur ->
            val list = cur.defendantPendingDocs.toMutableList()
            if (index in list.indices) list.removeAt(index)
            cur.copy(defendantPendingDocs = list)
        }
    }

    fun addWitnessImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _uiState.update { cur ->
            cur.copy(witnessPendingImages = (cur.witnessPendingImages + uris).distinct().take(15))
        }
        preProcessPendingImagesAsync(uris)
    }

    fun removeWitnessImage(index: Int) {
        _uiState.update { cur ->
            val list = cur.witnessPendingImages.toMutableList()
            if (index in list.indices) list.removeAt(index)
            cur.copy(witnessPendingImages = list)
        }
        refreshPreparedPhotoCount()
    }

    fun addWitnessAttachments(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val imgUris = mutableListOf<Uri>()
        val docItems = mutableListOf<AttachedCaseDocument>()
        uris.forEach { uri ->
            if (DocumentImportHelper.isImageAttachment(context, uri)) {
                imgUris.add(uri)
            } else {
                docItems.add(DocumentImportHelper.inspectPickedAttachment(context, uri))
            }
        }
        _uiState.update { cur ->
            cur.copy(
                witnessPendingImages = (cur.witnessPendingImages + imgUris).distinct().take(15),
                witnessPendingDocs = (cur.witnessPendingDocs + docItems)
                    .distinctBy { it.uri }
                    .take(10),
            )
        }
        preProcessPendingImagesAsync(imgUris)
    }

    fun removeWitnessDoc(index: Int) {
        _uiState.update { cur ->
            val list = cur.witnessPendingDocs.toMutableList()
            if (index in list.indices) list.removeAt(index)
            cur.copy(witnessPendingDocs = list)
        }
    }

    fun prefillChatPrompt(prompt: String) {
        _uiState.update {
            it.copy(
                chatInput = prompt,
                selectedTab = ZemeniTab.CHAT,
            )
        }
    }

    fun setVoiceDictationTarget(target: VoiceDictationTarget) {
        _uiState.update { it.copy(voiceDictationTarget = target) }
    }

    fun appendVoiceDictation(transcript: String) {
        val clean = transcript.trim()
        if (clean.isEmpty()) return
        val snapshot = _uiState.value
        if (snapshot.selectedTab == ZemeniTab.CHAT) {
            _uiState.update { cur ->
                val updated = if (cur.chatInput.isBlank()) clean else "${cur.chatInput.trimEnd()} $clean"
                cur.copy(chatInput = updated)
            }
            return
        }

        when (snapshot.voiceDictationTarget) {
            VoiceDictationTarget.JUDGE_DIRECTION -> {
                val meta = activeCaseMeta()
                val updatedDir = if (meta.judgeDirection.isBlank()) clean else "${meta.judgeDirection.trimEnd()} $clean"
                updateActiveCaseMeta(meta.copy(judgeDirection = updatedDir))
            }
            VoiceDictationTarget.PLAINTIFF_NOTES -> {
                _uiState.update { cur ->
                    val updated = if (cur.plaintiffPleadingsInput.isBlank()) clean else "${cur.plaintiffPleadingsInput.trimEnd()} $clean"
                    cur.copy(plaintiffPleadingsInput = updated)
                }
            }
            VoiceDictationTarget.DEFENDANT_NOTES -> {
                _uiState.update { cur ->
                    val updated = if (cur.defendantPleadingsInput.isBlank()) clean else "${cur.defendantPleadingsInput.trimEnd()} $clean"
                    cur.copy(defendantPleadingsInput = updated)
                }
            }
        }
    }

    fun transcribeAudioUri(context: Context, uri: Uri) {
        val snapshot = _uiState.value
        if (snapshot.isTranscribingAudio) return
        val strings = ZemeniI18n.get(snapshot.language)

        _uiState.update {
            it.copy(
                isTranscribingAudio = true,
                snackbarMessage = strings.transcribingAudioNotice,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            try {
                val (bytes, mime) = withContext(Dispatchers.IO) {
                    val mimeType = context.contentResolver.getType(uri) ?: "audio/mpeg"
                    val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.readBytes()
                    } ?: error("Unable to read audio file.")
                    if (raw.size > 12 * 1024 * 1024) {
                        error("Audio file exceeds 12 MB limit.")
                    }
                    raw to mimeType
                }

                val transcript = aiRepo.transcribeAudioFile(
                    preferredModel = snapshot.model,
                    language = snapshot.language,
                    audioBytes = bytes,
                    mimeType = mime,
                    customApiKey = snapshot.geminiApiKey,
                ).trim()

                if (transcript.isNotBlank()) {
                    appendVoiceDictation(transcript)
                    _uiState.update { it.copy(snackbarMessage = strings.savedNotice) }
                } else {
                    _uiState.update { it.copy(errorMessage = "Audio transcription returned empty text.") }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Audio transcription timed out", e)
                _uiState.update { it.copy(errorMessage = strings.timeoutErrorNotice) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audio transcription failed", e)
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Audio transcription failed.") }
            } finally {
                _uiState.update { it.copy(isTranscribingAudio = false) }
            }
        }
    }

    fun addChatImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _uiState.update { cur ->
            cur.copy(chatPendingImages = (cur.chatPendingImages + uris).distinct().take(10))
        }
        preProcessPendingImagesAsync(uris)
    }

    fun removeChatImage(index: Int) {
        _uiState.update { cur ->
            val list = cur.chatPendingImages.toMutableList()
            if (index in list.indices) list.removeAt(index)
            cur.copy(chatPendingImages = list)
        }
        refreshPreparedPhotoCount()
    }

    fun addSummaryImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _uiState.update { cur ->
            cur.copy(summaryPendingImages = (cur.summaryPendingImages + uris).distinct().take(10))
        }
        preProcessPendingImagesAsync(uris)
    }

    fun removeSummaryImage(index: Int) {
        _uiState.update { cur ->
            val list = cur.summaryPendingImages.toMutableList()
            if (index in list.indices) list.removeAt(index)
            cur.copy(summaryPendingImages = list)
        }
    }

    fun onRawPleadingsChange(text: String) {
        _uiState.update { it.copy(rawPleadingsInput = text) }
    }

    fun onSummaryDraftChange(text: String) {
        _uiState.update { it.copy(summaryDraft = text) }
    }

    fun onDraftEditorChange(text: String) {
        _uiState.update { it.copy(draftEditorText = text) }
    }

    fun onDraftTypeChange(type: DraftType) {
        _uiState.update { it.copy(selectedDraftType = type) }
        val caseId = _uiState.value.activeCaseId
        if (caseId.isNotBlank()) {
            viewModelScope.launch {
                firestoreRepo.updateCaseFields(currentUserId, caseId, draftType = type)
            }
        }
    }

    fun onDraftGradeChange(grade: DraftGrade) {
        val strings = ZemeniI18n.get(_uiState.value.language)
        _uiState.update { it.copy(selectedDraftGrade = grade) }
        val caseId = _uiState.value.activeCaseId
        if (caseId.isNotBlank()) {
            viewModelScope.launch {
                firestoreRepo.updateCaseFields(
                    userId = currentUserId,
                    caseId = caseId,
                    draftGrade = grade,
                ).onSuccess {
                    _uiState.update { it.copy(snackbarMessage = strings.savedNotice) }
                }.onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage) }
                }
            }
        }
    }

    fun toggleCaseArchived(caseId: String, archived: Boolean) {
        val strings = ZemeniI18n.get(_uiState.value.language)
        viewModelScope.launch {
            firestoreRepo.updateCaseFields(
                userId = currentUserId,
                caseId = caseId,
                archived = archived,
            ).onSuccess {
                _uiState.update { it.copy(snackbarMessage = strings.savedNotice) }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
        }
    }

    fun saveExcellentDraftToArchives() {
        val snapshot = _uiState.value
        val strings = ZemeniI18n.get(snapshot.language)
        val draftText = snapshot.draftEditorText.trim()
        if (draftText.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = strings.needDraftFirstNotice) }
            return
        }
        val caseId = snapshot.activeCaseId
        if (caseId.isBlank()) return

        _uiState.update { it.copy(selectedDraftGrade = DraftGrade.EXCELLENT) }

        val meta = activeCaseMeta()
        val active = currentActiveCase()
        val archiveTitlePrefix = meta.fileNumber.trim().ifEmpty {
            active?.title?.trim().orEmpty().ifEmpty { strings.defaultCaseTitle }
        }
        val archiveName = "$archiveTitlePrefix — ${meta.templateType.amharicLabel}"
        val caseType = meta.templateType.amharicLabel.ifBlank {
            active?.category?.ifBlank { strings.defaultCaseCategory } ?: strings.defaultCaseCategory
        }

        viewModelScope.launch {
            val caseUpdate = firestoreRepo.updateCaseFields(
                userId = currentUserId,
                caseId = caseId,
                draft = draftText,
                draftType = meta.templateType.draftType,
                draftGrade = DraftGrade.EXCELLENT,
                archived = true,
            )
            if (caseUpdate.isFailure) {
                _uiState.update {
                    it.copy(errorMessage = caseUpdate.exceptionOrNull()?.localizedMessage)
                }
                return@launch
            }

            val existingArchiveDoc = (styleDocsState.value as? StreamLoadState.Success)
                ?.data
                ?.firstOrNull { it.sourceKind == "ARCHIVED_CASE" && it.name == archiveName }

            val archiveResult = if (existingArchiveDoc != null) {
                firestoreRepo.updateStyleDoc(
                    userId = currentUserId,
                    docId = existingArchiveDoc.id,
                    content = draftText,
                    caseType = caseType,
                    styleReference = true,
                )
            } else {
                firestoreRepo.addStyleDoc(
                    userId = currentUserId,
                    name = archiveName,
                    content = draftText,
                    caseType = caseType,
                    styleReference = true,
                    sourceKind = "ARCHIVED_CASE",
                )
            }

            archiveResult.onSuccess {
                _uiState.update { it.copy(snackbarMessage = strings.savedToArchivesSuccessNotice) }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
        }
    }

    fun onRefineInputChange(text: String) {
        _uiState.update { it.copy(refineInput = text) }
    }

    fun onArchiveSearchChange(query: String) {
        _uiState.update { it.copy(archiveSearchQuery = query) }
    }

    fun onArchiveCaseTypeFilterChange(caseType: String?) {
        _uiState.update { it.copy(archiveCaseTypeFilter = caseType) }
    }

    fun onStyleGuideChange(text: String) {
        _uiState.update { it.copy(styleGuideText = text) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, snackbarMessage = null) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun showNotice(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun createNewCase(title: String, category: String) {
        viewModelScope.launch {
            val strings = ZemeniI18n.get(_uiState.value.language)
            val cleanTitle = title.trim().ifEmpty { strings.defaultCaseTitle }
            val cleanCategory = category.trim().ifEmpty { strings.defaultCaseCategory }
            val result = firestoreRepo.createCase(
                userId = currentUserId,
                title = cleanTitle,
                category = cleanCategory,
            )
            result.onSuccess { newId ->
                firestoreRepo.addMessage(
                    userId = currentUserId,
                    caseId = newId,
                    role = MessageRole.BOT,
                    text = strings.welcomeMessage,
                )
                selectCase(newId)
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
        }
    }

    fun deleteCase(caseId: String) {
        viewModelScope.launch {
            val result = firestoreRepo.deleteCase(currentUserId, caseId)
            result.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
        }
    }

    private fun currentActiveCase(): LegalCase? {
        val list = (casesState.value as? StreamLoadState.Success)?.data.orEmpty()
        return list.firstOrNull { it.id == _uiState.value.activeCaseId } ?: list.firstOrNull()
    }

    fun currentWorkspaceSyncInfo(): WorkspaceChatSyncInfo {
        val s = _uiState.value
        val active = currentActiveCase()
        val meta = activeCaseMeta()
        val docket = meta.fileNumber.trim()
            .ifEmpty { active?.title?.trim().orEmpty() }
            .ifEmpty { ZemeniI18n.get(s.language).noCaseSelected }
        val photos = s.plaintiffPendingImages.size + s.defendantPendingImages.size + s.witnessPendingImages.size
        val docs = s.plaintiffPendingDocs.size + s.defendantPendingDocs.size + s.witnessPendingDocs.size
        val hasNotes = s.plaintiffPleadingsInput.isNotBlank() ||
            s.defendantPleadingsInput.isNotBlank() ||
            s.witnessNotesInput.isNotBlank() ||
            s.summaryDraft.isNotBlank() ||
            meta.judgeDirection.isNotBlank()
        return WorkspaceChatSyncInfo(
            docketLabel = docket,
            photoCount = photos,
            docCount = docs,
            hasNotesOrSummary = hasNotes,
            hasDraft = s.draftEditorText.isNotBlank(),
        )
    }

    fun sendChatMessage(context: Context, overridePrompt: String? = null) {
        val snapshot = _uiState.value
        if (snapshot.isGenerating) return
        val strings = ZemeniI18n.get(snapshot.language)
        val prompt = (overridePrompt ?: snapshot.chatInput).trim()
        val imageUris = if (overridePrompt == null) snapshot.chatPendingImages else emptyList()
        if (prompt.isEmpty() && imageUris.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = strings.needInputWarning) }
            return
        }

        val caseId = snapshot.activeCaseId
        if (caseId.isBlank()) return

        if (overridePrompt == null) {
            _uiState.update { it.copy(chatInput = "", chatPendingImages = emptyList()) }
        }

        val activeCaseSnapshot = currentActiveCase()
        val activeMetaSnapshot = activeCaseMeta()
        val pUris = snapshot.plaintiffPendingImages
        val pDocs = snapshot.plaintiffPendingDocs
        val dUris = snapshot.defendantPendingImages
        val dDocs = snapshot.defendantPendingDocs
        val wUris = snapshot.witnessPendingImages
        val wDocs = snapshot.witnessPendingDocs

        viewModelScope.launch {
            val displayUserText = prompt.ifBlank { "[${imageUris.size} photo(s)]" }
            val historyBefore = (messagesState.value as? StreamLoadState.Success)?.data.orEmpty()

            firestoreRepo.addMessage(
                userId = currentUserId,
                caseId = caseId,
                role = MessageRole.USER,
                text = displayUserText,
                attachmentCount = imageUris.size,
            ).onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }

            _uiState.update {
                it.copy(
                    isGenerating = true,
                    generatingTarget = ZemeniTab.CHAT,
                    streamingChatText = "",
                    errorMessage = null,
                )
            }

            val chatBitmaps = mutableListOf<android.graphics.Bitmap>()
            val plaintiffBitmaps = mutableListOf<android.graphics.Bitmap>()
            val defendantBitmaps = mutableListOf<android.graphics.Bitmap>()
            val witnessBitmaps = mutableListOf<android.graphics.Bitmap>()
            try {
                if (imageUris.isNotEmpty()) {
                    chatBitmaps.addAll(
                        ImageScanProcessor.loadPreparedOrDecode(
                            context = context,
                            uris = imageUris,
                            enhanceScan = snapshot.enhanceDocumentScan,
                        )
                    )
                }
                val extractedP = gatherSectionInputs(
                    context = context,
                    imageUris = pUris,
                    docItems = pDocs,
                    targetBitmaps = plaintiffBitmaps,
                    maxPdfPagesPerDoc = 3,
                )
                val extractedD = gatherSectionInputs(
                    context = context,
                    imageUris = dUris,
                    docItems = dDocs,
                    targetBitmaps = defendantBitmaps,
                    maxPdfPagesPerDoc = 3,
                )
                val extractedW = gatherSectionInputs(
                    context = context,
                    imageUris = wUris,
                    docItems = wDocs,
                    targetBitmaps = witnessBitmaps,
                    maxPdfPagesPerDoc = 3,
                )

                val workspaceContextText = buildString {
                    appendLine("Docket / Case No: ${activeMetaSnapshot.fileNumber.ifBlank { activeCaseSnapshot?.title.orEmpty() }}")
                    appendLine("Date (E.C.): ${activeMetaSnapshot.ethiopianDate} | Template: ${activeMetaSnapshot.templateType.amharicLabel}")
                    appendLine("Judges: ${activeMetaSnapshot.judges.joinToString("፣ ")}")
                    if (activeMetaSnapshot.judgeDirection.isNotBlank()) {
                        appendLine("Judge Direction / Notes: ${activeMetaSnapshot.judgeDirection.take(3000)}")
                    }
                    if (snapshot.plaintiffPleadingsInput.isNotBlank() || extractedP.isNotBlank()) {
                        appendLine("--- Plaintiff / Appellant Pleadings & Docs ---")
                        if (snapshot.plaintiffPleadingsInput.isNotBlank()) appendLine(snapshot.plaintiffPleadingsInput.take(5000))
                        if (extractedP.isNotBlank()) appendLine(extractedP.take(5000))
                    }
                    if (snapshot.defendantPleadingsInput.isNotBlank() || extractedD.isNotBlank()) {
                        appendLine("--- Defendant / Respondent Pleadings & Docs ---")
                        if (snapshot.defendantPleadingsInput.isNotBlank()) appendLine(snapshot.defendantPleadingsInput.take(5000))
                        if (extractedD.isNotBlank()) appendLine(extractedD.take(5000))
                    }
                    if (snapshot.witnessNotesInput.isNotBlank() || extractedW.isNotBlank()) {
                        appendLine("--- Witness Statements & Court Exhibits ---")
                        if (snapshot.witnessNotesInput.isNotBlank()) appendLine(snapshot.witnessNotesInput.take(4000))
                        if (extractedW.isNotBlank()) appendLine(extractedW.take(4000))
                    }
                    if (snapshot.summaryDraft.isNotBlank()) {
                        appendLine("--- Workspace Case Summary ---")
                        appendLine(snapshot.summaryDraft.take(4000))
                    }
                    if (snapshot.draftEditorText.isNotBlank()) {
                        appendLine("--- Current Workspace Decision / Ruling Draft ---")
                        appendLine(snapshot.draftEditorText.take(7000))
                    }
                    appendLine("Attached Photo Counts -> Plaintiff: ${plaintiffBitmaps.size}, Defendant: ${defendantBitmaps.size}, Witness/Court: ${witnessBitmaps.size}, Chat: ${chatBitmaps.size}")
                }.trim()

                val workspaceLabeledImages = listOf(
                    Triple("=== (A) WORKSPACE PLAINTIFF CLAIM PHOTOS & PDF PAGES ===", "WorkspacePlaintiff", plaintiffBitmaps),
                    Triple("=== (B) WORKSPACE DEFENDANT DEFENSE PHOTOS & PDF PAGES ===", "WorkspaceDefendant", defendantBitmaps),
                    Triple("=== (C) WORKSPACE WITNESS & COURT EXHIBITS ===", "WorkspaceWitness", witnessBitmaps),
                )

                val reply = aiRepo.streamChatTurn(
                    preferredModel = snapshot.model,
                    language = snapshot.language,
                    courtName = snapshot.courtName,
                    activeCase = activeCaseSnapshot,
                    activeCaseMeta = activeMetaSnapshot,
                    styleGuide = snapshot.styleGuideText,
                    styleRefs = allArchiveDocs(),
                    archiveCases = allArchiveCases(excludeCaseId = caseId),
                    workspaceContextText = workspaceContextText,
                    workspaceLabeledImages = workspaceLabeledImages,
                    historyMessages = historyBefore,
                    userPrompt = prompt,
                    chatBitmaps = chatBitmaps,
                    customApiKey = snapshot.geminiApiKey,
                ) { partial ->
                    val now = System.currentTimeMillis()
                    if (now - lastChatStreamUiPushMs >= 65L) {
                        lastChatStreamUiPushMs = now
                        _uiState.update { it.copy(streamingChatText = partial) }
                    }
                }
                _uiState.update { it.copy(streamingChatText = reply) }

                if (reply.isNotBlank()) {
                    firestoreRepo.addMessage(
                        userId = currentUserId,
                        caseId = caseId,
                        role = MessageRole.BOT,
                        text = reply,
                    ).onFailure { err ->
                        _uiState.update { it.copy(errorMessage = err.localizedMessage) }
                    }
                } else {
                    _uiState.update { it.copy(errorMessage = "Model returned an empty response.") }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _uiState.update { it.copy(errorMessage = strings.timeoutErrorNotice) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "AI request failed.") }
            } finally {
                chatBitmaps.forEach { if (!it.isRecycled) it.recycle() }
                plaintiffBitmaps.forEach { if (!it.isRecycled) it.recycle() }
                defendantBitmaps.forEach { if (!it.isRecycled) it.recycle() }
                witnessBitmaps.forEach { if (!it.isRecycled) it.recycle() }
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        generatingTarget = null,
                        streamingChatText = null,
                    )
                }
            }
        }
    }

    fun sendTextToSummary(text: String) {
        val caseId = _uiState.value.activeCaseId
        val strings = ZemeniI18n.get(_uiState.value.language)
        val combined = if (_uiState.value.summaryDraft.isBlank()) text else "${_uiState.value.summaryDraft}\n\n$text"
        _uiState.update {
            it.copy(
                summaryDraft = combined,
                selectedTab = ZemeniTab.WORKSPACE,
                snackbarMessage = strings.savedNotice,
            )
        }
        if (caseId.isNotBlank()) {
            viewModelScope.launch {
                firestoreRepo.updateCaseFields(currentUserId, caseId, summary = combined)
            }
        }
    }

    fun sendTextToDraft(text: String) {
        val caseId = _uiState.value.activeCaseId
        val strings = ZemeniI18n.get(_uiState.value.language)
        val combined = if (_uiState.value.draftEditorText.isBlank()) text else "${_uiState.value.draftEditorText}\n\n$text"
        _uiState.update {
            it.copy(
                draftEditorText = combined,
                selectedTab = ZemeniTab.WORKSPACE,
                snackbarMessage = strings.savedNotice,
            )
        }
        if (caseId.isNotBlank()) {
            viewModelScope.launch {
                firestoreRepo.updateCaseFields(currentUserId, caseId, draft = combined)
            }
        }
    }

    private suspend fun gatherSectionInputs(
        context: Context,
        imageUris: List<Uri>,
        docItems: List<AttachedCaseDocument>,
        targetBitmaps: MutableList<android.graphics.Bitmap>,
        maxPdfPagesPerDoc: Int = 6,
    ): String {
        if (imageUris.isNotEmpty()) {
            targetBitmaps.addAll(
                ImageScanProcessor.loadPreparedOrDecode(
                    context = context,
                    uris = imageUris,
                    enhanceScan = _uiState.value.enhanceDocumentScan,
                )
            )
        }
        if (docItems.isEmpty()) return ""
        val extracted = DocumentImportHelper.extractDocuments(
            context = context,
            uris = docItems.map { it.uri },
            maxPdfPagesPerDoc = maxPdfPagesPerDoc,
        )
        val textBuilder = StringBuilder()
        extracted.forEach { item ->
            when (item) {
                is ExtractedDocumentInput.PlainText -> {
                    textBuilder.appendLine("--- ${item.fileName} ---")
                    textBuilder.appendLine(item.text)
                    textBuilder.appendLine()
                }
                is ExtractedDocumentInput.PdfPages -> {
                    targetBitmaps.addAll(item.pageBitmaps)
                }
            }
        }
        return textBuilder.toString().trim()
    }

    fun assessCaseReadiness(context: Context) {
        val snapshot = _uiState.value
        if (snapshot.isAssessingReadiness || snapshot.isGenerating) return
        val strings = ZemeniI18n.get(snapshot.language)
        val meta = activeCaseMeta()
        val hasInput = snapshot.plaintiffPendingImages.isNotEmpty() ||
            snapshot.plaintiffPendingDocs.isNotEmpty() ||
            snapshot.defendantPendingImages.isNotEmpty() ||
            snapshot.defendantPendingDocs.isNotEmpty() ||
            snapshot.witnessPendingImages.isNotEmpty() ||
            snapshot.witnessPendingDocs.isNotEmpty() ||
            snapshot.plaintiffPleadingsInput.isNotBlank() ||
            snapshot.defendantPleadingsInput.isNotBlank() ||
            snapshot.witnessNotesInput.isNotBlank() ||
            meta.fileNumber.isNotBlank() ||
            meta.judgeDirection.isNotBlank()
        if (!hasInput) {
            _uiState.update { it.copy(snackbarMessage = strings.needInputWarning) }
            return
        }

        _uiState.update {
            it.copy(
                isAssessingReadiness = true,
                snackbarMessage = strings.readinessAssessingNotice,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            val plaintiffBitmaps = mutableListOf<android.graphics.Bitmap>()
            val defendantBitmaps = mutableListOf<android.graphics.Bitmap>()
            val witnessBitmaps = mutableListOf<android.graphics.Bitmap>()
            try {
                val extractedP = gatherSectionInputs(
                    context = context,
                    imageUris = snapshot.plaintiffPendingImages,
                    docItems = snapshot.plaintiffPendingDocs,
                    targetBitmaps = plaintiffBitmaps,
                    maxPdfPagesPerDoc = 3,
                )
                val extractedD = gatherSectionInputs(
                    context = context,
                    imageUris = snapshot.defendantPendingImages,
                    docItems = snapshot.defendantPendingDocs,
                    targetBitmaps = defendantBitmaps,
                    maxPdfPagesPerDoc = 3,
                )
                val extractedW = gatherSectionInputs(
                    context = context,
                    imageUris = snapshot.witnessPendingImages,
                    docItems = snapshot.witnessPendingDocs,
                    targetBitmaps = witnessBitmaps,
                    maxPdfPagesPerDoc = 3,
                )

                val assessment = aiRepo.assessCaseReadiness(
                    preferredModel = snapshot.model,
                    language = snapshot.language,
                    courtName = snapshot.courtName,
                    activeCase = currentActiveCase(),
                    meta = meta,
                    plaintiffText = snapshot.plaintiffPleadingsInput,
                    defendantText = snapshot.defendantPleadingsInput,
                    witnessNotesText = snapshot.witnessNotesInput,
                    extractedPlaintiffDocText = extractedP,
                    extractedDefendantDocText = extractedD,
                    extractedWitnessDocText = extractedW,
                    plaintiffBitmaps = plaintiffBitmaps,
                    defendantBitmaps = defendantBitmaps,
                    witnessBitmaps = witnessBitmaps,
                    customApiKey = snapshot.geminiApiKey,
                )
                _uiState.update { it.copy(caseReadiness = assessment) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Case readiness assessment timed out", e)
                _uiState.update { it.copy(errorMessage = strings.timeoutErrorNotice) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Case readiness assessment failed", e)
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Case readiness check failed.") }
            } finally {
                plaintiffBitmaps.forEach { if (!it.isRecycled) it.recycle() }
                defendantBitmaps.forEach { if (!it.isRecycled) it.recycle() }
                witnessBitmaps.forEach { if (!it.isRecycled) it.recycle() }
                _uiState.update { it.copy(isAssessingReadiness = false) }
            }
        }
    }

    fun prepareDirectDecision(context: Context) {
        val snapshot = _uiState.value
        if (snapshot.isGenerating) return
        val strings = ZemeniI18n.get(snapshot.language)
        val hasInput = snapshot.plaintiffPendingImages.isNotEmpty() ||
            snapshot.plaintiffPendingDocs.isNotEmpty() ||
            snapshot.defendantPendingImages.isNotEmpty() ||
            snapshot.defendantPendingDocs.isNotEmpty() ||
            snapshot.witnessPendingImages.isNotEmpty() ||
            snapshot.witnessPendingDocs.isNotEmpty() ||
            snapshot.plaintiffPleadingsInput.isNotBlank() ||
            snapshot.defendantPleadingsInput.isNotBlank() ||
            snapshot.witnessNotesInput.isNotBlank() ||
            snapshot.summaryDraft.isNotBlank()
        if (!hasInput) {
            _uiState.update { it.copy(snackbarMessage = strings.needInputWarning) }
            return
        }
        val caseId = snapshot.activeCaseId
        if (caseId.isBlank()) return

        val meta = activeCaseMeta()
        val pUris = snapshot.plaintiffPendingImages
        val pDocs = snapshot.plaintiffPendingDocs
        val dUris = snapshot.defendantPendingImages
        val dDocs = snapshot.defendantPendingDocs
        val wUris = snapshot.witnessPendingImages
        val wDocs = snapshot.witnessPendingDocs

        _uiState.update {
            it.copy(
                isGenerating = true,
                isDirectDecisionGenerating = true,
                generatingTarget = ZemeniTab.WORKSPACE,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            val plaintiffBitmaps = mutableListOf<android.graphics.Bitmap>()
            val defendantBitmaps = mutableListOf<android.graphics.Bitmap>()
            val witnessBitmaps = mutableListOf<android.graphics.Bitmap>()
            try {
                val extractedPlaintiffDocText = gatherSectionInputs(context, pUris, pDocs, plaintiffBitmaps)
                val extractedDefendantDocText = gatherSectionInputs(context, dUris, dDocs, defendantBitmaps)
                val extractedWitnessDocText = gatherSectionInputs(context, wUris, wDocs, witnessBitmaps)

                val recentMsgs = (messagesState.value as? StreamLoadState.Success)?.data.orEmpty()
                val directDraft = aiRepo.generateDirectJudicialDecision(
                    preferredModel = snapshot.model,
                    language = snapshot.language,
                    courtName = snapshot.courtName,
                    activeCase = currentActiveCase(),
                    meta = meta,
                    styleGuide = snapshot.styleGuideText,
                    styleRefs = allArchiveDocs(),
                    excellentCases = allArchiveCases(excludeCaseId = caseId),
                    plaintiffText = snapshot.plaintiffPleadingsInput,
                    defendantText = snapshot.defendantPleadingsInput,
                    witnessNotesText = snapshot.witnessNotesInput,
                    extractedPlaintiffDocText = extractedPlaintiffDocText,
                    extractedDefendantDocText = extractedDefendantDocText,
                    extractedWitnessDocText = extractedWitnessDocText,
                    plaintiffBitmaps = plaintiffBitmaps,
                    defendantBitmaps = defendantBitmaps,
                    witnessBitmaps = witnessBitmaps,
                    existingSummary = snapshot.summaryDraft,
                    recentMessages = recentMsgs,
                    customApiKey = snapshot.geminiApiKey,
                ) { partial ->
                    val now = System.currentTimeMillis()
                    if (now - lastDraftStreamUiPushMs >= 65L) {
                        lastDraftStreamUiPushMs = now
                        _uiState.update { it.copy(draftEditorText = partial) }
                    }
                }

                if (directDraft.isNotBlank()) {
                    recordDraftHistory(caseId, "AI Direct Draft", directDraft)
                    _uiState.update {
                        it.copy(
                            draftEditorText = directDraft,
                            selectedDraftType = meta.templateType.draftType,
                            snackbarMessage = strings.savedNotice,
                            draftHistoryRevision = it.draftHistoryRevision + 1,
                            canUndoDraft = historyFor(caseId).canUndo(),
                            canRedoDraft = historyFor(caseId).canRedo(),
                        )
                    }
                    firestoreRepo.updateCaseFields(
                        userId = currentUserId,
                        caseId = caseId,
                        draft = directDraft,
                        draftType = meta.templateType.draftType,
                    )
                    val docketLabel = meta.fileNumber.ifBlank { currentActiveCase()?.title.orEmpty() }
                    ZemeniNotificationHelper.notifyDraftReady(
                        context = context.applicationContext,
                        title = strings.notificationDecisionReadyTitle,
                        body = String.format(
                            Locale.getDefault(),
                            strings.notificationDecisionReadyBodyFormat,
                            docketLabel.ifBlank { meta.templateType.amharicLabel },
                        ),
                    )
                } else {
                    _uiState.update { it.copy(errorMessage = "Model returned an empty decision draft.") }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Direct decision generation timed out", e)
                _uiState.update { it.copy(errorMessage = strings.timeoutErrorNotice) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Direct decision generation failed", e)
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Decision preparation failed.") }
            } finally {
                plaintiffBitmaps.forEach { if (!it.isRecycled) it.recycle() }
                defendantBitmaps.forEach { if (!it.isRecycled) it.recycle() }
                witnessBitmaps.forEach { if (!it.isRecycled) it.recycle() }
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        isDirectDecisionGenerating = false,
                        generatingTarget = null,
                    )
                }
            }
        }
    }

    fun saveSummary() {
        val caseId = _uiState.value.activeCaseId
        val strings = ZemeniI18n.get(_uiState.value.language)
        if (caseId.isBlank()) return
        viewModelScope.launch {
            firestoreRepo.updateCaseFields(
                userId = currentUserId,
                caseId = caseId,
                summary = _uiState.value.summaryDraft,
            ).onSuccess {
                _uiState.update { it.copy(snackbarMessage = strings.savedNotice) }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
        }
    }

    fun summarizeWithAi(context: Context) {
        val snapshot = _uiState.value
        if (snapshot.isGenerating) return
        val strings = ZemeniI18n.get(snapshot.language)
        if (snapshot.rawPleadingsInput.isBlank() && snapshot.summaryPendingImages.isEmpty() && snapshot.summaryDraft.isBlank()) {
            _uiState.update { it.copy(snackbarMessage = strings.needInputWarning) }
            return
        }
        val caseId = snapshot.activeCaseId
        if (caseId.isBlank()) return

        val imagesToProcess = snapshot.summaryPendingImages
        _uiState.update {
            it.copy(
                isGenerating = true,
                generatingTarget = ZemeniTab.WORKSPACE,
                summaryPendingImages = emptyList(),
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            val bitmaps = mutableListOf<android.graphics.Bitmap>()
            try {
                if (imagesToProcess.isNotEmpty()) {
                    bitmaps.addAll(
                        ImageScanProcessor.loadPreparedOrDecode(
                            context = context,
                            uris = imagesToProcess,
                            enhanceScan = snapshot.enhanceDocumentScan,
                        )
                    )
                }
                val resultText = aiRepo.streamCaseSummary(
                    preferredModel = snapshot.model,
                    language = snapshot.language,
                    courtName = snapshot.courtName,
                    activeCase = currentActiveCase(),
                    styleGuide = snapshot.styleGuideText,
                    styleRefs = allArchiveDocs(),
                    archiveCases = allArchiveCases(excludeCaseId = caseId),
                    rawPleadings = snapshot.rawPleadingsInput,
                    existingSummary = snapshot.summaryDraft,
                    bitmaps = bitmaps,
                    customApiKey = snapshot.geminiApiKey,
                ) { partial ->
                    _uiState.update { it.copy(summaryDraft = partial) }
                }
                if (resultText.isNotBlank()) {
                    _uiState.update { it.copy(summaryDraft = resultText) }
                    firestoreRepo.updateCaseFields(currentUserId, caseId, summary = resultText)
                } else {
                    _uiState.update { it.copy(errorMessage = "Model returned an empty summary.") }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Summary timed out", e)
                _uiState.update { it.copy(errorMessage = strings.timeoutErrorNotice) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Summary failed", e)
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Summarization failed.") }
            } finally {
                bitmaps.forEach { if (!it.isRecycled) it.recycle() }
                _uiState.update { it.copy(isGenerating = false, generatingTarget = null) }
            }
        }
    }

    fun saveDraft() {
        val caseId = _uiState.value.activeCaseId
        val strings = ZemeniI18n.get(_uiState.value.language)
        if (caseId.isBlank()) return
        val draftText = _uiState.value.draftEditorText
        recordDraftHistory(caseId, "Manual Save", draftText)
        _uiState.update {
            it.copy(
                draftHistoryRevision = it.draftHistoryRevision + 1,
                canUndoDraft = historyFor(caseId).canUndo(),
                canRedoDraft = historyFor(caseId).canRedo(),
            )
        }
        viewModelScope.launch {
            firestoreRepo.updateCaseFields(
                userId = currentUserId,
                caseId = caseId,
                draft = draftText,
                draftType = _uiState.value.selectedDraftType,
            ).onSuccess {
                _uiState.update { it.copy(snackbarMessage = strings.savedNotice) }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
        }
    }

    private fun historyFor(caseId: String): DraftHistoryStack =
        draftHistories.getOrPut(caseId) { DraftHistoryStack(maxEntries = 15) }

    private fun recordDraftHistory(caseId: String, label: String, text: String) {
        if (caseId.isBlank()) return
        historyFor(caseId).push(label = label, text = text)
    }

    fun activeDraftHistory(): List<DraftVersionEntry> {
        val caseId = _uiState.value.activeCaseId
        return if (caseId.isBlank()) emptyList() else historyFor(caseId).snapshot()
    }

    fun activeDraftHistoryIndex(): Int {
        val caseId = _uiState.value.activeCaseId
        return if (caseId.isBlank()) -1 else historyFor(caseId).currentIndex()
    }

    fun undoDraft() {
        val caseId = _uiState.value.activeCaseId
        if (caseId.isBlank()) return
        val stack = historyFor(caseId)
        val entry = stack.undo() ?: return
        _uiState.update {
            it.copy(
                draftEditorText = entry.text,
                draftHistoryRevision = it.draftHistoryRevision + 1,
                canUndoDraft = stack.canUndo(),
                canRedoDraft = stack.canRedo(),
            )
        }
    }

    fun redoDraft() {
        val caseId = _uiState.value.activeCaseId
        if (caseId.isBlank()) return
        val stack = historyFor(caseId)
        val entry = stack.redo() ?: return
        _uiState.update {
            it.copy(
                draftEditorText = entry.text,
                draftHistoryRevision = it.draftHistoryRevision + 1,
                canUndoDraft = stack.canUndo(),
                canRedoDraft = stack.canRedo(),
            )
        }
    }

    fun restoreDraftVersion(index: Int) {
        val caseId = _uiState.value.activeCaseId
        val strings = ZemeniI18n.get(_uiState.value.language)
        if (caseId.isBlank()) return
        val stack = historyFor(caseId)
        val entry = stack.jumpTo(index) ?: return
        _uiState.update {
            it.copy(
                draftEditorText = entry.text,
                draftHistoryRevision = it.draftHistoryRevision + 1,
                canUndoDraft = stack.canUndo(),
                canRedoDraft = stack.canRedo(),
                snackbarMessage = strings.historyRestoredNotice,
            )
        }
    }

    fun insertSnippetIntoDraft(snippet: String) {
        val caseId = _uiState.value.activeCaseId
        val strings = ZemeniI18n.get(_uiState.value.language)
        val current = _uiState.value.draftEditorText
        if (caseId.isNotBlank() && current.isNotBlank()) {
            recordDraftHistory(caseId, "Before Citation", current)
        }
        val merged = if (current.isBlank()) snippet else "$current\n\n$snippet"
        if (caseId.isNotBlank()) {
            recordDraftHistory(caseId, "Added Citation", merged)
        }
        _uiState.update {
            it.copy(
                draftEditorText = merged,
                draftHistoryRevision = it.draftHistoryRevision + 1,
                canUndoDraft = if (caseId.isBlank()) false else historyFor(caseId).canUndo(),
                canRedoDraft = if (caseId.isBlank()) false else historyFor(caseId).canRedo(),
                snackbarMessage = strings.citationsInsertedNotice,
            )
        }
    }

    fun addHearingReminder(
        caseNumber: String,
        ethDate: EthiopianDate,
        hour24: Int,
        minute: Int,
        note: String,
    ) {
        val strings = ZemeniI18n.get(_uiState.value.language)
        val triggerAt = EthiopianCalendarHelper.toEpochMillis(ethDate, hour24, minute)
        val rem = HearingReminder(
            id = "rem_${System.currentTimeMillis()}",
            caseNumber = caseNumber.ifBlank { "—" },
            ethiopianDateText = ethDate.formatted(),
            hour24 = hour24.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            note = note,
            triggerAtMillis = triggerAt,
        )
        val updated = (_uiState.value.hearingReminders + rem).sortedBy { it.triggerAtMillis }
        _uiState.update { it.copy(hearingReminders = updated, snackbarMessage = strings.reminderSavedNotice) }
        HearingReminderManager.scheduleAlarm(appCtx, rem)
        viewModelScope.launch {
            HearingReminderManager.saveReminders(appCtx, updated)
        }
    }

    fun deleteHearingReminder(reminderId: String) {
        val strings = ZemeniI18n.get(_uiState.value.language)
        val updated = _uiState.value.hearingReminders.filterNot { it.id == reminderId }
        _uiState.update { it.copy(hearingReminders = updated, snackbarMessage = strings.reminderDeletedNotice) }
        HearingReminderManager.cancelAlarm(appCtx, reminderId)
        viewModelScope.launch {
            HearingReminderManager.saveReminders(appCtx, updated)
        }
    }

    private fun styleReferenceDocs(): List<StyleDoc> =
        allArchiveDocs().filter { it.styleReference }

    private fun allArchiveDocs(): List<StyleDoc> =
        (styleDocsState.value as? StreamLoadState.Success)?.data
            ?: _uiState.value.offlineCachedStyleDocs

    private fun allArchiveCases(excludeCaseId: String? = null): List<LegalCase> {
        val base = (casesState.value as? StreamLoadState.Success)?.data
            ?: _uiState.value.offlineCachedCases
        return base.filter { it.id != excludeCaseId && (it.draft.isNotBlank() || it.summary.isNotBlank()) }
    }

    private fun excellentCases(): List<LegalCase> =
        (casesState.value as? StreamLoadState.Success)?.data
            ?.filter { it.draftGradeEnum() == DraftGrade.EXCELLENT && it.draft.isNotBlank() }
            .orEmpty()

    fun generateDraftWithAi() {
        val snapshot = _uiState.value
        if (snapshot.isGenerating) return
        val strings = ZemeniI18n.get(snapshot.language)
        val caseId = snapshot.activeCaseId
        if (caseId.isBlank()) return

        _uiState.update {
            it.copy(
                isGenerating = true,
                generatingTarget = ZemeniTab.WORKSPACE,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            try {
                val recentMsgs = (messagesState.value as? StreamLoadState.Success)?.data.orEmpty()
                val draftText = aiRepo.streamRulingOrJudgmentDraft(
                    preferredModel = snapshot.model,
                    language = snapshot.language,
                    courtName = snapshot.courtName,
                    activeCase = currentActiveCase(),
                    styleGuide = snapshot.styleGuideText,
                    styleRefs = allArchiveDocs(),
                    excellentCases = allArchiveCases(excludeCaseId = caseId),
                    draftType = snapshot.selectedDraftType,
                    summaryText = snapshot.summaryDraft,
                    recentMessages = recentMsgs,
                    customApiKey = snapshot.geminiApiKey,
                ) { partial ->
                    val now = System.currentTimeMillis()
                    if (now - lastDraftStreamUiPushMs >= 65L) {
                        lastDraftStreamUiPushMs = now
                        _uiState.update { it.copy(draftEditorText = partial) }
                    }
                }
                if (draftText.isNotBlank()) {
                    recordDraftHistory(caseId, "AI Draft", draftText)
                    _uiState.update {
                        it.copy(
                            draftEditorText = draftText,
                            draftHistoryRevision = it.draftHistoryRevision + 1,
                            canUndoDraft = historyFor(caseId).canUndo(),
                            canRedoDraft = historyFor(caseId).canRedo(),
                        )
                    }
                    firestoreRepo.updateCaseFields(
                        userId = currentUserId,
                        caseId = caseId,
                        draft = draftText,
                        draftType = snapshot.selectedDraftType,
                    )
                } else {
                    _uiState.update { it.copy(errorMessage = "Model returned an empty draft.") }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Draft generation timed out", e)
                _uiState.update { it.copy(errorMessage = strings.timeoutErrorNotice) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Draft generation failed", e)
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Draft generation failed.") }
            } finally {
                _uiState.update { it.copy(isGenerating = false, generatingTarget = null) }
            }
        }
    }

    fun refineDraftWithAi(overrideInstruction: String? = null) {
        val snapshot = _uiState.value
        if (snapshot.isGenerating) return
        val strings = ZemeniI18n.get(snapshot.language)
        val instruction = (overrideInstruction ?: snapshot.refineInput).trim()
        if (instruction.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = strings.needInputWarning) }
            return
        }
        if (snapshot.draftEditorText.isBlank()) {
            _uiState.update { it.copy(snackbarMessage = strings.needDraftFirstNotice) }
            return
        }
        val caseId = snapshot.activeCaseId
        if (caseId.isBlank()) return

        _uiState.update {
            it.copy(
                refineInput = if (overrideInstruction == null) "" else it.refineInput,
                isGenerating = true,
                generatingTarget = ZemeniTab.WORKSPACE,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            try {
                val revisedDraft = aiRepo.streamRefineDraft(
                    preferredModel = snapshot.model,
                    language = snapshot.language,
                    courtName = snapshot.courtName,
                    activeCase = currentActiveCase(),
                    styleGuide = snapshot.styleGuideText,
                    styleRefs = allArchiveDocs(),
                    excellentCases = allArchiveCases(excludeCaseId = caseId),
                    draftType = snapshot.selectedDraftType,
                    currentDraft = snapshot.draftEditorText,
                    refinementInstruction = instruction,
                    customApiKey = snapshot.geminiApiKey,
                ) { partial ->
                    val now = System.currentTimeMillis()
                    if (now - lastDraftStreamUiPushMs >= 65L) {
                        lastDraftStreamUiPushMs = now
                        _uiState.update { it.copy(draftEditorText = partial) }
                    }
                }
                if (revisedDraft.isNotBlank()) {
                    recordDraftHistory(caseId, "Before Refine", snapshot.draftEditorText)
                    recordDraftHistory(caseId, "AI Refined", revisedDraft)
                    val turn = DraftRefineTurn(
                        id = "${System.currentTimeMillis()}",
                        instruction = instruction,
                        resultNotice = "${strings.refineAppliedPrefix}${instruction.take(80)}",
                    )
                    _uiState.update { cur ->
                        val existing = cur.draftRefineTurnsByCase[caseId].orEmpty()
                        cur.copy(
                            draftEditorText = revisedDraft,
                            draftRefineTurnsByCase = cur.draftRefineTurnsByCase + (caseId to (existing + turn)),
                            draftHistoryRevision = cur.draftHistoryRevision + 1,
                            canUndoDraft = historyFor(caseId).canUndo(),
                            canRedoDraft = historyFor(caseId).canRedo(),
                        )
                    }
                    firestoreRepo.updateCaseFields(
                        userId = currentUserId,
                        caseId = caseId,
                        draft = revisedDraft,
                        draftType = snapshot.selectedDraftType,
                    )
                } else {
                    _uiState.update { it.copy(errorMessage = "Model returned an empty revision.") }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Draft refinement timed out", e)
                _uiState.update { it.copy(errorMessage = strings.timeoutErrorNotice) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Draft refinement failed", e)
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Draft refinement failed.") }
            } finally {
                _uiState.update { it.copy(isGenerating = false, generatingTarget = null) }
            }
        }
    }

    fun importArchiveDocuments(
        context: Context,
        uris: List<Uri>,
        caseType: String,
        markAsStyleRef: Boolean,
    ) {
        if (uris.isEmpty() || _uiState.value.isImportingDocs) return
        val strings = ZemeniI18n.get(_uiState.value.language)
        val cleanCaseType = caseType.trim().ifEmpty { strings.defaultCaseCategory }

        _uiState.update {
            it.copy(
                isImportingDocs = true,
                snackbarMessage = strings.importingFilesNotice,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            var addedCount = 0
            try {
                val extractedDocs = DocumentImportHelper.extractDocuments(context, uris)
                for (doc in extractedDocs) {
                    val textBody = when (doc) {
                        is ExtractedDocumentInput.PlainText -> doc.text
                        is ExtractedDocumentInput.PdfPages -> {
                            try {
                                aiRepo.extractTextFromPdfPages(
                                    preferredModel = _uiState.value.model,
                                    fileName = doc.fileName,
                                    pageBitmaps = doc.pageBitmaps,
                                    customApiKey = _uiState.value.geminiApiKey,
                                )
                            } finally {
                                doc.pageBitmaps.forEach { bmp ->
                                    if (!bmp.isRecycled) bmp.recycle()
                                }
                            }
                        }
                    }.trim()

                    if (textBody.isNotBlank()) {
                        firestoreRepo.addStyleDoc(
                            userId = currentUserId,
                            name = doc.fileName,
                            content = textBody,
                            caseType = cleanCaseType,
                            styleReference = markAsStyleRef,
                            sourceKind = "UPLOAD",
                        ).onSuccess {
                            addedCount++
                        }.onFailure { err ->
                            _uiState.update { it.copy(errorMessage = err.localizedMessage) }
                        }
                    }
                }
                if (addedCount > 0) {
                    _uiState.update { it.copy(snackbarMessage = strings.savedNotice) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Import archive documents failed", e)
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Failed to import documents.") }
            } finally {
                _uiState.update { it.copy(isImportingDocs = false) }
            }
        }
    }

    fun addPastedArchiveDocument(
        title: String,
        content: String,
        caseType: String,
        markAsStyleRef: Boolean,
    ) {
        val strings = ZemeniI18n.get(_uiState.value.language)
        val cleanContent = content.trim()
        if (cleanContent.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = strings.needInputWarning) }
            return
        }
        val cleanTitle = title.trim().ifEmpty { "Decision_${System.currentTimeMillis() % 10000}" }
        val cleanCaseType = caseType.trim().ifEmpty { strings.defaultCaseCategory }

        viewModelScope.launch {
            firestoreRepo.addStyleDoc(
                userId = currentUserId,
                name = cleanTitle,
                content = cleanContent,
                caseType = cleanCaseType,
                styleReference = markAsStyleRef,
                sourceKind = "PASTE",
            ).onSuccess {
                _uiState.update { it.copy(snackbarMessage = strings.savedNotice) }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
        }
    }

    fun toggleStyleDocReference(docId: String, currentStyleRef: Boolean) {
        viewModelScope.launch {
            firestoreRepo.updateStyleDoc(
                userId = currentUserId,
                docId = docId,
                styleReference = !currentStyleRef,
            ).onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
        }
    }

    fun updateStyleDocCaseType(docId: String, newCaseType: String) {
        viewModelScope.launch {
            firestoreRepo.updateStyleDoc(
                userId = currentUserId,
                docId = docId,
                caseType = newCaseType,
            ).onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
        }
    }

    fun deleteStyleDoc(docId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteStyleDoc(currentUserId, docId).onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
        }
    }

    fun saveStyleGuide() {
        val strings = ZemeniI18n.get(_uiState.value.language)
        viewModelScope.launch {
            firestoreRepo.upsertUserSettings(
                userId = currentUserId,
                styleGuide = _uiState.value.styleGuideText,
            ).onSuccess {
                _uiState.update { it.copy(snackbarMessage = strings.savedNotice) }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
        }
    }

    fun learnStyleWithAi() {
        val snapshot = _uiState.value
        if (snapshot.isGenerating) return
        val strings = ZemeniI18n.get(snapshot.language)
        val docs = styleReferenceDocs().ifEmpty {
            (styleDocsState.value as? StreamLoadState.Success)?.data.orEmpty()
        }
        val excellentPairs = excellentCases().map { "${it.title} (${it.category}) [Excellent]" to it.draft }
        val combinedInputs = docs.map { "${it.name} [${it.caseType}]" to it.content } + excellentPairs

        if (combinedInputs.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = strings.needDocWarning) }
            return
        }

        _uiState.update {
            it.copy(
                isGenerating = true,
                generatingTarget = ZemeniTab.ARCHIVES,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            try {
                val guide = aiRepo.streamLearnStyleGuide(
                    preferredModel = snapshot.model,
                    language = snapshot.language,
                    courtName = snapshot.courtName,
                    docsText = combinedInputs,
                    customApiKey = snapshot.geminiApiKey,
                ) { partial ->
                    _uiState.update { it.copy(styleGuideText = partial) }
                }
                if (guide.isNotBlank()) {
                    _uiState.update { it.copy(styleGuideText = guide) }
                    firestoreRepo.upsertUserSettings(userId = currentUserId, styleGuide = guide)
                } else {
                    _uiState.update { it.copy(errorMessage = "Model returned an empty style guide.") }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Learn style timed out", e)
                _uiState.update { it.copy(errorMessage = strings.timeoutErrorNotice) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Learn style failed", e)
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Style analysis failed.") }
            } finally {
                _uiState.update { it.copy(isGenerating = false, generatingTarget = null) }
            }
        }
    }

    suspend fun buildJsonBackup(): String {
        val cases = (casesState.value as? StreamLoadState.Success)?.data.orEmpty()
        val styleDocs = (styleDocsState.value as? StreamLoadState.Success)?.data.orEmpty()
        val casesJson = JSONArray()
        for (c in cases) {
            val msgs = firestoreRepo.getMessagesForCaseOnce(currentUserId, c.id)
            val msgsArray = JSONArray()
            msgs.forEach { m ->
                msgsArray.put(
                    JSONObject().apply {
                        put("role", m.role)
                        put("text", m.text)
                        put("attachmentCount", m.attachmentCount)
                    }
                )
            }
            casesJson.put(
                JSONObject().apply {
                    put("title", c.title)
                    put("category", c.category)
                    put("summary", c.summary)
                    put("draft", c.draft)
                    put("draftType", c.draftType)
                    put("draftGrade", c.draftGrade)
                    put("archived", c.archived)
                    put("messages", msgsArray)
                }
            )
        }
        val docsJson = JSONArray()
        styleDocs.forEach { d ->
            docsJson.put(
                JSONObject().apply {
                    put("name", d.name)
                    put("content", d.content)
                    put("caseType", d.caseType)
                    put("styleReference", d.styleReference)
                    put("sourceKind", d.sourceKind)
                }
            )
        }
        return JSONObject().apply {
            put("app", "zemeni")
            put("version", 3)
            put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))
            put("courtName", _uiState.value.courtName)
            put("language", _uiState.value.language.name)
            put("styleGuide", _uiState.value.styleGuideText)
            put("styleDocs", docsJson)
            put("cases", casesJson)
        }.toString(2)
    }

    fun importJsonBackup(rawJson: String) {
        viewModelScope.launch {
            val strings = ZemeniI18n.get(_uiState.value.language)
            try {
                val root = JSONObject(rawJson)
                val incomingStyle = root.optString("styleGuide", "")
                if (incomingStyle.isNotBlank() && _uiState.value.styleGuideText.isBlank()) {
                    _uiState.update { it.copy(styleGuideText = incomingStyle) }
                    firestoreRepo.upsertUserSettings(userId = currentUserId, styleGuide = incomingStyle)
                }
                val docsArray = root.optJSONArray("styleDocs")
                if (docsArray != null) {
                    for (i in 0 until docsArray.length()) {
                        val item = docsArray.optJSONObject(i) ?: continue
                        val name = item.optString("name", "")
                        val content = item.optString("content", "")
                        val caseType = item.optString("caseType", strings.defaultCaseCategory)
                        val styleRef = item.optBoolean("styleReference", true)
                        val sourceKind = item.optString("sourceKind", "UPLOAD")
                        if (name.isNotBlank() && content.isNotBlank()) {
                            firestoreRepo.addStyleDoc(
                                userId = currentUserId,
                                name = name,
                                content = content,
                                caseType = caseType,
                                styleReference = styleRef,
                                sourceKind = sourceKind,
                            )
                        }
                    }
                }
                val casesArray = root.optJSONArray("cases")
                var addedCount = 0
                if (casesArray != null) {
                    for (i in 0 until casesArray.length()) {
                        val cObj = casesArray.optJSONObject(i) ?: continue
                        val title = cObj.optString("title", "").trim()
                        if (title.isEmpty()) continue
                        val category = cObj.optString("category", strings.defaultCaseCategory)
                        val summary = cObj.optString("summary", "")
                        val draft = cObj.optString("draft", "")
                        val draftType = DraftType.fromRaw(cObj.optString("draftType", ""))
                        val draftGrade = DraftGrade.fromRaw(cObj.optString("draftGrade", ""))
                        val archived = cObj.optBoolean("archived", false)
                        val created = firestoreRepo.createCase(
                            userId = currentUserId,
                            title = title,
                            category = category,
                            summary = summary,
                            draft = draft,
                            draftType = draftType,
                            draftGrade = draftGrade,
                            archived = archived,
                        )
                        created.onSuccess { newCaseId ->
                            addedCount++
                            val msgs = cObj.optJSONArray("messages")
                            if (msgs != null) {
                                for (mIdx in 0 until msgs.length()) {
                                    val mObj = msgs.optJSONObject(mIdx) ?: continue
                                    val roleRaw = mObj.optString("role", "BOT").uppercase(Locale.US)
                                    val role = if (roleRaw == "USER") MessageRole.USER else MessageRole.BOT
                                    val text = mObj.optString("text", "")
                                    if (text.isNotBlank()) {
                                        firestoreRepo.addMessage(currentUserId, newCaseId, role, text)
                                    }
                                }
                            }
                        }
                    }
                }
                _uiState.update { it.copy(snackbarMessage = "${strings.importedNoticePrefix}$addedCount") }
            } catch (e: Exception) {
                Log.e(TAG, "Import JSON failed", e)
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Invalid JSON backup file.") }
            }
        }
    }

    fun buildCaseTxtExport(): String {
        val active = currentActiveCase()
        val s = _uiState.value
        val title = active?.title ?: "Zemeni Case"
        val category = active?.category ?: ""
        return buildString {
            appendLine("Case: $title")
            appendLine("Category: $category")
            appendLine("==================================================")
            appendLine("1. Case Summary")
            appendLine("==================================================")
            appendLine(s.summaryDraft.ifBlank { "(none)" })
            appendLine()
            appendLine("==================================================")
            appendLine("2. Ruling / Judgment Draft")
            appendLine("==================================================")
            appendLine(s.draftEditorText.ifBlank { "(none)" })
        }
    }

    fun buildDraftTxtExport(): String {
        val active = currentActiveCase()
        val s = _uiState.value
        return buildString {
            appendLine("Case: ${active?.title ?: "Zemeni"}")
            appendLine("Type: ${s.selectedDraftType.name}")
            appendLine()
            append(s.draftEditorText)
        }
    }

    fun buildCurrentDraftPdfPayload(): LockedPdfPayload {
        val active = currentActiveCase()
        val s = _uiState.value
        val strings = ZemeniI18n.get(s.language)
        val docLabel = if (s.selectedDraftType == DraftType.RULING) strings.rulingOption else strings.judgmentOption
        val gradeText = when (s.selectedDraftGrade) {
            DraftGrade.BAD -> strings.gradeBadLabel
            DraftGrade.GOOD -> strings.gradeGoodLabel
            DraftGrade.EXCELLENT -> strings.gradeExcellentLabel
            DraftGrade.NONE -> ""
        }
        return LockedPdfPayload(
            courtName = s.courtName,
            title = active?.title ?: strings.defaultCaseTitle,
            caseType = active?.category.orEmpty(),
            documentLabel = docLabel,
            gradeBadge = gradeText,
            bodyText = s.draftEditorText,
        )
    }

    fun buildCurrentCourtDecisionData(): CourtDecisionData {
        val active = currentActiveCase()
        val s = _uiState.value
        return CourtDecisionDocxExporter.parseFromDraft(
            rawDraft = s.draftEditorText,
            meta = activeCaseMeta(),
            activeCase = active,
            fallbackDraftType = s.selectedDraftType,
        )
    }

    fun buildCourtDecisionDataFromText(title: String, content: String): CourtDecisionData {
        val active = currentActiveCase()
        val s = _uiState.value
        val docMeta = activeCaseMeta().copy(
            fileNumber = activeCaseMeta().fileNumber.ifBlank { title },
        )
        return CourtDecisionDocxExporter.parseFromDraft(
            rawDraft = content,
            meta = docMeta,
            activeCase = active,
            fallbackDraftType = s.selectedDraftType,
        )
    }

    fun buildStyleDocPdfPayload(doc: StyleDoc): LockedPdfPayload {
        val s = _uiState.value
        val strings = ZemeniI18n.get(s.language)
        return LockedPdfPayload(
            courtName = s.courtName,
            title = doc.name,
            caseType = doc.caseType,
            documentLabel = if (doc.styleReference) strings.styleRefBadge else strings.archivedCaseBadge,
            gradeBadge = "",
            bodyText = doc.content,
        )
    }

    fun buildCasePdfPayload(legalCase: LegalCase): LockedPdfPayload {
        val s = _uiState.value
        val strings = ZemeniI18n.get(s.language)
        val docLabel = if (legalCase.draftTypeEnum() == DraftType.RULING) strings.rulingOption else strings.judgmentOption
        val gradeText = when (legalCase.draftGradeEnum()) {
            DraftGrade.BAD -> strings.gradeBadLabel
            DraftGrade.GOOD -> strings.gradeGoodLabel
            DraftGrade.EXCELLENT -> strings.gradeExcellentLabel
            DraftGrade.NONE -> ""
        }
        val body = legalCase.draft.ifBlank { legalCase.summary }
        return LockedPdfPayload(
            courtName = s.courtName,
            title = legalCase.title,
            caseType = legalCase.category,
            documentLabel = docLabel,
            gradeBadge = gradeText,
            bodyText = body,
        )
    }

    fun speakWithCharon(text: String, sourceTitle: String) {
        val clean = text.trim()
        val state = _uiState.value
        val lang = state.language
        if (clean.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = ZemeniI18n.get(lang).needInputWarning) }
            return
        }
        voiceController.speak(
            text = clean,
            language = lang,
            sourceTitle = sourceTitle,
            apiKey = state.geminiApiKey,
            expandSheet = true,
        )
    }

    fun pauseVoice() = voiceController.pause()

    fun resumeVoice() = voiceController.resume(_uiState.value.language)

    fun prevVoiceChunk() = voiceController.prev(_uiState.value.language)

    fun nextVoiceChunk() = voiceController.next(_uiState.value.language)

    fun jumpToVoiceChunk(index: Int) = voiceController.jumpTo(index, _uiState.value.language)

    fun stopVoice() = voiceController.stop()

    fun openVoiceReaderSheet() = voiceController.openReaderSheet()

    fun collapseVoiceReaderSheet() = voiceController.collapseReaderSheet()

    fun dismissVoiceReader() = voiceController.dismissCompletely()

    override fun onCleared() {
        voiceController.release()
        super.onCleared()
    }

    private companion object {
        const val TAG = "ZemeniVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
