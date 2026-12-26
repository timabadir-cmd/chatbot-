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
import android.os.Build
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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppLanguage
import com.example.data.model.DraftGrade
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
import com.example.ui.components.DraftVersionHistoryDialog
import com.example.ui.components.EthiopianDatePickerDialog
import com.example.ui.components.HearingRemindersDialog
import com.example.ui.components.QuickCitationsDialog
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
import com.example.ui.theme.ZemeniDanger
import com.example.ui.theme.ZemeniGold
import com.example.ui.theme.ZemeniGoldBorder
import com.example.ui.theme.ZemeniGoldLight
import com.example.ui.theme.ZemeniGoldSoft
import com.example.ui.theme.ZemeniOnGold
import com.example.ui.theme.ZemeniSuccess
import com.example.ui.theme.ZemeniTextMain
import com.example.ui.theme.ZemeniTextMuted
import com.example.ui.viewmodel.StreamLoadState
import com.example.ui.viewmodel.ZemeniTab
import com.example.ui.viewmodel.ZemeniViewModel
import com.example.util.CourtDecisionData
import com.example.util.CourtDecisionDocxExporter
import com.example.util.DocumentShareAndPrintHelper
import com.example.util.LockedPdfExporter
import com.example.util.LockedPdfPayload
import com.example.util.ZemeniNotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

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
    val cases = (casesLoad as? StreamLoadState.Success)?.data ?: uiState.offlineCachedCases
    val messages = (messagesLoad as? StreamLoadState.Success)?.data.orEmpty()
    val styleDocs = (styleDocsLoad as? StreamLoadState.Success)?.data ?: uiState.offlineCachedStyleDocs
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
    var showEthDatePicker by remember { mutableStateOf(false) }
    var showDraftHistory by remember { mutableStateOf(false) }
    var showRemindersDialog by remember { mutableStateOf(false) }
    var showCitationsDialog by remember { mutableStateOf(false) }

    // Notification Channel & Runtime Permission Access (Android 13+)
    val lifecycleOwner = LocalLifecycleOwner.current
    var notificationsEnabled by remember {
        mutableStateOf(ZemeniNotificationHelper.hasNotificationPermission(context))
    }
    var hasPromptedNotificationPermission by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        notificationsEnabled = ZemeniNotificationHelper.hasNotificationPermission(context)
    }

    LaunchedEffect(Unit) {
        ZemeniNotificationHelper.ensureChannel(context)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsEnabled = ZemeniNotificationHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(uiState.isPasscodeLocked) {
        if (!uiState.isPasscodeLocked &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !notificationsEnabled &&
            !hasPromptedNotificationPermission
        ) {
            hasPromptedNotificationPermission = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun requestNotificationAccess() {
        ZemeniNotificationHelper.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val runtimeGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!runtimeGranted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        ZemeniNotificationHelper.openAppNotificationSettings(context)
    }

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

    // Live counts for menu badges and style learning label
    val styleExemplarCount = remember(styleDocs, cases) {
        styleDocs.count { it.styleReference } +
            cases.count { it.draftGradeEnum() == DraftGrade.EXCELLENT && it.draft.isNotBlank() }
    }
    val archiveRecordsCount = remember(styleDocs, cases) {
        styleDocs.size + cases.count { it.archived }
    }

    // Navigate back cleanly to Workspace root tab
    BackHandler(enabled = uiState.selectedTab != ZemeniTab.WORKSPACE) {
        viewModel.selectTab(ZemeniTab.WORKSPACE)
    }

    // Surface snackbar notices while preserving errorMessage for inline dismissible banners
    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val workspaceSyncInfo = remember(uiState, cases) {
        viewModel.currentWorkspaceSyncInfo()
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

    val witnessPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(15)
    ) { uris ->
        viewModel.addWitnessImages(uris)
    }

    val plaintiffDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.addPlaintiffAttachments(context, uris)
    }

    val defendantDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.addDefendantAttachments(context, uris)
    }

    val witnessDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.addWitnessAttachments(context, uris)
    }

    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.transcribeAudioUri(context, uri)
        }
    }

    val supportedCaseUploadMimeTypes = remember {
        arrayOf(
            "text/plain",
            "text/markdown",
            "text/*",
            "application/pdf",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "image/*",
        )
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

    // Native Ethiopian Court Decision Word (.docx) Export via SAF
    var pendingDocxData by remember { mutableStateOf<CourtDecisionData?>(null) }
    val createDocxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(CourtDecisionDocxExporter.DOCX_MIME_TYPE)
    ) { uri ->
        val payload = pendingDocxData
        pendingDocxData = null
        if (uri != null && payload != null) {
            scope.launch {
                val ok = CourtDecisionDocxExporter.writeDocxToUri(context, uri, payload)
                viewModel.showNotice(
                    if (ok) strings.docxExportedNotice else strings.docxExportFailedNotice
                )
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
            floatingActionButton = {
                if (uiState.selectedTab == ZemeniTab.WORKSPACE && !uiState.isPasscodeLocked) {
                    FloatingActionButton(
                        onClick = ::onToggleVoice,
                        shape = RoundedCornerShape(16.dp),
                        containerColor = if (isRecording) ZemeniDanger else Color(0xFF34D399),
                        contentColor = ZemeniOnGold,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .testTag("workspace_voice_fab"),
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = if (isRecording) strings.stopSpeakingBtn else strings.speakNowBtn,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            },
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
                            // 3-CARD TOP MENU BAR (Screenshots 2 & 3)
                            ZemeniTabStrip(
                                strings = strings,
                                selectedTab = uiState.selectedTab,
                                chatCount = messages.size,
                                archiveCount = archiveRecordsCount,
                                hasPinLock = uiState.devicePasscode.isNotBlank(),
                                onSelectTab = viewModel::selectTab,
                            )

                            // ACTIVE PANEL
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                when (uiState.selectedTab) {
                                    ZemeniTab.WORKSPACE -> DecisionWorkspacePanel(
                                        strings = strings,
                                        language = uiState.language,
                                        activeCaseId = uiState.activeCaseId,
                                        meta = viewModel.activeCaseMeta(),
                                        styleExemplarCount = styleExemplarCount,
                                        plaintiffPleadings = uiState.plaintiffPleadingsInput,
                                        defendantPleadings = uiState.defendantPleadingsInput,
                                        witnessNotes = uiState.witnessNotesInput,
                                        plaintiffImages = uiState.plaintiffPendingImages,
                                        defendantImages = uiState.defendantPendingImages,
                                        witnessImages = uiState.witnessPendingImages,
                                        plaintiffDocs = uiState.plaintiffPendingDocs,
                                        defendantDocs = uiState.defendantPendingDocs,
                                        witnessDocs = uiState.witnessPendingDocs,
                                        voiceDictationTarget = uiState.voiceDictationTarget,
                                        isRecording = isRecording,
                                        isTranscribingAudio = uiState.isTranscribingAudio,
                                        isAssessingReadiness = uiState.isAssessingReadiness,
                                        caseReadiness = uiState.caseReadiness,
                                        draftText = uiState.draftEditorText,
                                        draftGrade = uiState.selectedDraftGrade,
                                        isCaseArchived = activeCase?.archived == true,
                                        refineInput = uiState.refineInput,
                                        refineTurns = uiState.draftRefineTurnsByCase[uiState.activeCaseId].orEmpty(),
                                        isGenerating = uiState.isGenerating && uiState.generatingTarget == ZemeniTab.WORKSPACE,
                                        isDirectDecisionGenerating = uiState.isDirectDecisionGenerating,
                                        isSpeaking = isSpeaking,
                                        errorMessage = uiState.errorMessage,
                                        onDismissError = viewModel::dismissError,
                                        onNewCaseClick = { showNewCaseDialog = true },
                                        onMetaChange = viewModel::updateActiveCaseMeta,
                                        onVoiceTargetChange = viewModel::setVoiceDictationTarget,
                                        onToggleVoice = ::onToggleVoice,
                                        onPickAudioFile = {
                                            audioFilePicker.launch(arrayOf("audio/*"))
                                        },
                                        onPlaintiffPleadingsChange = viewModel::onPlaintiffPleadingsChange,
                                        onDefendantPleadingsChange = viewModel::onDefendantPleadingsChange,
                                        onWitnessNotesChange = viewModel::onWitnessNotesChange,
                                        onPickPlaintiffPhotos = {
                                            plaintiffPhotoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onPickPlaintiffDocs = {
                                            plaintiffDocPicker.launch(supportedCaseUploadMimeTypes)
                                        },
                                        onRemovePlaintiffPhoto = viewModel::removePlaintiffImage,
                                        onRemovePlaintiffDoc = viewModel::removePlaintiffDoc,
                                        onPickDefendantPhotos = {
                                            defendantPhotoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onPickDefendantDocs = {
                                            defendantDocPicker.launch(supportedCaseUploadMimeTypes)
                                        },
                                        onRemoveDefendantPhoto = viewModel::removeDefendantImage,
                                        onRemoveDefendantDoc = viewModel::removeDefendantDoc,
                                        onPickWitnessPhotos = {
                                            witnessPhotoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onPickWitnessDocs = {
                                            witnessDocPicker.launch(supportedCaseUploadMimeTypes)
                                        },
                                        onRemoveWitnessPhoto = viewModel::removeWitnessImage,
                                        onRemoveWitnessDoc = viewModel::removeWitnessDoc,
                                        onAssessReadiness = {
                                            viewModel.assessCaseReadiness(context)
                                        },
                                        onPrepareDirectDecision = {
                                            viewModel.prepareDirectDecision(context)
                                        },
                                        onDraftTextChange = viewModel::onDraftEditorChange,
                                        onDraftGradeChange = viewModel::onDraftGradeChange,
                                        onSaveExcellentToArchives = viewModel::saveExcellentDraftToArchives,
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
                                        onExportDocx = {
                                            val data = viewModel.buildCurrentCourtDecisionData()
                                            pendingDocxData = data
                                            createDocxLauncher.launch(
                                                CourtDecisionDocxExporter.suggestedFileName(data.caseNumber)
                                            )
                                        },
                                        onExportLockedPdf = {
                                            pendingPdfPayload = viewModel.buildCurrentDraftPdfPayload()
                                            createPdfLauncher.launch("zemeni_locked_draft.pdf")
                                        },
                                        onOpenWordSheet = {
                                            wordSheetDoc = (activeCase?.title ?: strings.draftCardTitle) to uiState.draftEditorText
                                        },
                                        onSaveDraft = viewModel::saveDraft,
                                        onOpenFullChat = { prompt ->
                                            if (!prompt.isNullOrBlank()) {
                                                viewModel.selectTab(ZemeniTab.CHAT)
                                                viewModel.sendChatMessage(context, overridePrompt = prompt)
                                            } else {
                                                viewModel.selectTab(ZemeniTab.CHAT)
                                            }
                                        },
                                        enhanceDocumentScan = uiState.enhanceDocumentScan,
                                        preparedPhotoCount = uiState.preparedPhotoCount,
                                        canUndoDraft = uiState.canUndoDraft,
                                        canRedoDraft = uiState.canRedoDraft,
                                        reminderCount = uiState.hearingReminders.size,
                                        onToggleEnhanceScan = viewModel::toggleEnhanceDocumentScan,
                                        onOpenEthDatePicker = { showEthDatePicker = true },
                                        onOpenReminders = { showRemindersDialog = true },
                                        onUndoDraft = viewModel::undoDraft,
                                        onRedoDraft = viewModel::redoDraft,
                                        onOpenHistory = { showDraftHistory = true },
                                        onOpenCitations = { showCitationsDialog = true },
                                        onShareDocx = {
                                            val data = viewModel.buildCurrentCourtDecisionData()
                                            scope.launch {
                                                val ok = DocumentShareAndPrintHelper.shareCourtDocx(
                                                    context = context,
                                                    data = data,
                                                    chooserTitle = strings.shareDocxBtn,
                                                )
                                                if (!ok) {
                                                    snackbarHostState.showSnackbar(strings.shareFailedNotice)
                                                }
                                            }
                                        },
                                        onSharePdf = {
                                            val payload = viewModel.buildCurrentDraftPdfPayload()
                                            scope.launch {
                                                val ok = DocumentShareAndPrintHelper.shareLockedPdf(
                                                    context = context,
                                                    payload = payload,
                                                    chooserTitle = strings.sharePdfBtn,
                                                )
                                                if (!ok) {
                                                    snackbarHostState.showSnackbar(strings.shareFailedNotice)
                                                }
                                            }
                                        },
                                        onPrintPdf = {
                                            val payload = viewModel.buildCurrentDraftPdfPayload()
                                            scope.launch {
                                                val ok = DocumentShareAndPrintHelper.printLockedPdf(
                                                    context = context,
                                                    payload = payload,
                                                )
                                                if (!ok) {
                                                    snackbarHostState.showSnackbar(strings.printFailedNotice)
                                                }
                                            }
                                        },
                                    )

                                    ZemeniTab.CHAT -> ChatPanel(
                                        strings = strings,
                                        messages = messages,
                                        chatInput = uiState.chatInput,
                                        pendingImages = uiState.chatPendingImages,
                                        isGenerating = uiState.isGenerating && uiState.generatingTarget == ZemeniTab.CHAT,
                                        streamingText = uiState.streamingChatText,
                                        isRecording = isRecording,
                                        isSpeaking = isSpeaking,
                                        workspaceSyncInfo = workspaceSyncInfo,
                                        errorMessage = uiState.errorMessage,
                                        onDismissError = viewModel::dismissError,
                                        onBackToWorkspace = { viewModel.selectTab(ZemeniTab.WORKSPACE) },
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

                                    ZemeniTab.ARCHIVES -> Column(modifier = Modifier.fillMaxSize()) {
                                        if (!uiState.errorMessage.isNullOrBlank()) {
                                            InlineErrorBanner(
                                                message = uiState.errorMessage.orEmpty(),
                                                dismissLabel = strings.dismissErrorLabel,
                                                onDismiss = viewModel::dismissError,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            )
                                        }
                                        ArchivesPanel(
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
                                            viewModel.selectTab(ZemeniTab.WORKSPACE)
                                        },
                                        styleGuideText = uiState.styleGuideText,
                                        onStyleGuideChange = viewModel::onStyleGuideChange,
                                        onSaveStyleGuide = viewModel::saveStyleGuide,
                                        onLearnStyleAi = viewModel::learnStyleWithAi,
                                        onOpenLegalSearch = { showLegalSearchDialog = true },
                                        )
                                    }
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
            notificationsEnabled = notificationsEnabled,
            isSwitchingAccount = isSwitchingAccount,
            switchAccountError = switchAccountError,
            onDismiss = { showSettingsDialog = false },
            onTestConnection = { candidateKey ->
                viewModel.testGeminiConnection(candidateKey)
            },
            onSetPasscode = viewModel::setDevicePasscode,
            onRequestNotificationPermission = ::requestNotificationAccess,
            onOpenNotificationSettings = {
                ZemeniNotificationHelper.ensureChannel(context)
                ZemeniNotificationHelper.openAppNotificationSettings(context)
            },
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
            exportDocxLabel = strings.exportDocxButton,
            shareLabel = strings.shareDocxBtn,
            printLabel = strings.printButton,
            onExportDocx = {
                val data = viewModel.buildCourtDecisionDataFromText(title, content)
                pendingDocxData = data
                createDocxLauncher.launch(
                    CourtDecisionDocxExporter.suggestedFileName(data.caseNumber)
                )
            },
            onShareDocx = {
                val data = viewModel.buildCourtDecisionDataFromText(title, content)
                scope.launch {
                    val ok = DocumentShareAndPrintHelper.shareCourtDocx(
                        context = context,
                        data = data,
                        chooserTitle = strings.shareDocxBtn,
                    )
                    if (!ok) snackbarHostState.showSnackbar(strings.shareFailedNotice)
                }
            },
            onPrint = {
                val payload = LockedPdfPayload(
                    courtName = uiState.courtName,
                    title = title,
                    caseType = activeCase?.category.orEmpty(),
                    documentLabel = uiState.selectedDraftType.name,
                    gradeBadge = uiState.selectedDraftGrade.name,
                    bodyText = content,
                )
                scope.launch {
                    val ok = DocumentShareAndPrintHelper.printLockedPdf(
                        context = context,
                        payload = payload,
                    )
                    if (!ok) snackbarHostState.showSnackbar(strings.printFailedNotice)
                }
            },
            onDismiss = { wordSheetDoc = null },
        )
    }

    if (showEthDatePicker) {
        val currentMeta = viewModel.activeCaseMeta()
        EthiopianDatePickerDialog(
            initialRawDate = currentMeta.ethiopianDate,
            language = uiState.language,
            strings = strings,
            onDismiss = { showEthDatePicker = false },
            onSelectDate = { picked ->
                viewModel.updateActiveCaseMeta(currentMeta.copy(ethiopianDate = picked.formatted()))
                showEthDatePicker = false
            },
        )
    }

    if (showDraftHistory) {
        val versions = remember(uiState.draftHistoryRevision, uiState.activeCaseId) {
            viewModel.activeDraftHistory()
        }
        val activeIdx = remember(uiState.draftHistoryRevision, uiState.activeCaseId) {
            viewModel.activeDraftHistoryIndex()
        }
        DraftVersionHistoryDialog(
            versions = versions,
            currentIndex = activeIdx,
            strings = strings,
            onRestore = { idx ->
                viewModel.restoreDraftVersion(idx)
                showDraftHistory = false
            },
            onDismiss = { showDraftHistory = false },
        )
    }

    if (showRemindersDialog) {
        HearingRemindersDialog(
            reminders = uiState.hearingReminders,
            defaultCaseNumber = viewModel.activeCaseMeta().fileNumber.ifBlank { activeCase?.title.orEmpty() },
            language = uiState.language,
            strings = strings,
            onAddReminder = { caseNo, ethDate, hour24, minute, note ->
                viewModel.addHearingReminder(caseNo, ethDate, hour24, minute, note)
            },
            onDeleteReminder = viewModel::deleteHearingReminder,
            onDismiss = { showRemindersDialog = false },
        )
    }

    if (showCitationsDialog) {
        QuickCitationsDialog(
            language = uiState.language,
            strings = strings,
            onInsert = { snippet ->
                viewModel.insertSnippetIntoDraft(snippet)
                showCitationsDialog = false
            },
            onCopy = { snippet -> copyToClipboard(snippet) },
            onDismiss = { showCitationsDialog = false },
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
    chatCount: Int,
    archiveCount: Int,
    hasPinLock: Boolean,
    onSelectTab: (ZemeniTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val chatSubtitle = String.format(Locale.getDefault(), strings.navChatSubtitleFormat, chatCount)
        val archiveSubtitle = String.format(Locale.getDefault(), strings.navArchivesSubtitleFormat, archiveCount)

        listOf(
            Triple(ZemeniTab.WORKSPACE, strings.navWorkspaceMenu, strings.navWorkspaceSubtitle),
            Triple(ZemeniTab.CHAT, strings.navChatMenu, chatSubtitle),
            Triple(ZemeniTab.ARCHIVES, strings.navArchivesMenu, archiveSubtitle),
        ).forEach { (tab, title, subtitle) ->
            val active = tab == selectedTab
            val icon = when (tab) {
                ZemeniTab.WORKSPACE -> Icons.Filled.Gavel
                ZemeniTab.CHAT -> Icons.AutoMirrored.Filled.Chat
                ZemeniTab.ARCHIVES -> Icons.Filled.Archive
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 58.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectTab(tab) }
                    .testTag("tab_${tab.name.lowercase()}"),
                shape = RoundedCornerShape(14.dp),
                color = if (active) ZemeniGoldSoft else ZemeniBgHeader.copy(alpha = 0.90f),
                border = BorderStroke(
                    width = if (active) 1.5.dp else 1.dp,
                    color = if (active) ZemeniGold else ZemeniBorder,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (active) ZemeniGoldLight else ZemeniTextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) ZemeniGoldLight else ZemeniTextMain,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (tab == ZemeniTab.ARCHIVES && hasPinLock) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = strings.passcodeActiveBadge,
                                    tint = ZemeniGoldLight,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = ZemeniTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
