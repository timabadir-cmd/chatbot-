package com.example.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppLanguage
import com.example.data.model.LegalCase
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutUser
import com.example.ui.components.ApiKeyQuickDialog
import com.example.ui.components.CasesPanelContent
import com.example.ui.components.DeleteCaseDialog
import com.example.ui.components.LegalSearchDialog
import com.example.ui.components.NewCaseDialog
import com.example.ui.components.PasscodeLockOverlay
import com.example.ui.components.SettingsDialog
import com.example.ui.components.WordLikeDocxSheetDialog
import com.example.ui.components.ZemeniAmbientBackground
import com.example.ui.components.ZemeniPrismBadge
import com.example.ui.components.ZemenaiVoiceMiniBar
import com.example.ui.components.ZemenaiVoiceReaderSheet
import com.example.ui.i18n.ZemeniI18n
import com.example.ui.i18n.ZemeniStrings
import com.example.ui.theme.ZemeniBgElevated
import com.example.ui.theme.ZemeniBgHeader
import com.example.ui.theme.ZemeniBgSurface
import com.example.ui.theme.ZemeniBorder
import com.example.ui.theme.ZemeniCyanBorder
import com.example.ui.theme.ZemeniCyanLight
import com.example.ui.theme.ZemeniCyanSoft
import com.example.ui.theme.ZemeniGold
import com.example.ui.theme.ZemeniGoldBorder
import com.example.ui.theme.ZemeniGoldLight
import com.example.ui.theme.ZemeniGoldSoft
import com.example.ui.theme.ZemeniSuccess
import com.example.ui.theme.ZemeniTextMain
import com.example.ui.theme.ZemeniTextMuted
import com.example.ui.viewmodel.StreamLoadState
import com.example.ui.viewmodel.WorkspaceSubView
import com.example.ui.viewmodel.ZemeniTab
import com.example.ui.viewmodel.ZemeniViewModel
import com.example.util.LockedPdfExporter
import com.example.util.LockedPdfPayload
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZemeniWorkspaceScreen(
    viewModel: ZemeniViewModel,
    onSignedOut: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val casesLoad by viewModel.casesState.collectAsStateWithLifecycle()
    val messagesLoad by viewModel.messagesState.collectAsStateWithLifecycle()
    val styleDocsLoad by viewModel.styleDocsState.collectAsStateWithLifecycle()

    val strings = ZemeniI18n.get(uiState.language)
    val cases = (casesLoad as? StreamLoadState.Success)?.data.orEmpty()
    val messages = (messagesLoad as? StreamLoadState.Success)?.data.orEmpty()
    val styleDocs = (styleDocsLoad as? StreamLoadState.Success)?.data.orEmpty()
    val activeCase = cases.firstOrNull { it.id == uiState.activeCaseId } ?: cases.firstOrNull()

    val snackbarHostState = remember { SnackbarHostState() }
    var showCasesSheet by remember { mutableStateOf(false) }
    var showNewCaseDialog by remember { mutableStateOf(false) }
    var caseToDelete by remember { mutableStateOf<LegalCase?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showApiKeyDialog by remember { mutableStateOf(false) }
    var showLanguageMenu by remember { mutableStateOf(false) }
    var showLegalSearchDialog by remember { mutableStateOf(false) }
    var wordSheetDoc by remember { mutableStateOf<Pair<String, String>?>(null) }

    // Real network connectivity monitor for Online / Offline Sync badge
    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm != null) {
            fun updateCurrentStatus() {
                val active = cm.activeNetwork
                val caps = if (active != null) cm.getNetworkCapabilities(active) else null
                val connected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                viewModel.setOnlineStatus(connected)
            }
            updateCurrentStatus()
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    viewModel.setOnlineStatus(true)
                }
                override fun onLost(network: Network) {
                    updateCurrentStatus()
                }
            }
            runCatching { cm.registerDefaultNetworkCallback(callback) }
            onDispose {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        } else {
            onDispose {}
        }
    }

    // Navigate back cleanly inside Workspace
    BackHandler(
        enabled = uiState.selectedTab != ZemeniTab.WORKSPACE ||
            uiState.workspaceSubView != WorkspaceSubView.DECISION_PREP
    ) {
        if (uiState.selectedTab != ZemeniTab.WORKSPACE) {
            viewModel.selectTab(ZemeniTab.WORKSPACE)
        } else {
            viewModel.selectWorkspaceSubView(WorkspaceSubView.DECISION_PREP)
        }
    }

    // Surface errors and snackbars
    LaunchedEffect(uiState.errorMessage, uiState.snackbarMessage) {
        val msg = uiState.errorMessage ?: uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    // Charon Gemini TTS Voice Reader toggle
    val isSpeaking = voiceState.isActiveAudio
    fun toggleSpeak(text: String, sourceTitle: String) {
        if (voiceState.isActiveAudio) {
            viewModel.stopVoice()
        } else {
            viewModel.speakWithCharon(text, sourceTitle)
        }
    }

    // SpeechRecognizer helper
    var isRecording by remember { mutableStateOf(false) }
    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }
    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isRecording = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isRecording = false }
            override fun onError(error: Int) { isRecording = false }
            override fun onResults(results: Bundle?) {
                isRecording = false
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    viewModel.appendVoiceDictation(spoken)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            speechRecognizer?.destroy()
        }
    }

    fun startSpeechCapture() {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            viewModel.showNotice(strings.voiceUnavailableNotice)
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, uiState.language.speechLocaleTag)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        isRecording = true
        recognizer.startListening(intent)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startSpeechCapture()
        } else {
            viewModel.showNotice(strings.micPermissionDeniedNotice)
        }
    }

    fun onToggleVoice() {
        if (isRecording) {
            speechRecognizer?.stopListening()
            isRecording = false
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startSpeechCapture()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Zero-permission Photo Picker (multi-photo)
    val chatPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        viewModel.addChatImages(uris)
    }

    val plaintiffPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(15)
    ) { uris ->
        viewModel.addPlaintiffImages(uris)
    }

    val defendantPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(15)
    ) { uris ->
        viewModel.addDefendantImages(uris)
    }

    // Document Upload for Archives & Style Docs (SAF: .txt, .docx, .pdf)
    var pendingUploadCaseType by remember(strings.defaultCaseCategory) {
        mutableStateOf(strings.defaultCaseCategory)
    }
    var pendingUploadIsStyleRef by remember { mutableStateOf(true) }
    val styleDocsPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importArchiveDocuments(
                context = context,
                uris = uris,
                caseType = pendingUploadCaseType,
                markAsStyleRef = pendingUploadIsStyleRef,
            )
        }
    }

    val supportedArchiveMimeTypes = remember {
        arrayOf(
            "text/plain",
            "text/markdown",
            "text/*",
            "application/pdf",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        )
    }

    // JSON / TXT Export & Import via SAF
    var pendingExportContent by remember { mutableStateOf<String?>(null) }
    val createExportDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val payload = pendingExportContent
        pendingExportContent = null
        if (uri != null && payload != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(payload.toByteArray(Charsets.UTF_8))
                        } ?: error("Unable to open destination file.")
                    }.isSuccess
                }
                viewModel.showNotice(if (ok) strings.savedNotice else strings.exportFailedNotice)
            }
        }
    }

    // Locked Print-Ready PDF Export via SAF
    var pendingPdfPayload by remember { mutableStateOf<LockedPdfPayload?>(null) }
    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val payload = pendingPdfPayload
        pendingPdfPayload = null
        if (uri != null && payload != null) {
            scope.launch {
                val ok = LockedPdfExporter.writeLockedPdf(context, uri, payload)
                if (ok) {
                    viewModel.showNotice(strings.pdfExportedNotice)
                } else {
                    viewModel.showNotice("Failed to export PDF.")
                }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (!raw.isNullOrBlank()) {
                    viewModel.importJsonBackup(raw)
                } else {
                    viewModel.showNotice(strings.exportFailedNotice)
                }
            }
        }
    }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Zemeni", text))
        viewModel.showNotice(strings.copiedNotice)
    }

    fun openGoogleWebSearch(builtQuery: String) {
        val url = "https://www.google.com/search?q=${Uri.encode(builtQuery)}"
        val intent = Intent(Intent.ACTION_VIEW, url.toUri())
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.showNotice(strings.browserUnavailableNotice)
        }
    }

    ZemeniAmbientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                // TOP HEADER BAR (with API Key pill & Sync Status badge)
                ZemeniHeaderBar(
                    strings = strings,
                    activeCase = activeCase,
                    selectedLanguage = uiState.language,
                    geminiApiKey = uiState.geminiApiKey,
                    isOnline = uiState.isOnline,
                    showLanguageMenu = showLanguageMenu,
                    onToggleLanguageMenu = { showLanguageMenu = !showLanguageMenu },
                    onDismissLanguageMenu = { showLanguageMenu = false },
                    onSelectLanguage = { lang ->
                        showLanguageMenu = false
                        viewModel.updateLanguage(lang)
                    },
                    onOpenApiKey = {
                        viewModel.clearConnectionTestResult()
                        showApiKeyDialog = true
                    },
                    onOpenCases = { showCasesSheet = true },
                    onOpenSettings = {
                        viewModel.clearConnectionTestResult()
                        showSettingsDialog = true
                    },
                )

                // MAIN BODY (Adaptive: permanent sidebar on >=840dp tablets, bottom sheet on phones)
                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val isWideScreen = maxWidth >= 840.dp
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (isWideScreen) {
                            Surface(
                                modifier = Modifier.width(300.dp).fillMaxHeight(),
                                color = ZemeniBgSurface.copy(alpha = 0.88f),
                            ) {
                                CasesPanelContent(
                                    strings = strings,
                                    cases = cases,
                                    activeCaseId = uiState.activeCaseId,
                                    onNewCaseClick = { showNewCaseDialog = true },
                                    onSelectCase = { viewModel.selectCase(it) },
                                    onDeleteCaseRequest = { caseToDelete = it },
                                    onExportJson = {
                                        scope.launch {
                                            pendingExportContent = viewModel.buildJsonBackup()
                                            createExportDocLauncher.launch("zemeni_backup.json")
                                        }
                                    },
                                    onImportJson = {
                                        importJsonLauncher.launch(arrayOf("application/json", "text/*"))
                                    },
                                    onExportCaseTxt = {
                                        pendingExportContent = viewModel.buildCaseTxtExport()
                                        createExportDocLauncher.launch("zemeni_case.txt")
                                    },
                                )
                            }
                            VerticalDivider(color = ZemeniBorder, thickness = 1.dp)
                        }

                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            // STRICTLY 2 NAVIGATION MENUS + SUB-PILL TOGGLE FOR WORKSPACE
                            ZemeniTabStrip(
                                strings = strings,
                                selectedTab = uiState.selectedTab,
                                workspaceSubView = uiState.workspaceSubView,
                                onSelectTab = viewModel::selectTab,
                                onSelectSubView = viewModel::selectWorkspaceSubView,
                            )

                            // ACTIVE PANEL
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                when (uiState.selectedTab) {
                                    ZemeniTab.WORKSPACE -> {
                                        when (uiState.workspaceSubView) {
                                            WorkspaceSubView.DECISION_PREP -> DecisionWorkspacePanel(
                                                strings = strings,
                                                activeCaseId = uiState.activeCaseId,
                                                meta = viewModel.activeCaseMeta(),
                                                plaintiffPleadings = uiState.plaintiffPleadingsInput,
                                                defendantPleadings = uiState.defendantPleadingsInput,
                                                plaintiffImages = uiState.plaintiffPendingImages,
                                                defendantImages = uiState.defendantPendingImages,
                                                summaryText = uiState.summaryDraft,
                                                draftText = uiState.draftEditorText,
                                                draftGrade = uiState.selectedDraftGrade,
                                                refineInput = uiState.refineInput,
                                                refineTurns = uiState.draftRefineTurnsByCase[uiState.activeCaseId].orEmpty(),
                                                isGenerating = uiState.isGenerating && uiState.generatingTarget == ZemeniTab.WORKSPACE,
                                                twoStepStage = uiState.twoStepStage,
                                                isSpeaking = isSpeaking,
                                                onMetaChange = viewModel::updateActiveCaseMeta,
                                                onPlaintiffPleadingsChange = viewModel::onPlaintiffPleadingsChange,
                                                onDefendantPleadingsChange = viewModel::onDefendantPleadingsChange,
                                                onPickPlaintiffPhotos = {
                                                    plaintiffPhotoPicker.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                onRemovePlaintiffPhoto = viewModel::removePlaintiffImage,
                                                onPickDefendantPhotos = {
                                                    defendantPhotoPicker.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                onRemoveDefendantPhoto = viewModel::removeDefendantImage,
                                                onPrepareTwoStepDecision = {
                                                    viewModel.prepareTwoStepDecisionAndIssues(context)
                                                },
                                                onSummaryChange = viewModel::onSummaryDraftChange,
                                                onSaveSummary = viewModel::saveSummary,
                                                onDraftTextChange = viewModel::onDraftEditorChange,
                                                onDraftGradeChange = viewModel::onDraftGradeChange,
                                                onRefineInputChange = viewModel::onRefineInputChange,
                                                onRefineDraft = viewModel::refineDraftWithAi,
                                                onSpeakDraft = {
                                                    toggleSpeak(uiState.draftEditorText, strings.voiceDraftSourceTitle)
                                                },
                                                onCopyDraft = { copyToClipboard(uiState.draftEditorText) },
                                                onExportTxt = {
                                                    pendingExportContent = viewModel.buildDraftTxtExport()
                                                    createExportDocLauncher.launch("zemeni_draft.txt")
                                                },
                                                onExportLockedPdf = {
                                                    pendingPdfPayload = viewModel.buildCurrentDraftPdfPayload()
                                                    createPdfLauncher.launch("zemeni_locked_draft.pdf")
                                                },
                                                onOpenWordSheet = {
                                                    wordSheetDoc = (activeCase?.title ?: strings.draftCardTitle) to uiState.draftEditorText
                                                },
                                                onSaveDraft = viewModel::saveDraft,
                                            )

                                            WorkspaceSubView.DISCUSSION -> ChatPanel(
                                                strings = strings,
                                                messages = messages,
                                                chatInput = uiState.chatInput,
                                                pendingImages = uiState.chatPendingImages,
                                                isGenerating = uiState.isGenerating && uiState.generatingTarget == ZemeniTab.WORKSPACE,
                                                streamingText = uiState.streamingChatText,
                                                isRecording = isRecording,
                                                isSpeaking = isSpeaking,
                                                onChatInputChange = viewModel::onChatInputChange,
                                                onPickPhotos = {
                                                    chatPhotoPicker.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                onRemovePhoto = viewModel::removeChatImage,
                                                onToggleVoice = ::onToggleVoice,
                                                onSend = { viewModel.sendChatMessage(context) },
                                                onQuickPrompt = { prompt ->
                                                    viewModel.sendChatMessage(context, overridePrompt = prompt)
                                                },
                                                onSpeakText = { text ->
                                                    toggleSpeak(text, strings.voiceChatSourceTitle)
                                                },
                                                onSendToSummary = viewModel::sendTextToSummary,
                                                onSendToDraft = viewModel::sendTextToDraft,
                                                onCopyText = ::copyToClipboard,
                                                onOpenLegalSearch = { showLegalSearchDialog = true },
                                            )
                                        }
                                    }

                                    ZemeniTab.ARCHIVES -> ArchivesPanel(
                                        strings = strings,
                                        styleDocs = styleDocs,
                                        cases = cases,
                                        activeCase = activeCase,
                                        searchQuery = uiState.archiveSearchQuery,
                                        selectedCaseTypeFilter = uiState.archiveCaseTypeFilter,
                                        isImportingDocs = uiState.isImportingDocs,
                                        isLearningStyle = uiState.isGenerating && uiState.generatingTarget == ZemeniTab.ARCHIVES,
                                        onSearchChange = viewModel::onArchiveSearchChange,
                                        onCaseTypeFilterChange = viewModel::onArchiveCaseTypeFilterChange,
                                        onBulkUploadClick = { caseType, isStyleRef ->
                                            pendingUploadCaseType = caseType
                                            pendingUploadIsStyleRef = isStyleRef
                                            styleDocsPicker.launch(supportedArchiveMimeTypes)
                                        },
                                        onAddPastedDoc = viewModel::addPastedArchiveDocument,
                                        onToggleStyleReference = viewModel::toggleStyleDocReference,
                                        onUpdateDocCaseType = viewModel::updateStyleDocCaseType,
                                        onDeleteStyleDoc = viewModel::deleteStyleDoc,
                                        onExportStyleDocPdf = { doc ->
                                            pendingPdfPayload = viewModel.buildStyleDocPdfPayload(doc)
                                            createPdfLauncher.launch("zemeni_${doc.name.take(24)}.pdf")
                                        },
                                        onExportCasePdf = { legalCase ->
                                            pendingPdfPayload = viewModel.buildCasePdfPayload(legalCase)
                                            createPdfLauncher.launch("zemeni_case_locked.pdf")
                                        },
                                        onArchiveActiveCase = { caseId ->
                                            viewModel.toggleCaseArchived(caseId, true)
                                        },
                                        onSelectCase = { caseId ->
                                            viewModel.selectCase(caseId)
                                            viewModel.selectWorkspaceSubView(WorkspaceSubView.DECISION_PREP)
                                        },
                                        styleGuideText = uiState.styleGuideText,
                                        onStyleGuideChange = viewModel::onStyleGuideChange,
                                        onSaveStyleGuide = viewModel::saveStyleGuide,
                                        onLearnStyleAi = viewModel::learnStyleWithAi,
                                        onOpenLegalSearch = { showLegalSearchDialog = true },
                                    )
                                }
                            }

                            if (voiceState.isPanelVisible && !voiceState.isSheetExpanded) {
                                ZemenaiVoiceMiniBar(
                                    strings = strings,
                                    voiceState = voiceState,
                                    onExpand = viewModel::openVoiceReaderSheet,
                                    onPause = viewModel::pauseVoice,
                                    onResume = viewModel::resumeVoice,
                                    onPrev = viewModel::prevVoiceChunk,
                                    onNext = viewModel::nextVoiceChunk,
                                    onStop = viewModel::dismissVoiceReader,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCasesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCasesSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ZemeniBgSurface,
            contentColor = ZemeniTextMain,
        ) {
            CasesPanelContent(
                strings = strings,
                cases = cases,
                activeCaseId = uiState.activeCaseId,
                onNewCaseClick = {
                    showCasesSheet = false
                    showNewCaseDialog = true
                },
                onSelectCase = { id ->
                    viewModel.selectCase(id)
                    showCasesSheet = false
                },
                onDeleteCaseRequest = { caseToDelete = it },
                onExportJson = {
                    showCasesSheet = false
                    scope.launch {
                        pendingExportContent = viewModel.buildJsonBackup()
                        createExportDocLauncher.launch("zemeni_backup.json")
                    }
                },
                onImportJson = {
                    showCasesSheet = false
                    importJsonLauncher.launch(arrayOf("application/json", "text/*"))
                },
                onExportCaseTxt = {
                    showCasesSheet = false
                    pendingExportContent = viewModel.buildCaseTxtExport()
                    createExportDocLauncher.launch("zemeni_case.txt")
                },
                modifier = Modifier.padding(bottom = 20.dp),
            )
        }
    }

    if (showNewCaseDialog) {
        NewCaseDialog(
            strings = strings,
            onDismiss = { showNewCaseDialog = false },
            onCreate = { title, category ->
                showNewCaseDialog = false
                viewModel.createNewCase(title, category)
            },
        )
    }

    caseToDelete?.let { target ->
        DeleteCaseDialog(
            strings = strings,
            caseToDelete = target,
            onDismiss = { caseToDelete = null },
            onConfirmDelete = {
                viewModel.deleteCase(target.id)
                caseToDelete = null
            },
        )
    }

    if (showSettingsDialog) {
        val credentialManager = remember(context) { CredentialManager.create(context) }
        var isSwitchingAccount by remember { mutableStateOf(false) }
        var switchAccountError by remember { mutableStateOf<String?>(null) }
        SettingsDialog(
            strings = strings,
            currentLanguage = uiState.language,
            currentModel = uiState.model,
            currentCourtName = uiState.courtName,
            currentGeminiApiKey = uiState.geminiApiKey,
            currentPasscode = uiState.devicePasscode,
            isTestingConnection = uiState.isTestingConnection,
            connectionTestResult = uiState.connectionTestResult,
            userEmail = Firebase.auth.currentUser?.email,
            knownAccounts = uiState.knownAccounts,
            isSwitchingAccount = isSwitchingAccount,
            switchAccountError = switchAccountError,
            onDismiss = { showSettingsDialog = false },
            onTestConnection = { candidateKey ->
                viewModel.testGeminiConnection(candidateKey)
            },
            onSetPasscode = viewModel::setDevicePasscode,
            onSave = { lang, model, court, apiKey ->
                showSettingsDialog = false
                viewModel.updateSettings(lang, model, court, apiKey)
            },
            onSwitchAccount = {
                switchAccountError = null
                isSwitchingAccount = true
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        isSwitchingAccount = false
                        showSettingsDialog = false
                    },
                    onAuthError = { msg ->
                        isSwitchingAccount = false
                        switchAccountError = msg
                    },
                    scope = scope,
                    onAuthCancelled = { isSwitchingAccount = false },
                    forceAccountPicker = true,
                )
            },
            onSignOut = {
                showSettingsDialog = false
                onSignedOut()
                signOutUser(credentialManager, scope)
            },
        )
    }

    if (showApiKeyDialog) {
        ApiKeyQuickDialog(
            strings = strings,
            currentApiKey = uiState.geminiApiKey,
            isTestingConnection = uiState.isTestingConnection,
            connectionTestResult = uiState.connectionTestResult,
            onTestConnection = { candidateKey ->
                viewModel.testGeminiConnection(candidateKey)
            },
            onSaveApiKey = { newKey ->
                viewModel.updateGeminiApiKey(newKey)
                viewModel.showNotice(strings.savedNotice)
            },
            onDismiss = { showApiKeyDialog = false },
        )
    }

    if (showLegalSearchDialog) {
        LegalSearchDialog(
            strings = strings,
            styleDocs = styleDocs,
            cases = cases,
            onDismiss = { showLegalSearchDialog = false },
            onOpenWordSheet = { title, content ->
                wordSheetDoc = title to content
            },
            onOpenWebSearch = { builtQuery ->
                openGoogleWebSearch(builtQuery)
            },
            onSendPromptToChat = { prompt ->
                showLegalSearchDialog = false
                viewModel.prefillChatPrompt(prompt)
            },
        )
    }

    wordSheetDoc?.let { (title, content) ->
        WordLikeDocxSheetDialog(
            fileName = title,
            content = content,
            closeLabel = strings.wordSheetCloseBtn,
            onDismiss = { wordSheetDoc = null },
        )
    }

    if (voiceState.isPanelVisible && voiceState.isSheetExpanded) {
        ZemenaiVoiceReaderSheet(
            strings = strings,
            voiceState = voiceState,
            geminiApiKey = uiState.geminiApiKey,
            onGeminiApiKeyChange = viewModel::updateGeminiApiKey,
            onDismissCollapse = viewModel::collapseVoiceReaderSheet,
            onCloseAndStop = viewModel::dismissVoiceReader,
            onReplayFromStart = { viewModel.jumpToVoiceChunk(0) },
            onPause = viewModel::pauseVoice,
            onResume = viewModel::resumeVoice,
            onPrev = viewModel::prevVoiceChunk,
            onNext = viewModel::nextVoiceChunk,
            onStop = viewModel::stopVoice,
            onJumpToChunk = viewModel::jumpToVoiceChunk,
            onOpenApiKeySettings = {
                viewModel.collapseVoiceReaderSheet()
                viewModel.clearConnectionTestResult()
                showApiKeyDialog = true
            },
        )
    }

    if (uiState.isPasscodeLocked) {
        val credentialManager = remember(context) { CredentialManager.create(context) }
        PasscodeLockOverlay(
            strings = strings,
            onVerifyPin = viewModel::unlockWithPasscode,
            onForgotUnlockWithGoogle = {
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = { viewModel.bypassPasscodeViaGoogle() },
                    onAuthError = { msg -> viewModel.showNotice(msg) },
                    scope = scope,
                    onAuthCancelled = {},
                    forceAccountPicker = false,
                )
            },
        )
    }
}

@Composable
private fun ZemeniHeaderBar(
    strings: ZemeniStrings,
    activeCase: LegalCase?,
    selectedLanguage: AppLanguage,
    geminiApiKey: String,
    isOnline: Boolean,
    showLanguageMenu: Boolean,
    onToggleLanguageMenu: () -> Unit,
    onDismissLanguageMenu: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenApiKey: () -> Unit,
    onOpenCases: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val maskedKeyLabel = remember(geminiApiKey, strings.apiKeyBarButton) {
        val clean = geminiApiKey.trim()
        if (clean.length >= 6) "${clean.take(4)}••••" else strings.apiKeyBarButton
    }

    Surface(
        color = ZemeniBgHeader.copy(alpha = 0.94f),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ZemeniPrismBadge(size = 40.dp)

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.appTitle,
                        style = TextStyle(
                            brush = Brush.horizontalGradient(
                                listOf(ZemeniGoldLight, ZemeniGold, ZemeniCyanLight)
                            ),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = activeCase?.let { "${it.title} • ${it.category}" } ?: strings.defaultTagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZemeniTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Quick Language Switcher Pill
                Box {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleLanguageMenu)
                            .testTag("language_picker_btn"),
                        shape = RoundedCornerShape(10.dp),
                        color = ZemeniCyanSoft,
                        border = BorderStroke(1.dp, ZemeniCyanBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = strings.languageLabel,
                                tint = ZemeniCyanLight,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = selectedLanguage.shortBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = ZemeniCyanLight,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showLanguageMenu,
                        onDismissRequest = onDismissLanguageMenu,
                        modifier = Modifier.background(ZemeniBgElevated),
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = lang.nativeLabel,
                                        color = if (lang == selectedLanguage) ZemeniGoldLight else ZemeniTextMain,
                                        fontWeight = if (lang == selectedLanguage) FontWeight.Bold else FontWeight.Normal,
                                    )
                                },
                                onClick = { onSelectLanguage(lang) },
                            )
                        }
                    }
                }

                // Cases Button with gold dot
                Surface(
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenCases)
                        .testTag("open_cases_btn"),
                    shape = RoundedCornerShape(10.dp),
                    color = ZemeniBgElevated,
                    border = BorderStroke(1.dp, ZemeniBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(ZemeniGold)
                        )
                        Text(
                            text = strings.casesButton,
                            style = MaterialTheme.typography.labelMedium,
                            color = ZemeniTextMain,
                        )
                    }
                }

                // Settings Button
                Surface(
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenSettings)
                        .testTag("open_settings_btn"),
                    shape = RoundedCornerShape(10.dp),
                    color = ZemeniGoldSoft,
                    border = BorderStroke(1.dp, ZemeniGoldBorder),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strings.settingsButton,
                            style = MaterialTheme.typography.labelMedium,
                            color = ZemeniGoldLight,
                        )
                    }
                }
            }

            // Compact Status & API Key Strip (Sync Status + 1-Tap API Key Test Modal)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isOnline) ZemeniCyanSoft else ZemeniGoldSoft,
                    border = BorderStroke(1.dp, if (isOnline) ZemeniCyanBorder else ZemeniGoldBorder),
                    modifier = Modifier.testTag("sync_status_badge"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (isOnline) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = if (isOnline) ZemeniSuccess else ZemeniGoldLight,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = if (isOnline) strings.syncOnlineLabel else strings.syncOfflineLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOnline) ZemeniCyanLight else ZemeniGoldLight,
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenApiKey)
                        .testTag("header_api_key_btn"),
                    shape = RoundedCornerShape(999.dp),
                    color = if (geminiApiKey.isNotBlank()) ZemeniGoldSoft else ZemeniBgElevated,
                    border = BorderStroke(1.dp, if (geminiApiKey.isNotBlank()) ZemeniGold else ZemeniBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = strings.apiKeyBarButton,
                            tint = if (geminiApiKey.isNotBlank()) ZemeniGoldLight else ZemeniCyanLight,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = maskedKeyLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (geminiApiKey.isNotBlank()) ZemeniGoldLight else ZemeniTextMain,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            HorizontalDivider(color = ZemeniBorder, thickness = 1.dp)
        }
    }
}

@Composable
private fun ZemeniTabStrip(
    strings: ZemeniStrings,
    selectedTab: ZemeniTab,
    workspaceSubView: WorkspaceSubView,
    onSelectTab: (ZemeniTab) -> Unit,
    onSelectSubView: (WorkspaceSubView) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Strictly 2 Primary Menus: (1) መዝገብ እና ውይይት  (2) Archives (ማህደር)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = ZemeniBgHeader.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, ZemeniBorder),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(
                    ZemeniTab.WORKSPACE to strings.navWorkspaceMenu,
                    ZemeniTab.ARCHIVES to strings.navArchivesMenu,
                ).forEach { (tab, label) ->
                    val active = tab == selectedTab
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectTab(tab) }
                            .testTag("tab_${tab.name.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) ZemeniGoldSoft else Color.Transparent,
                        border = if (active) BorderStroke(1.dp, ZemeniGoldBorder) else null,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) ZemeniGoldLight else ZemeniTextMuted,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Sub-view toggle inside Workspace (Decision Prep vs Legal Consultation Chat)
        if (selectedTab == ZemeniTab.WORKSPACE) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = ZemeniBgSurface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, ZemeniCyanBorder.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(
                        WorkspaceSubView.DECISION_PREP to strings.workspaceDecisionPrepSubtab,
                        WorkspaceSubView.DISCUSSION to strings.workspaceChatSubtab,
                    ).forEach { (sub, label) ->
                        val active = sub == workspaceSubView
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectSubView(sub) }
                                .testTag("subtab_${sub.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) ZemeniCyanSoft else Color.Transparent,
                            border = if (active) BorderStroke(1.dp, ZemeniCyanBorder) else null,
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) ZemeniCyanLight else ZemeniTextMuted,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
