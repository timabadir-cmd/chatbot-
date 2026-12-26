package com.example.ui.i18n

import com.example.data.model.AppLanguage

data class CoreZemeniStrings(
    val appTitle: String,
    val defaultTagline: String,
    val noCaseSelected: String,
    val casesButton: String,
    val settingsButton: String,
    val tabChat: String,
    val menuDraftPrep: String,
    val tabSummary: String,
    val tabDraft: String,
    val menuRegistryOffice: String,
    val tabArchives: String,
    val tabStyle: String,
    val quickSummarizeChip: String,
    val quickIssuesChip: String,
    val quickDraftChip: String,
    val quickSummarizePrompt: String,
    val quickIssuesPrompt: String,
    val quickDraftPrompt: String,
    val photoButton: String,
    val voiceButton: String,
    val stopVoiceButton: String,
    val sendButton: String,
    val chatInputHint: String,
    val readAloudButton: String,
    val stopReadingButton: String,
    val toSummaryButton: String,
    val toDraftButton: String,
    val copyButton: String,
    val copiedNotice: String,
    val thinkingStatus: String,
    val summaryCardTitle: String,
    val addPhotosButton: String,
    val aiSummarizeButton: String,
    val saveButton: String,
    val summaryNotice: String,
    val rawPleadingsHint: String,
    val savedSummaryLabel: String,
    val summaryEditorHint: String,
    val draftCardTitle: String,
    val rulingOption: String,
    val judgmentOption: String,
    val generateDraftButton: String,
    val exportTxtButton: String,
    val draftNotice: String,
    val draftEditorHint: String,
    val styleCardTitle: String,
    val uploadDocsButton: String,
    val learnStyleButton: String,
    val styleNotice: String,
    val learnedStyleLabel: String,
    val styleEditorHint: String,
    val saveGuideButton: String,
    val removeButton: String,
    val newCaseButton: String,
    val exportJsonButton: String,
    val importJsonButton: String,
    val exportCaseTxtButton: String,
    val newCaseDialogTitle: String,
    val caseTitleLabel: String,
    val caseCategoryLabel: String,
    val defaultCaseTitle: String,
    val defaultCaseCategory: String,
    val createButton: String,
    val cancelButton: String,
    val deleteCaseTitle: String,
    val deleteButton: String,
    val settingsTitle: String,
    val languageLabel: String,
    val modelLabel: String,
    val modelHydrogenLabel: String,
    val modelFlashLiteLabel: String,
    val modelFlashLabel: String,
    val courtNameLabel: String,
    val courtNameHint: String,
    val accountLabel: String,
    val signOutButton: String,
    val closeButton: String,
    val saveSettingsButton: String,
    val signInTitle: String,
    val signInSubtitle: String,
    val signInButton: String,
    val welcomeMessage: String,
    val emptyChatTitle: String,
    val emptyChatSubtitle: String,
    val emptyDocsHint: String,
    val needDocWarning: String,
    val needInputWarning: String,
    val savedNotice: String,
    val importedNoticePrefix: String,
    val voiceUnavailableNotice: String,
    val micPermissionDeniedNotice: String,
    val ttsUnavailableNotice: String,
    val timeoutErrorNotice: String,
    val archivesCardTitle: String,
    val archivesSubtitle: String,
    val bulkUploadButton: String,
    val pasteTextButton: String,
    val pasteDialogTitle: String,
    val docTitleLabel: String,
    val docContentLabel: String,
    val docContentHint: String,
    val caseTypeLabel: String,
    val styleRefToggleLabel: String,
    val styleRefBadge: String,
    val searchArchivesHint: String,
    val allCaseTypesFilter: String,
    val caseTypeOptions: List<String>,
    val liveLearningTitle: String,
    val liveLearningCountFormat: String,
    val emptyArchivesHint: String,
    val archiveCurrentCaseButton: String,
    val archivedCaseBadge: String,
    val exportLockedPdfButton: String,
    val pdfExportedNotice: String,
    val importingFilesNotice: String,
    val draftViewModeLabel: String,
    val draftEditModeLabel: String,
    val draftGradeTitle: String,
    val gradeBadLabel: String,
    val gradeGoodLabel: String,
    val gradeExcellentLabel: String,
    val gradeExcellentNote: String,
    val refineChatTitle: String,
    val refineChatSubtitle: String,
    val refineInputHint: String,
    val refineSendButton: String,
    val refineQuickParagraph: String,
    val refineQuickFacts: String,
    val refineQuickOrders: String,
    val refineAppliedPrefix: String,
    val needDraftFirstNotice: String,
    val legalSearchButton: String,
    val legalSearchModalTitle: String,
    val legalSearchScopeAll: String,
    val legalSearchScopeCassation: String,
    val legalSearchScopeLaw: String,
    val legalSearchQueryHint: String,
    val legalSearchSiteHint: String,
    val legalSearchLocalSectionFormat: String,
    val legalSearchEnterQueryHint: String,
    val legalSearchNoLocalMatch: String,
    val legalSearchOpenRecordBtn: String,
    val legalSearchSendToChatBtn: String,
    val legalSearchOnlineSectionTitle: String,
    val legalSearchBuiltQueryPrefix: String,
    val legalSearchGoogleWebBtn: String,
    val legalSearchAskZemeniChatBtn: String,
    val legalSearchChatPromptFormat: String,
    val legalSearchLocalChatPromptFormat: String,
    val legalSearchDisclaimer: String,
    val wordSheetCloseBtn: String,
    val wordSheetOpenButton: String,
    val browserUnavailableNotice: String,
    val exportFailedNotice: String,
    val voiceReaderTitle: String,
    val voiceNameLabel: String,
    val voiceStatusLabel: String,
    val voiceChunkProgressFormat: String,
    val voiceStatusIdle: String,
    val voiceStatusLoading: String,
    val voiceStatusPlaying: String,
    val voiceStatusPaused: String,
    val voiceStatusStopped: String,
    val voiceStatusError: String,
    val voicePlayBtn: String,
    val voiceReplayBtn: String,
    val voicePauseBtn: String,
    val voiceResumeBtn: String,
    val voicePrevBtn: String,
    val voiceNextBtn: String,
    val voiceStopBtn: String,
    val voiceChunksTitle: String,
    val voiceChatSourceTitle: String,
    val voiceDraftSourceTitle: String,
    val voiceExpandReaderDesc: String,
)

data class WorkspaceZemeniStrings(
    val switchAccountButton: String,
    val authChooseAccountButton: String,
    val authMultiAccountHint: String,
    val recentAccountsLabel: String,
    val activeAccountBadge: String,
    val geminiApiKeyLabel: String,
    val geminiApiKeyHint: String,
    val geminiApiKeyHelp: String,
    val clearApiKeyButton: String,
    val voiceEnterApiKeyBtn: String,
    val navWorkspaceMenu: String,
    val navWorkspaceSubtitle: String,
    val navChatMenu: String,
    val navChatSubtitleFormat: String,
    val navArchivesMenu: String,
    val navArchivesSubtitleFormat: String,
    val newCasePillBtn: String,
    val caseMetadataTitle: String,
    val docketNumberLabel: String,
    val docketNumberHint: String,
    val ethDateLabel: String,
    val ethDateHint: String,
    val caseDecisionTypeLabel: String,
    val templateAppealLabel: String,
    val templateDirectLabel: String,
    val templateRulingLabel: String,
    val judgesLabel: String,
    val judgesHint: String,
    val quickAddJudgesLabel: String,
    val judgeDirectionLabel: String,
    val judgeDirectionHint: String,
    val voiceDictationTitle: String,
    val voiceTargetJudgeBtn: String,
    val voiceTargetPlaintiffBtn: String,
    val voiceTargetDefendantBtn: String,
    val speakNowBtn: String,
    val stopSpeakingBtn: String,
    val audioFileToTextBtn: String,
    val transcribingAudioNotice: String,
    val plaintiffPhotosTitle: String,
    val plaintiffPhotosSubtitle: String,
    val plaintiffPleadingsHint: String,
    val defendantPhotosTitle: String,
    val defendantPhotosSubtitle: String,
    val defendantPleadingsHint: String,
    val witnessDocsTitle: String,
    val witnessDocsSubtitle: String,
    val witnessNotesHint: String,
    val selectMultiplePhotosBtn: String,
    val selectDocumentsBtn: String,
    val selectedPhotosCountFormat: String,
    val selectedDocsCountFormat: String,
    val readinessSectionTitle: String,
    val readinessSectionSubtitle: String,
    val readinessActionBtn: String,
    val readinessAssessingNotice: String,
    val readinessScoreFormat: String,
    val readinessSuggestedTypeLabel: String,
    val applySuggestedTypeBtn: String,
    val readinessMissingDocsLabel: String,
    val styleLearningLiveFormat: String,
    val prepareDirectDecisionBtn: String,
    val directDecisionGeneratingNotice: String,
    val generatedDraftHeader: String,
    val generatedDraftEmptyGuide: String,
    val assistantCardTitle: String,
    val assistantCardSubtitleFormat: String,
    val openFullChatBtn: String,
    val apiKeyBarButton: String,
    val apiKeyModalTitle: String,
    val testConnectionButton: String,
    val testingConnectionLabel: String,
    val connectionSuccessFormat: String,
    val connectionFailedPrefix: String,
    val syncOnlineLabel: String,
    val syncOfflineLabel: String,
    val passcodeTitle: String,
    val passcodeUnlockHint: String,
    val passcodeEnterButton: String,
    val passcodeForgotFallback: String,
    val passcodeWrongNotice: String,
    val passcodeSettingsLabel: String,
    val passcodePinHint: String,
    val passcodeSetButton: String,
    val passcodeClearButton: String,
    val passcodeActiveBadge: String,
    val passcodeInvalidFormatNotice: String,
    val saveToArchiveMenuBtn: String,
    val savedToArchivesSuccessNotice: String,
    val savedToArchivesBadge: String,
    val chatWorkspaceSyncFormat: String,
    val chatWorkspaceSyncEmpty: String,
    val chatBackToWorkspaceBtn: String,
    val chatDraftSyncedBadge: String,
    val chatAnalyzeWorkspacePhotosChip: String,
    val chatAnalyzeWorkspacePhotosPrompt: String,
    val chatReviewDraftChip: String,
    val chatReviewDraftPrompt: String,
    val notificationsLabel: String,
    val notificationsEnabledBadge: String,
    val notificationsAllowBtn: String,
    val notificationsOpenSettingsBtn: String,
    val notificationDecisionReadyTitle: String,
    val notificationDecisionReadyBodyFormat: String,
    val dismissErrorLabel: String,
    val exportDocxButton: String,
    val docxExportedNotice: String,
    val docxExportFailedNotice: String,
    val sidebarSearchHint: String,
    val sidebarCasesCountFormat: String,
    val chatUserLabel: String,
    val shareButton: String,
    val printButton: String,
    val shareDocxBtn: String,
    val sharePdfBtn: String,
    val shareFailedNotice: String,
    val printFailedNotice: String,
    val scanEnhanceLabel: String,
    val scanEnhanceHint: String,
    val photosPreparedBadgeFormat: String,
    val ethDatePickerTitle: String,
    val ethDateApplyBtn: String,
    val ethDateTodayBtn: String,
    val undoBtn: String,
    val redoBtn: String,
    val historyBtn: String,
    val historyDialogTitle: String,
    val historyEmptyLabel: String,
    val historyRestoreBtn: String,
    val historyRestoredNotice: String,
    val historyWordsFormat: String,
    val remindersBtn: String,
    val remindersDialogTitle: String,
    val reminderAddBtn: String,
    val reminderEmptyLabel: String,
    val reminderNoteHint: String,
    val reminderTimeLabel: String,
    val reminderSavedNotice: String,
    val reminderDeletedNotice: String,
    val citationsBtn: String,
    val citationsDialogTitle: String,
    val citationsInsertBtn: String,
    val citationsInsertedNotice: String,
    val offlineCacheLoadedNotice: String,
)

data class ZemeniStrings(
    val core: CoreZemeniStrings,
    val workspace: WorkspaceZemeniStrings,
) {
    val appTitle get() = core.appTitle
    val defaultTagline get() = core.defaultTagline
    val noCaseSelected get() = core.noCaseSelected
    val casesButton get() = core.casesButton
    val settingsButton get() = core.settingsButton
    val tabChat get() = core.tabChat
    val menuDraftPrep get() = core.menuDraftPrep
    val tabSummary get() = core.tabSummary
    val tabDraft get() = core.tabDraft
    val menuRegistryOffice get() = core.menuRegistryOffice
    val tabArchives get() = core.tabArchives
    val tabStyle get() = core.tabStyle
    val quickSummarizeChip get() = core.quickSummarizeChip
    val quickIssuesChip get() = core.quickIssuesChip
    val quickDraftChip get() = core.quickDraftChip
    val quickSummarizePrompt get() = core.quickSummarizePrompt
    val quickIssuesPrompt get() = core.quickIssuesPrompt
    val quickDraftPrompt get() = core.quickDraftPrompt
    val photoButton get() = core.photoButton
    val voiceButton get() = core.voiceButton
    val stopVoiceButton get() = core.stopVoiceButton
    val sendButton get() = core.sendButton
    val chatInputHint get() = core.chatInputHint
    val readAloudButton get() = core.readAloudButton
    val stopReadingButton get() = core.stopReadingButton
    val toSummaryButton get() = core.toSummaryButton
    val toDraftButton get() = core.toDraftButton
    val copyButton get() = core.copyButton
    val copiedNotice get() = core.copiedNotice
    val thinkingStatus get() = core.thinkingStatus
    val summaryCardTitle get() = core.summaryCardTitle
    val addPhotosButton get() = core.addPhotosButton
    val aiSummarizeButton get() = core.aiSummarizeButton
    val saveButton get() = core.saveButton
    val summaryNotice get() = core.summaryNotice
    val rawPleadingsHint get() = core.rawPleadingsHint
    val savedSummaryLabel get() = core.savedSummaryLabel
    val summaryEditorHint get() = core.summaryEditorHint
    val draftCardTitle get() = core.draftCardTitle
    val rulingOption get() = core.rulingOption
    val judgmentOption get() = core.judgmentOption
    val generateDraftButton get() = core.generateDraftButton
    val exportTxtButton get() = core.exportTxtButton
    val draftNotice get() = core.draftNotice
    val draftEditorHint get() = core.draftEditorHint
    val styleCardTitle get() = core.styleCardTitle
    val uploadDocsButton get() = core.uploadDocsButton
    val learnStyleButton get() = core.learnStyleButton
    val styleNotice get() = core.styleNotice
    val learnedStyleLabel get() = core.learnedStyleLabel
    val styleEditorHint get() = core.styleEditorHint
    val saveGuideButton get() = core.saveGuideButton
    val removeButton get() = core.removeButton
    val newCaseButton get() = core.newCaseButton
    val exportJsonButton get() = core.exportJsonButton
    val importJsonButton get() = core.importJsonButton
    val exportCaseTxtButton get() = core.exportCaseTxtButton
    val newCaseDialogTitle get() = core.newCaseDialogTitle
    val caseTitleLabel get() = core.caseTitleLabel
    val caseCategoryLabel get() = core.caseCategoryLabel
    val defaultCaseTitle get() = core.defaultCaseTitle
    val defaultCaseCategory get() = core.defaultCaseCategory
    val createButton get() = core.createButton
    val cancelButton get() = core.cancelButton
    val deleteCaseTitle get() = core.deleteCaseTitle
    val deleteButton get() = core.deleteButton
    val settingsTitle get() = core.settingsTitle
    val languageLabel get() = core.languageLabel
    val modelLabel get() = core.modelLabel
    val modelHydrogenLabel get() = core.modelHydrogenLabel
    val modelFlashLiteLabel get() = core.modelFlashLiteLabel
    val modelFlashLabel get() = core.modelFlashLabel
    val courtNameLabel get() = core.courtNameLabel
    val courtNameHint get() = core.courtNameHint
    val accountLabel get() = core.accountLabel
    val signOutButton get() = core.signOutButton
    val closeButton get() = core.closeButton
    val saveSettingsButton get() = core.saveSettingsButton
    val signInTitle get() = core.signInTitle
    val signInSubtitle get() = core.signInSubtitle
    val signInButton get() = core.signInButton
    val welcomeMessage get() = core.welcomeMessage
    val emptyChatTitle get() = core.emptyChatTitle
    val emptyChatSubtitle get() = core.emptyChatSubtitle
    val emptyDocsHint get() = core.emptyDocsHint
    val needDocWarning get() = core.needDocWarning
    val needInputWarning get() = core.needInputWarning
    val savedNotice get() = core.savedNotice
    val importedNoticePrefix get() = core.importedNoticePrefix
    val voiceUnavailableNotice get() = core.voiceUnavailableNotice
    val micPermissionDeniedNotice get() = core.micPermissionDeniedNotice
    val ttsUnavailableNotice get() = core.ttsUnavailableNotice
    val timeoutErrorNotice get() = core.timeoutErrorNotice
    val archivesCardTitle get() = core.archivesCardTitle
    val archivesSubtitle get() = core.archivesSubtitle
    val bulkUploadButton get() = core.bulkUploadButton
    val pasteTextButton get() = core.pasteTextButton
    val pasteDialogTitle get() = core.pasteDialogTitle
    val docTitleLabel get() = core.docTitleLabel
    val docContentLabel get() = core.docContentLabel
    val docContentHint get() = core.docContentHint
    val caseTypeLabel get() = core.caseTypeLabel
    val styleRefToggleLabel get() = core.styleRefToggleLabel
    val styleRefBadge get() = core.styleRefBadge
    val searchArchivesHint get() = core.searchArchivesHint
    val allCaseTypesFilter get() = core.allCaseTypesFilter
    val caseTypeOptions get() = core.caseTypeOptions
    val liveLearningTitle get() = core.liveLearningTitle
    val liveLearningCountFormat get() = core.liveLearningCountFormat
    val emptyArchivesHint get() = core.emptyArchivesHint
    val archiveCurrentCaseButton get() = core.archiveCurrentCaseButton
    val archivedCaseBadge get() = core.archivedCaseBadge
    val exportLockedPdfButton get() = core.exportLockedPdfButton
    val pdfExportedNotice get() = core.pdfExportedNotice
    val importingFilesNotice get() = core.importingFilesNotice
    val draftViewModeLabel get() = core.draftViewModeLabel
    val draftEditModeLabel get() = core.draftEditModeLabel
    val draftGradeTitle get() = core.draftGradeTitle
    val gradeBadLabel get() = core.gradeBadLabel
    val gradeGoodLabel get() = core.gradeGoodLabel
    val gradeExcellentLabel get() = core.gradeExcellentLabel
    val gradeExcellentNote get() = core.gradeExcellentNote
    val refineChatTitle get() = core.refineChatTitle
    val refineChatSubtitle get() = core.refineChatSubtitle
    val refineInputHint get() = core.refineInputHint
    val refineSendButton get() = core.refineSendButton
    val refineQuickParagraph get() = core.refineQuickParagraph
    val refineQuickFacts get() = core.refineQuickFacts
    val refineQuickOrders get() = core.refineQuickOrders
    val refineAppliedPrefix get() = core.refineAppliedPrefix
    val needDraftFirstNotice get() = core.needDraftFirstNotice
    val legalSearchButton get() = core.legalSearchButton
    val legalSearchModalTitle get() = core.legalSearchModalTitle
    val legalSearchScopeAll get() = core.legalSearchScopeAll
    val legalSearchScopeCassation get() = core.legalSearchScopeCassation
    val legalSearchScopeLaw get() = core.legalSearchScopeLaw
    val legalSearchQueryHint get() = core.legalSearchQueryHint
    val legalSearchSiteHint get() = core.legalSearchSiteHint
    val legalSearchLocalSectionFormat get() = core.legalSearchLocalSectionFormat
    val legalSearchEnterQueryHint get() = core.legalSearchEnterQueryHint
    val legalSearchNoLocalMatch get() = core.legalSearchNoLocalMatch
    val legalSearchOpenRecordBtn get() = core.legalSearchOpenRecordBtn
    val legalSearchSendToChatBtn get() = core.legalSearchSendToChatBtn
    val legalSearchOnlineSectionTitle get() = core.legalSearchOnlineSectionTitle
    val legalSearchBuiltQueryPrefix get() = core.legalSearchBuiltQueryPrefix
    val legalSearchGoogleWebBtn get() = core.legalSearchGoogleWebBtn
    val legalSearchAskZemeniChatBtn get() = core.legalSearchAskZemeniChatBtn
    val legalSearchChatPromptFormat get() = core.legalSearchChatPromptFormat
    val legalSearchLocalChatPromptFormat get() = core.legalSearchLocalChatPromptFormat
    val legalSearchDisclaimer get() = core.legalSearchDisclaimer
    val wordSheetCloseBtn get() = core.wordSheetCloseBtn
    val wordSheetOpenButton get() = core.wordSheetOpenButton
    val browserUnavailableNotice get() = core.browserUnavailableNotice
    val exportFailedNotice get() = core.exportFailedNotice
    val voiceReaderTitle get() = core.voiceReaderTitle
    val voiceNameLabel get() = core.voiceNameLabel
    val voiceStatusLabel get() = core.voiceStatusLabel
    val voiceChunkProgressFormat get() = core.voiceChunkProgressFormat
    val voiceStatusIdle get() = core.voiceStatusIdle
    val voiceStatusLoading get() = core.voiceStatusLoading
    val voiceStatusPlaying get() = core.voiceStatusPlaying
    val voiceStatusPaused get() = core.voiceStatusPaused
    val voiceStatusStopped get() = core.voiceStatusStopped
    val voiceStatusError get() = core.voiceStatusError
    val voicePlayBtn get() = core.voicePlayBtn
    val voiceReplayBtn get() = core.voiceReplayBtn
    val voicePauseBtn get() = core.voicePauseBtn
    val voiceResumeBtn get() = core.voiceResumeBtn
    val voicePrevBtn get() = core.voicePrevBtn
    val voiceNextBtn get() = core.voiceNextBtn
    val voiceStopBtn get() = core.voiceStopBtn
    val voiceChunksTitle get() = core.voiceChunksTitle
    val voiceChatSourceTitle get() = core.voiceChatSourceTitle
    val voiceDraftSourceTitle get() = core.voiceDraftSourceTitle
    val voiceExpandReaderDesc get() = core.voiceExpandReaderDesc

    val switchAccountButton get() = workspace.switchAccountButton
    val authChooseAccountButton get() = workspace.authChooseAccountButton
    val authMultiAccountHint get() = workspace.authMultiAccountHint
    val recentAccountsLabel get() = workspace.recentAccountsLabel
    val activeAccountBadge get() = workspace.activeAccountBadge
    val geminiApiKeyLabel get() = workspace.geminiApiKeyLabel
    val geminiApiKeyHint get() = workspace.geminiApiKeyHint
    val geminiApiKeyHelp get() = workspace.geminiApiKeyHelp
    val clearApiKeyButton get() = workspace.clearApiKeyButton
    val voiceEnterApiKeyBtn get() = workspace.voiceEnterApiKeyBtn
    val navWorkspaceMenu get() = workspace.navWorkspaceMenu
    val navWorkspaceSubtitle get() = workspace.navWorkspaceSubtitle
    val navChatMenu get() = workspace.navChatMenu
    val navChatSubtitleFormat get() = workspace.navChatSubtitleFormat
    val navArchivesMenu get() = workspace.navArchivesMenu
    val navArchivesSubtitleFormat get() = workspace.navArchivesSubtitleFormat
    val newCasePillBtn get() = workspace.newCasePillBtn
    val caseMetadataTitle get() = workspace.caseMetadataTitle
    val docketNumberLabel get() = workspace.docketNumberLabel
    val docketNumberHint get() = workspace.docketNumberHint
    val ethDateLabel get() = workspace.ethDateLabel
    val ethDateHint get() = workspace.ethDateHint
    val caseDecisionTypeLabel get() = workspace.caseDecisionTypeLabel
    val templateAppealLabel get() = workspace.templateAppealLabel
    val templateDirectLabel get() = workspace.templateDirectLabel
    val templateRulingLabel get() = workspace.templateRulingLabel
    val judgesLabel get() = workspace.judgesLabel
    val judgesHint get() = workspace.judgesHint
    val quickAddJudgesLabel get() = workspace.quickAddJudgesLabel
    val judgeDirectionLabel get() = workspace.judgeDirectionLabel
    val judgeDirectionHint get() = workspace.judgeDirectionHint
    val voiceDictationTitle get() = workspace.voiceDictationTitle
    val voiceTargetJudgeBtn get() = workspace.voiceTargetJudgeBtn
    val voiceTargetPlaintiffBtn get() = workspace.voiceTargetPlaintiffBtn
    val voiceTargetDefendantBtn get() = workspace.voiceTargetDefendantBtn
    val speakNowBtn get() = workspace.speakNowBtn
    val stopSpeakingBtn get() = workspace.stopSpeakingBtn
    val audioFileToTextBtn get() = workspace.audioFileToTextBtn
    val transcribingAudioNotice get() = workspace.transcribingAudioNotice
    val plaintiffPhotosTitle get() = workspace.plaintiffPhotosTitle
    val plaintiffPhotosSubtitle get() = workspace.plaintiffPhotosSubtitle
    val plaintiffPleadingsHint get() = workspace.plaintiffPleadingsHint
    val defendantPhotosTitle get() = workspace.defendantPhotosTitle
    val defendantPhotosSubtitle get() = workspace.defendantPhotosSubtitle
    val defendantPleadingsHint get() = workspace.defendantPleadingsHint
    val witnessDocsTitle get() = workspace.witnessDocsTitle
    val witnessDocsSubtitle get() = workspace.witnessDocsSubtitle
    val witnessNotesHint get() = workspace.witnessNotesHint
    val selectMultiplePhotosBtn get() = workspace.selectMultiplePhotosBtn
    val selectDocumentsBtn get() = workspace.selectDocumentsBtn
    val selectedPhotosCountFormat get() = workspace.selectedPhotosCountFormat
    val selectedDocsCountFormat get() = workspace.selectedDocsCountFormat
    val readinessSectionTitle get() = workspace.readinessSectionTitle
    val readinessSectionSubtitle get() = workspace.readinessSectionSubtitle
    val readinessActionBtn get() = workspace.readinessActionBtn
    val readinessAssessingNotice get() = workspace.readinessAssessingNotice
    val readinessScoreFormat get() = workspace.readinessScoreFormat
    val readinessSuggestedTypeLabel get() = workspace.readinessSuggestedTypeLabel
    val applySuggestedTypeBtn get() = workspace.applySuggestedTypeBtn
    val readinessMissingDocsLabel get() = workspace.readinessMissingDocsLabel
    val styleLearningLiveFormat get() = workspace.styleLearningLiveFormat
    val prepareDirectDecisionBtn get() = workspace.prepareDirectDecisionBtn
    val directDecisionGeneratingNotice get() = workspace.directDecisionGeneratingNotice
    val generatedDraftHeader get() = workspace.generatedDraftHeader
    val generatedDraftEmptyGuide get() = workspace.generatedDraftEmptyGuide
    val assistantCardTitle get() = workspace.assistantCardTitle
    val assistantCardSubtitleFormat get() = workspace.assistantCardSubtitleFormat
    val openFullChatBtn get() = workspace.openFullChatBtn
    val apiKeyBarButton get() = workspace.apiKeyBarButton
    val apiKeyModalTitle get() = workspace.apiKeyModalTitle
    val testConnectionButton get() = workspace.testConnectionButton
    val testingConnectionLabel get() = workspace.testingConnectionLabel
    val connectionSuccessFormat get() = workspace.connectionSuccessFormat
    val connectionFailedPrefix get() = workspace.connectionFailedPrefix
    val syncOnlineLabel get() = workspace.syncOnlineLabel
    val syncOfflineLabel get() = workspace.syncOfflineLabel
    val passcodeTitle get() = workspace.passcodeTitle
    val passcodeUnlockHint get() = workspace.passcodeUnlockHint
    val passcodeEnterButton get() = workspace.passcodeEnterButton
    val passcodeForgotFallback get() = workspace.passcodeForgotFallback
    val passcodeWrongNotice get() = workspace.passcodeWrongNotice
    val passcodeSettingsLabel get() = workspace.passcodeSettingsLabel
    val passcodePinHint get() = workspace.passcodePinHint
    val passcodeSetButton get() = workspace.passcodeSetButton
    val passcodeClearButton get() = workspace.passcodeClearButton
    val passcodeActiveBadge get() = workspace.passcodeActiveBadge
    val passcodeInvalidFormatNotice get() = workspace.passcodeInvalidFormatNotice
    val saveToArchiveMenuBtn get() = workspace.saveToArchiveMenuBtn
    val savedToArchivesSuccessNotice get() = workspace.savedToArchivesSuccessNotice
    val savedToArchivesBadge get() = workspace.savedToArchivesBadge
    val chatWorkspaceSyncFormat get() = workspace.chatWorkspaceSyncFormat
    val chatWorkspaceSyncEmpty get() = workspace.chatWorkspaceSyncEmpty
    val chatBackToWorkspaceBtn get() = workspace.chatBackToWorkspaceBtn
    val chatDraftSyncedBadge get() = workspace.chatDraftSyncedBadge
    val chatAnalyzeWorkspacePhotosChip get() = workspace.chatAnalyzeWorkspacePhotosChip
    val chatAnalyzeWorkspacePhotosPrompt get() = workspace.chatAnalyzeWorkspacePhotosPrompt
    val chatReviewDraftChip get() = workspace.chatReviewDraftChip
    val chatReviewDraftPrompt get() = workspace.chatReviewDraftPrompt
    val notificationsLabel get() = workspace.notificationsLabel
    val notificationsEnabledBadge get() = workspace.notificationsEnabledBadge
    val notificationsAllowBtn get() = workspace.notificationsAllowBtn
    val notificationsOpenSettingsBtn get() = workspace.notificationsOpenSettingsBtn
    val notificationDecisionReadyTitle get() = workspace.notificationDecisionReadyTitle
    val notificationDecisionReadyBodyFormat get() = workspace.notificationDecisionReadyBodyFormat
    val dismissErrorLabel get() = workspace.dismissErrorLabel
    val exportDocxButton get() = workspace.exportDocxButton
    val docxExportedNotice get() = workspace.docxExportedNotice
    val docxExportFailedNotice get() = workspace.docxExportFailedNotice
    val sidebarSearchHint get() = workspace.sidebarSearchHint
    val sidebarCasesCountFormat get() = workspace.sidebarCasesCountFormat
    val chatUserLabel get() = workspace.chatUserLabel
    val shareButton get() = workspace.shareButton
    val printButton get() = workspace.printButton
    val shareDocxBtn get() = workspace.shareDocxBtn
    val sharePdfBtn get() = workspace.sharePdfBtn
    val shareFailedNotice get() = workspace.shareFailedNotice
    val printFailedNotice get() = workspace.printFailedNotice
    val scanEnhanceLabel get() = workspace.scanEnhanceLabel
    val scanEnhanceHint get() = workspace.scanEnhanceHint
    val photosPreparedBadgeFormat get() = workspace.photosPreparedBadgeFormat
    val ethDatePickerTitle get() = workspace.ethDatePickerTitle
    val ethDateApplyBtn get() = workspace.ethDateApplyBtn
    val ethDateTodayBtn get() = workspace.ethDateTodayBtn
    val undoBtn get() = workspace.undoBtn
    val redoBtn get() = workspace.redoBtn
    val historyBtn get() = workspace.historyBtn
    val historyDialogTitle get() = workspace.historyDialogTitle
    val historyEmptyLabel get() = workspace.historyEmptyLabel
    val historyRestoreBtn get() = workspace.historyRestoreBtn
    val historyRestoredNotice get() = workspace.historyRestoredNotice
    val historyWordsFormat get() = workspace.historyWordsFormat
    val remindersBtn get() = workspace.remindersBtn
    val remindersDialogTitle get() = workspace.remindersDialogTitle
    val reminderAddBtn get() = workspace.reminderAddBtn
    val reminderEmptyLabel get() = workspace.reminderEmptyLabel
    val reminderNoteHint get() = workspace.reminderNoteHint
    val reminderTimeLabel get() = workspace.reminderTimeLabel
    val reminderSavedNotice get() = workspace.reminderSavedNotice
    val reminderDeletedNotice get() = workspace.reminderDeletedNotice
    val citationsBtn get() = workspace.citationsBtn
    val citationsDialogTitle get() = workspace.citationsDialogTitle
    val citationsInsertBtn get() = workspace.citationsInsertBtn
    val citationsInsertedNotice get() = workspace.citationsInsertedNotice
    val offlineCacheLoadedNotice get() = workspace.offlineCacheLoadedNotice
}

object ZemeniI18n {
    fun get(language: AppLanguage): ZemeniStrings = when (language) {
        AppLanguage.AMHARIC -> AmharicStrings
        AppLanguage.ENGLISH -> EnglishStrings
    }

    private val AmharicStrings = ZemeniStrings(
        core = CoreZemeniStrings(
            appTitle = "ዘመናይ • Zemeni",
            defaultTagline = "የሕግ ምክክር፣ የክርክር ማጠቃለያ እና የረቂቅ ጓደኛ",
            noCaseSelected = "መዝገብ አልተመረጠም",
            casesButton = "መዛግብት",
            settingsButton = "ቅንብር",
            tabChat = "የሕግ ምክክርና ውይይት",
            menuDraftPrep = "የረቂቅ ዝግጅት",
            tabSummary = "ክስና መልስ ማጠቃለያ",
            tabDraft = "ውሳኔ / ብይን ረቂቅ",
            menuRegistryOffice = "መዝገብ ቤት",
            tabArchives = "የተዘጉ መዝገቦች ማህደር",
            tabStyle = "የአጻጻፍ መመሪያ",
            quickSummarizeChip = "ክስ/መልስ አጠቃልል እና አስቀምጥ",
            quickIssuesChip = "የክርክር ጭብጥ እና ክፍተት ፈትሽ",
            quickDraftChip = "የብይን / ውሳኔ ረቂቅ ስራ",
            quickSummarizePrompt = "በዚህ መዝገብ ውስጥ ያሉትን የክስ፣ የመልስ እና የተያያዙ ፎቶዎች ፍሬ ነገር በግልጽ አጠቃልል፤ ባለጉዳዮችን፣ ቀኖችን፣ ዋና መቃወሚያዎችን እና ማስረጃዎችን ለይተህ አቅርብ።",
            quickIssuesPrompt = "በክርክሩ ላይ መታየት ያለባቸውን ዋና የሕግና የፍሬ ነገር ጭብጦች፣ የተረሱ ነጥቦችን እና የማስረጃ ክፍተቶችን ፈትሸህ ዘርዝር።",
            quickDraftPrompt = "እስካሁን በቀረበው የመዝገብ ማጠቃለያና የአጻጻፍ መመሪያ መሠረት የመጀመሪያ ደረጃ የብይን ወይም የውሳኔ ረቂቅ አዘጋጅ።",
            photoButton = "ፎቶ",
            voiceButton = "ድምጽ",
            stopVoiceButton = "አቁም",
            sendButton = "ላክ",
            chatInputHint = "ለዘመናይ የክስ/መልስ ጽሁፍ እዚህ ለጥፍ፣ ፎቶ አያይዝ ወይም በድምጽ ጻፍ...",
            readAloudButton = "አንብብ",
            stopReadingButton = "ዝም በል",
            toSummaryButton = "ወደ ማጠቃለያ",
            toDraftButton = "ወደ ረቂቅ",
            copyButton = "ቅዳ",
            copiedNotice = "ጽሁፉ ተቀድቷል።",
            thinkingStatus = "ዘመናይ እያሰበ እና እየጻፈ ነው...",
            summaryCardTitle = "የተጠቃለለ የክስ፣ የመልስ እና የክርክር ማስታወሻ",
            addPhotosButton = "ፎቶዎች ጨምር",
            aiSummarizeButton = "አጠቃልል (AI)",
            saveButton = "አስቀምጥ",
            summaryNotice = "የክስና መልስ ጽሁፍ በመለጠፍ ወይም ብዙ ፎቶዎችን በአንድ ጊዜ በመምረጥ ባለጉዳዮችን፣ ዋና ክርክሮችን፣ ቀኖችን እና ማስረጃዎችን አጠቃልለህ ማስቀመጥ ትችላለህ።",
            rawPleadingsHint = "የክስ ወይም የመልስ ጽሁፍ እዚህ ለጥፍ (አማራጭ — ፎቶ ብቻም መጠቀም ይቻላል)...",
            savedSummaryLabel = "የተቀመጠ ማጠቃለያ፡",
            summaryEditorHint = "የመዝገቡ የተጠቃለለ ፍሬ ነገር እዚህ ይቀመጣል...",
            draftCardTitle = "የውሳኔ / የብይን ረቂቅ (በአጻጻፍ መመሪያህ መሠረት)",
            rulingOption = "ብይን (Ruling)",
            judgmentOption = "ውሳኔ (Judgment)",
            generateDraftButton = "ረቂቅ አመንጭ",
            exportTxtButton = ".txt አውርድ",
            draftNotice = "ዘመናይ በ «የአጻጻፍ መመሪያ» ክፍል የጫንካቸውን የቀደሙ መዛግብት ስልትና መዋቅር በመከተል ረቂቁን ያዘጋጃል። የመጨረሻው የፍሬ ነገር ምዘናና ውሳኔ የዳኛው ብቻ ኃላፊነት ነው።",
            draftEditorHint = "የውሳኔ ወይም የብይን ረቂቅ እዚህ ይታያል...",
            styleCardTitle = "የአጻጻፍ ስርዓት መመሪያ እና የናሙና መዛግብት",
            uploadDocsButton = "ዶክመንቶች ጫን",
            learnStyleButton = "ስልቱን ተማር (AI)",
            styleNotice = "የቀደሙ ውሳኔዎችን፣ ብይኖችን ወይም የአጻጻፍ ናሙና ፋይሎችን በብዛት ጫን። «ስልቱን ተማር» ስትጫን ዘመናይ የአጻጻፍ ቅርጹን እና የሕግ አገላለጽ ስልትህን አጠቃሎ በቋሚነት ይማራል።",
            learnedStyleLabel = "የተማረው የአጻጻፍ ስርዓት መመሪያ (በሁሉም ረቂቆች ላይ የሚተገበር)፡",
            styleEditorHint = "የተጫኑ ዶክመንቶች የአጻጻፍ ዘይቤ ማጠቃለያ እዚህ ይቀመጣል...",
            saveGuideButton = "መመሪያውን አስቀምጥ",
            removeButton = "አስወግድ",
            newCaseButton = "+ አዲስ መዝገብ ክፈት",
            exportJsonButton = "Export JSON",
            importJsonButton = "Import JSON",
            exportCaseTxtButton = "የመዝገብ ረቂቅ (.txt) አውርድ",
            newCaseDialogTitle = "አዲስ መዝገብ ክፈት",
            caseTitleLabel = "የመዝገብ ርዕስ ወይም ቁጥር",
            caseCategoryLabel = "የጉዳዩ ዓይነት (ፍትሐብሔር፣ ይግባኝ...)",
            defaultCaseTitle = "መዝገብ ቁጥር — የናሙና ጉዳይ",
            defaultCaseCategory = "ፍትሐብሔር / ምክክር",
            createButton = "ፍጠር",
            cancelButton = "ተው",
            deleteCaseTitle = "መዝገብ ይሰረዝ?",
            deleteButton = "ሰርዝ",
            settingsTitle = "የዘመናይ • Zemeni ቅንብር",
            languageLabel = "ቋንቋ (Language)",
            modelLabel = "የ AI ሞዴል (Gemini)",
            modelHydrogenLabel = "Gemini 4 Hydrogen / 3.1 Pro (የተመከረ — ፈጣንና ጥልቅ)",
            modelFlashLiteLabel = "Gemini 3.5 / 3.1 Flash-Lite (በጣም ፈጣን)",
            modelFlashLabel = "Gemini 3.8 / 3.0 Flash (ጥልቅ ትንተና)",
            courtNameLabel = "የፍርድ ቤት / የችሎት መለያ",
            courtNameHint = "ለምሳሌ፡ የሐረሪ ከፍተኛ ፍርድ ቤት",
            accountLabel = "የተገናኘ መለያ",
            signOutButton = "ውጣ (Sign out)",
            closeButton = "ዝጋ",
            saveSettingsButton = "ቅንብር አስቀምጥ",
            signInTitle = "ዘመናይ • Zemeni",
            signInSubtitle = "የብዙ ቋንቋ የሕግ ምክክር፣ የክርክር ማጠቃለያ እና የውሳኔ/ብይን ረቂቅ AI ረዳት",
            signInButton = "በ Google ይግቡ",
            welcomeMessage = "ሰላም ወዳጄ! እኔ ዘመናይ (Zemeni) ነኝ። ብዙ ፎቶዎችን በማያያዝ፣ በድምጽ በመነጋገር እና የአጻጻፍ ናሙና ዶክመንቶችን በመጫን የክስና መልስ ማጠቃለያ እና የውሳኔ/ብይን ረቂቅ በመረጥከው ቋንቋ ማዘጋጀት እንችላለን።",
            emptyChatTitle = "ውይይት ይጀምሩ",
            emptyChatSubtitle = "ጥያቄ ይጻፉ፣ ፎቶ ያያይዙ ወይም ከታች ያሉትን ፈጣን አማራጮች ይጠቀሙ።",
            emptyDocsHint = "ገና ምንም የናሙና ዶክመንት አልተጫነም። .txt ወይም .md ፋይሎችን ይጫኑ።",
            needDocWarning = "እባክህ መጀመሪያ ቢያንስ አንድ የናሙና ዶክመንት ጫን።",
            needInputWarning = "እባክህ የክስ/መልስ ጽሁፍ አስገባ ወይም ፎቶ አያይዝ።",
            savedNotice = "በተሳካ ሁኔታ ተቀምጧል።",
            importedNoticePrefix = "ተጠናቋል፡ መዛግብት ገብተዋል — ",
            voiceUnavailableNotice = "በዚህ መሣሪያ ላይ የድምጽ ወደ ጽሁፍ አገልግሎት አልተገኘም።",
            micPermissionDeniedNotice = "ድምጽ ለመቅዳት የማይክሮፎን ፈቃድ ያስፈልጋል።",
            ttsUnavailableNotice = "የድምጽ ንባብ አገልግሎት በዚህ መሣሪያ አልተገኘም።",
            timeoutErrorNotice = "ጥያቄው ዘግይቷል (Timeout)። እባክህ እንደገና ሞክር።",
            archivesCardTitle = "የተዘጉ መዝገቦች ማህደር እና የአጻጻፍ ስልት መማሪያ",
            archivesSubtitle = "የቀደሙ ውሳኔዎችን (.txt, .docx, .pdf) ይጫኑ፣ በጉዳይ ዓይነት ይመድቡ እና የፍርድ ቤት የአጻጻፍ ስልትን በቀጥታ ያሰልጥኑ።",
            bulkUploadButton = "ፋይሎች ጫን (.txt/.docx/.pdf)",
            pasteTextButton = "በጽሁፍ ለጥፍ",
            pasteDialogTitle = "የቀደመ ውሳኔ በጽሁፍ ለጥፍ",
            docTitleLabel = "የመዝገቡ / የውሳኔው ርዕስ",
            docContentLabel = "የውሳኔው ወይም የብይኑ ጽሁፍ",
            docContentHint = "የውሳኔውን ሙሉ ጽሁፍ እዚህ ይለጥፉ...",
            caseTypeLabel = "የጉዳይ ዓይነት (Case Type)",
            styleRefToggleLabel = "የአጻጻፍ ስልት ናሙና (Style Reference)",
            styleRefBadge = "የአጻጻፍ ስልት ናሙና (Style Reference)",
            searchArchivesHint = "በርዕስ፣ በጉዳይ ዓይነት ወይም በይዘት ፈልግ...",
            allCaseTypesFilter = "ሁሉም",
            caseTypeOptions = listOf("ፍትሐብሔር", "ወንጀል", "ይግባኝ", "ቤተሰብና ውርስ", "መሬትና ንብረት", "ንግድና ውል", "አስተዳደራዊ"),
            liveLearningTitle = "ቀጥተኛ የስልት መማሪያ ሁኔታ (Live Style Matching)",
            liveLearningCountFormat = "%1\$d የማጣቀሻ መዛግብት (%2\$d የስልት ናሙናዎች • %3\$d እጅግ ጥሩ ረቂቆች) የአጻጻፍ ስልትን እያዛመዱ ነው",
            emptyArchivesHint = "ገና የተቀመጠ ማህደር የለም። .txt / .docx / .pdf ይጫኑ ወይም «በጽሁፍ ለጥፍ» ይጠቀሙ።",
            archiveCurrentCaseButton = "የአሁኑን መዝገብ ወደ ማህደር ዝጋ",
            archivedCaseBadge = "የተዘጋ መዝገብ",
            exportLockedPdfButton = "ወደ PDF ቀይር (Export Locked PDF)",
            pdfExportedNotice = "የተረጋገጠ Locked PDF በተሳካ ሁኔታ ወጥቷል።",
            importingFilesNotice = "ፋይሎች እየተነበቡ ነው (.txt/.docx/.pdf)...",
            draftViewModeLabel = "ንባብ (Viewer)",
            draftEditModeLabel = "አርትዕ (Edit)",
            draftGradeTitle = "የረቂቅ ጥራት ደረጃ (3-Tier Rating)",
            gradeBadLabel = "ዝቅተኛ (Bad)",
            gradeGoodLabel = "ጥሩ (Good)",
            gradeExcellentLabel = "እጅግ በጣም ጥሩ (Excellent)",
            gradeExcellentNote = "«እጅግ በጣም ጥሩ» የተባሉ ረቂቆች ለወደፊት ውሳኔዎች የስልት መማሪያ ሆነው ያገለግላሉ።",
            refineChatTitle = "የውይይት ማሻሻያ (Interactive Refinement)",
            refineChatSubtitle = "የፍርድ ቤቱን የአጻጻፍ ስልት ሳይለቅ አንቀጾችን፣ ፍሬ ነገሮችን ወይም ትዕዛዞችን ለማሻሻል ይጠይቁ።",
            refineInputHint = "ምሳሌ፡ አንቀጽ 3ን የማስረጃ ምዘና አጠናክር ወይም ትዕዛዙን ግልጽ አድርግ...",
            refineSendButton = "አሻሽል",
            refineQuickParagraph = "የሕግ ትንታኔ አንቀጹን አጠናክር",
            refineQuickFacts = "የፍሬ ነገር አቀራረብን አሳጥርና ግልጽ አድርግ",
            refineQuickOrders = "የመጨረሻውን ትዕዛዝ (Order) አስተካክል",
            refineAppliedPrefix = "ማሻሻያ ተተግብሯል፡ ",
            needDraftFirstNotice = "መጀመሪያ የውሳኔ/ብይን ረቂቅ ያመንጩ ወይም ይጻፉ።",
            legalSearchButton = "⚖️ ሕግና ሰበር ፈልግ",
            legalSearchModalTitle = "⚖️ የሰበር ውሳኔ፣ የኢትዮጵያ ሕግ እና የመማሪያ መዝገቦች ፍለጋ",
            legalSearchScopeAll = "ሁሉም",
            legalSearchScopeCassation = "የሰበር ውሳኔ",
            legalSearchScopeLaw = "የኢትዮጵያ ሕጎች / አዋጅ",
            legalSearchQueryHint = "ፍለጋ (ምሳሌ፦ የመሬት ክርክር / ሰበር ቅጽ 24 / የውል መፍረስ)...",
            legalSearchSiteHint = "ድረ-ገጽ (አማራጭ)፦ ምሳሌ ethiopianlegalbrief.com",
            legalSearchLocalSectionFormat = "📚 ከመማሪያ ውሳኔዎች (.docx / ማህደር) የተገኙ (%1\$d)",
            legalSearchEnterQueryHint = "ለመፈለግ ቃል ወይም ሐረግ ያስገቡ (ሀ/ሐ/ኀ፣ ሰ/ሠ፣ አ/ዐ፣ ጸ/ፀ አንድ ተደርገው ይፈለጋሉ)።",
            legalSearchNoLocalMatch = "በተጫኑት የመማሪያ ውሳኔዎች ውስጥ የሚመሳሰል ውጤት አልተገኘም።",
            legalSearchOpenRecordBtn = "👁️ መዝገቡን ክፈት",
            legalSearchSendToChatBtn = "💬 ወደ ቻት ላክ",
            legalSearchOnlineSectionTitle = "🌐 ኦንላይን ፍለጋ (Google / Web)",
            legalSearchBuiltQueryPrefix = "የተዋቀረ ፍለጋ፦ ",
            legalSearchGoogleWebBtn = "🌐 በ Google / Online Web ፈልግ",
            legalSearchAskZemeniChatBtn = "💬 ወደ ዘመናይ ቻት ላክ",
            legalSearchChatPromptFormat = "ስለ «%1\$s» በኢትዮጵያ ሕግና በሰበር ውሳኔዎች መሠረት (ፍለጋ፦ %2\$s) ዝርዝር ትንታኔና ተዛማጅ ድንጋጌዎችን ግለጽልኝ።",
            legalSearchLocalChatPromptFormat = "ከመማሪያ መዝገብ «%1\$s» ውስጥ የተገኘውን ይህን ክፍል መሠረት በማድረግ ተንትንልኝ፦\n\n«%2\$s»",
            legalSearchDisclaimer = "ማሳሰቢያ፦ የሰበር ውሳኔ ቁጥሮችንና የአዋጅ አንቀጾችን ከመጨረሻው የፈደራል ጠቅላይ ፍርድ ቤት ሰበር ቅጾች እና ከነጋሪት ጋዜጣ ጋር ማረጋገጥ ያስፈልጋል።",
            wordSheetCloseBtn = "ዝጋ ✕",
            wordSheetOpenButton = "ወረቀት (Word View)",
            browserUnavailableNotice = "የድረ-ገጽ መክፈቻ (Browser) በዚህ መሣሪያ አልተገኘም።",
            exportFailedNotice = "ፋይሉን ማውጣት አልተቻለም።",
            voiceReaderTitle = "ዘመናይ — የምላሽ አንባቢ (Charon)",
            voiceNameLabel = "ድምጽ፡",
            voiceStatusLabel = "ሁኔታ፡",
            voiceChunkProgressFormat = "ክፍል %1\$d / %2\$d",
            voiceStatusIdle = "ዝግጁ",
            voiceStatusLoading = "ድምጽ በማዘጋጀት ላይ...",
            voiceStatusPlaying = "በማንበብ ላይ",
            voiceStatusPaused = "ቆሟል",
            voiceStatusStopped = "ተቋርጧል",
            voiceStatusError = "ስህተት",
            voicePlayBtn = "አጫውት",
            voiceReplayBtn = "ደግመህ አጫውት",
            voicePauseBtn = "ለጊዜው አቁም",
            voiceResumeBtn = "ቀጥል",
            voicePrevBtn = "ቀዳሚ",
            voiceNextBtn = "ቀጣይ",
            voiceStopBtn = "አቁም",
            voiceChunksTitle = "የንባብ ክፍሎች (ለመዝለል ይንኩ)",
            voiceChatSourceTitle = "የዘመናይ ምላሽ",
            voiceDraftSourceTitle = "የውሳኔ / ብይን ረቂቅ",
            voiceExpandReaderDesc = "የድምጽ አንባቢ ዝርዝር ክፈት",
        ),
        workspace = WorkspaceZemeniStrings(
            switchAccountButton = "መለያ ቀይር / ሌላ Google",
            authChooseAccountButton = "ከብዙ Google መለያዎች ምረጥ / ጨምር",
            authMultiAccountHint = "በዚህ መሣሪያ ላይ ያሉ በርካታ የ Google መለያዎችን መጠቀም ወይም አዲስ መለያ መጨመር ይችላሉ።",
            recentAccountsLabel = "የተጠቀሙባቸው የ Google መለያዎች",
            activeAccountBadge = "ንቁ",
            geminiApiKeyLabel = "የ Gemini API Key (አማራጭ)",
            geminiApiKeyHint = "AIza... (ባዶ ከተተወ Firebase AI ይጠቀማል)",
            geminiApiKeyHelp = "የራስዎን Gemini API Key ካስገቡ Chat፣ ረቂቅ እና የ Charon ድምጽ ንባብ በቀጥታ በቁልፍዎ ይሰራሉ። ባዶ ከሆነ ነባሪው Firebase AI ይቀጥላል።",
            clearApiKeyButton = "አጥፋ",
            voiceEnterApiKeyBtn = "Gemini API Key አስገባ",
            navWorkspaceMenu = "መዝገብ እና ረቂቅ",
            navWorkspaceSubtitle = "Workspace",
            navChatMenu = "ወዳጄ Gemini",
            navChatSubtitleFormat = "%1\$d የሕግ ውይይት",
            navArchivesMenu = "ማህደር (Archives)",
            navArchivesSubtitleFormat = "%1\$d መዝገቦች",
            newCasePillBtn = "አዲስ መዝገብ",
            caseMetadataTitle = "የመዝገብ መረጃዎች",
            docketNumberLabel = "የመዝገብ ቁጥር (ለምሳሌ 31513)",
            docketNumberHint = "ለምሳሌ 31513",
            ethDateLabel = "ቀን (በኢ.አ)",
            ethDateHint = "06/04/2019 ዓ.ም.",
            caseDecisionTypeLabel = "የመዝገቡ ዓይነት (የግዴታ ምርጫ)",
            templateAppealLabel = "የይግባኝ ውሳኔ",
            templateDirectLabel = "የቀጥታ ውሳኔ",
            templateRulingLabel = "ብይን (የመጀመሪያ ደረጃ መቃወሚያ)",
            judgesLabel = "ዳኛ / ዳኞች",
            judgesHint = "ኑህ መሀመድ",
            quickAddJudgesLabel = "ተጨማሪ ዳኞች:",
            judgeDirectionLabel = "የዳኛው የግል የዳኝነት አቋም / ማስታወሻ (አማራጭ)",
            judgeDirectionHint = "የዳኛው የግል የዳኝነት አቋም / ማስታወሻ (አማራጭ)",
            voiceDictationTitle = "ድምፅ ወደ ጽሁፍ (Voice Dictation / Audio → Text):",
            voiceTargetJudgeBtn = "ለዳኛው መመሪያ",
            voiceTargetPlaintiffBtn = "ለከሳሽ ማስታወሻ",
            voiceTargetDefendantBtn = "ለተከሳሽ ማስታወሻ",
            speakNowBtn = "በድምፅ ተናገር",
            stopSpeakingBtn = "አቁም",
            audioFileToTextBtn = "ድምፅ ፋይል ቀይር",
            transcribingAudioNotice = "የድምፅ ፋይሉ ወደ ጽሁፍ እየተቀየረ ነው...",
            plaintiffPhotosTitle = "1. የከሳሽ / ይግባኝ ባይ ክስ ፎቶዎች እና ሰነዶች",
            plaintiffPhotosSubtitle = "Photos & Files (PDF / DOCX / TXT)",
            plaintiffPleadingsHint = "አማራጭ የከሳሽ ክስ ማስታወሻ ወይም ማጠቃለያ...",
            defendantPhotosTitle = "2. የተከሳሽ / መልስ ሰጪ መልስ ፎቶዎች እና ሰነዶች",
            defendantPhotosSubtitle = "Photos & Files (PDF / DOCX / TXT)",
            defendantPleadingsHint = "አማራጭ የተከሳሽ መልስ ወይም መቃወሚያ ማስታወሻ...",
            witnessDocsTitle = "3. የምስክሮች ቃል እና ሌሎች ከችሎቱ የቀረቡ ሰነዶች",
            witnessDocsSubtitle = "Photos & Files (PDF / DOCX / TXT)",
            witnessNotesHint = "አማራጭ የምስክሮች ቃል ወይም የችሎት ሰነድ ማስታወሻ...",
            selectMultiplePhotosBtn = "ፎቶዎች (%1\$d)",
            selectDocumentsBtn = "ሰነድ/PDF (%1\$d)",
            selectedPhotosCountFormat = "%1\$d ፎቶ(ዎች) ተመርጠዋል",
            selectedDocsCountFormat = "%1\$d ሰነድ(ዶች) ተጭነዋል",
            readinessSectionTitle = "የመዝገብ ፍተሻ፣ ምደባና ዝግጁነት (Sort, Score & Decide)",
            readinessSectionSubtitle = "መዝገቡን ከ0-100 ይመዝናል፣ ተገቢውን ዓይነት ይጠቁማል፣ የጎደሉ ሰነዶችን ያሳያል።",
            readinessActionBtn = "መዝገቡን መዝንና ፍተሻ አድርግ",
            readinessAssessingNotice = "መዝገቡን በመመዘንና የጎደሉ ሰነዶችን በመፈተሽ ላይ...",
            readinessScoreFormat = "የዝግጁነት ነጥብ: %1\$d / 100",
            readinessSuggestedTypeLabel = "የተጠቆመው የመዝገብ ዓይነት:",
            applySuggestedTypeBtn = "ይህንን ዓይነት ምረጥ",
            readinessMissingDocsLabel = "የጎደሉ ነጥቦች / ምክሮች:",
            styleLearningLiveFormat = "ከ %1\$d የማህደር መማሪያ መዝገቦች ትምህርት በመውሰድ በቀጥታ ይሰራል",
            prepareDirectDecisionBtn = "ውሳኔ ወይም ብይን በቀጥታ አዘጋጅ",
            directDecisionGeneratingNotice = "የከሳሽ፣ የተከሳሽና የምስክሮች/ችሎት ሰነዶችን በማንበብ፣ ጭብጥ በመያዝና ከማህደር ስልት በመማር ሙሉ ውሳኔ/ብይን በቀጥታ እየተዘጋጀ ነው...",
            generatedDraftHeader = "የተዘጋጀ ውሳኔ / ብይን ረቂቅ",
            generatedDraftEmptyGuide = "የከሳሽና የተከሳሽ ፎቶዎችን (ወይም ሰነዶችን) ከመረጡ በኋላ «ውሳኔ ወይም ብይን በቀጥታ አዘጋጅ» የሚለውን ቁልፍ ይጫኑ። መተግበሪያው ከፎቶዎቹ በመነሳት የከሳሽን ክስና የተከሳሽን መከራከሪያ በአጭሩ ጽፎ፣ መያዝ ያለበትን ጭብጥ በራሱ ይዞ እና ከማህደር መማሪያ መዝገቦች ትምህርት በመውሰድ ጥልቅ የሕግ ትንታኔና ሙሉ ውሳኔ/ብይን በቀጥታ እዚህ ያቀርባል።",
            assistantCardTitle = "ወዳጄ እና ረዳት ዳኛዬ Gemini",
            assistantCardSubtitleFormat = "ከ %1\$d የፍርድ ቤት መዝገቦችና የሕግ ውይይቶች ጋር",
            openFullChatBtn = "ወደ ወዳጄ Gemini ውይይት ግባ",
            apiKeyBarButton = "API Key",
            apiKeyModalTitle = "የ Gemini API Key እና የግንኙነት ፍተሻ",
            testConnectionButton = "ግንኙነት ሞክር (Test)",
            testingConnectionLabel = "በመፈተሽ ላይ...",
            connectionSuccessFormat = "ተሳክቷል! Gemini ዝግጁ ነው (%1\$d ms)",
            connectionFailedPrefix = "ግንኙነት አልተሳካም፦ ",
            syncOnlineLabel = "Synced • ኦንላይን",
            syncOfflineLabel = "Offline • ሎካል ማህደር",
            passcodeTitle = "የመሣሪያ ሚስጥር ቁጥር (PIN)",
            passcodeUnlockHint = "መተግበሪያውን ለመክፈት ባለ 4-8 አሃዝ PIN ያስገቡ",
            passcodeEnterButton = "ክፈት",
            passcodeForgotFallback = "PIN ረስተዋል? በ Google መለያ ክፈት",
            passcodeWrongNotice = "ያስገቡት PIN ትክክል አይደለም።",
            passcodeSettingsLabel = "የግል PIN መቆለፊያ (Passcode Lock — አማራጭ)",
            passcodePinHint = "4–8 አሃዝ PIN (ባዶ ከሆነ መቆለፊያ የለውም)",
            passcodeSetButton = "PIN አስቀምጥ",
            passcodeClearButton = "PIN አንሳ",
            passcodeActiveBadge = "ንቁ መቆለፊያ",
            passcodeInvalidFormatNotice = "እባክዎ ቢያንስ 4 አሃዞችን (ቁጥር ብቻ) ያስገቡ።",
            saveToArchiveMenuBtn = "ወደ መዝገብ ቤት አስቀምጥ",
            savedToArchivesSuccessNotice = "ውሳኔው/ብይኑ በተሳካ ሁኔታ ወደ መዝገብ ቤት (Archives) እና የስልት መማሪያ ተቀምጧል።",
            savedToArchivesBadge = "በመዝገብ ቤት ተቀምጧል ✓",
            chatWorkspaceSyncFormat = "ከመዝገብ ቤት Workspace ጋር ተናቧል • %1\$d ፎቶ • %2\$d ሰነድ",
            chatWorkspaceSyncEmpty = "ከመዝገብ እና ረቂቅ (Workspace) ጋር ቀጥታ ተገናኝቷል",
            chatBackToWorkspaceBtn = "ወደ መዝገብ ተመለስ",
            chatDraftSyncedBadge = "ረቂቅ ዝግጁ",
            chatAnalyzeWorkspacePhotosChip = "የመዝገብ ፎቶዎችንና ሰነዶችን መርምር",
            chatAnalyzeWorkspacePhotosPrompt = "በመዝገብ እና ረቂቅ (Workspace) ውስጥ የተጫኑትን የከሳሽ፣ የተከሳሽ እና የምስክሮች ፎቶዎች፣ ሰነዶችና ማስታወሻዎች በሙሉ በዝርዝር መርምረህ ዋና ፍሬ ነገሮችን እና ጭብጦችን ግለጽልኝ።",
            chatReviewDraftChip = "የአሁኑን ረቂቅ ገምግም",
            chatReviewDraftPrompt = "በመዝገብ እና ረቂቅ (Workspace) ውስጥ ያለውን የአሁኑን ረቂቅ በአጻጻፍ ስልቴና በማህደር ተመሳሳይ መዝገቦች የሕግ ትንታኔ መሠረት ገምግመህ ማሻሻያ ሀሳብ ስጠኝ።",
            notificationsLabel = "የመተግበሪያ ማሳወቂያዎች (Notifications)",
            notificationsEnabledBadge = "ተፈቅዷል ✓",
            notificationsAllowBtn = "ማሳወቂያ ፍቀድ (Allow)",
            notificationsOpenSettingsBtn = "የስልክ ቅንብር ክፈት",
            notificationDecisionReadyTitle = "ዘመናይ • ውሳኔ / ብይን ዝግጁ ሆኗል",
            notificationDecisionReadyBodyFormat = "የመዝገብ %1\$s ረቂቅ ተዘጋጅቶ ተቀምጧል። ለማየት ይንኩ።",
            dismissErrorLabel = "ዝጋ",
            exportDocxButton = "Word (.docx)",
            docxExportedNotice = "የፍርድ ቤት ውሳኔ Word (.docx) በ Power Geez Unicode1 (12pt) ተቀምጧል።",
            docxExportFailedNotice = "የ Word (.docx) ሰነድ መላክ አልተቻለም።",
            sidebarSearchHint = "መዝገብ ቁጥር ወይም ርዕስ ፈልግ...",
            sidebarCasesCountFormat = "%1\$d መዝገቦች",
            chatUserLabel = "ዳኛ",
            shareButton = "አጋራ",
            printButton = "አትም",
            shareDocxBtn = "Word አጋራ",
            sharePdfBtn = "PDF አጋራ",
            shareFailedNotice = "ሰነዱን ማጋራት አልተቻለም።",
            printFailedNotice = "የማተም አገልግሎት ማስጀመር አልተቻለም።",
            scanEnhanceLabel = "የፎቶ ጥራት ማሻሻያ",
            scanEnhanceHint = "የሰነድ ጽሁፍን አጥርቶ ያዘጋጃል",
            photosPreparedBadgeFormat = "%1\$d ዝግጁ ፎቶ",
            ethDatePickerTitle = "የኢትዮጵያ ቀን መቁጠሪያ",
            ethDateApplyBtn = "ቀኑን ምረጥ",
            ethDateTodayBtn = "ዛሬ",
            undoBtn = "መልስ",
            redoBtn = "ድገም",
            historyBtn = "ታሪክ",
            historyDialogTitle = "የረቂቅ ቅጂዎች ታሪክ",
            historyEmptyLabel = "ገና የተቀመጠ የረቂቅ ታሪክ የለም።",
            historyRestoreBtn = "መልሰህ አምጣ",
            historyRestoredNotice = "የተመረጠው የረቂቅ ቅጂ ተመልሷል።",
            historyWordsFormat = "%1\$d ቃላት",
            remindersBtn = "ቀጠሮዎች",
            remindersDialogTitle = "የችሎት ቀጠሮ ማስታወሻዎች",
            reminderAddBtn = "ቀጠሮ መዝግብ",
            reminderEmptyLabel = "ገና የተመዘገበ የችሎት ቀጠሮ የለም።",
            reminderNoteHint = "ለምሳሌ፡ ለውሳኔ / ለምስክር መስሚያ",
            reminderTimeLabel = "ሰዓት",
            reminderSavedNotice = "የችሎት ቀጠሮ ማስታወሻው ተቀምጧል።",
            reminderDeletedNotice = "ቀጠሮው ተሰርዟል።",
            citationsBtn = "ጥቅሶች",
            citationsDialogTitle = "ፈጣን የሕግ ጥቅሶችና ቅርጸቶች",
            citationsInsertBtn = "ጨምር",
            citationsInsertedNotice = "ጥቅሱ ወደ ረቂቁ ተጨምሯል።",
            offlineCacheLoadedNotice = "ከሎካል ማህደር (Offline) ተከፍቷል",
        ),
    )

    private val EnglishStrings = ZemeniStrings(
        core = CoreZemeniStrings(
            appTitle = "ዘመናይ • Zemeni",
            defaultTagline = "Legal Consultation, Case Summary & Drafting Companion",
            noCaseSelected = "No case selected",
            casesButton = "Cases",
            settingsButton = "Settings",
            tabChat = "Legal Chat & Counsel",
            menuDraftPrep = "Draft Preparation",
            tabSummary = "Case Summary",
            tabDraft = "Ruling / Judgment Draft",
            menuRegistryOffice = "Records Office",
            tabArchives = "Closed Cases Archive",
            tabStyle = "Style Guide",
            quickSummarizeChip = "Summarize & Save Pleadings",
            quickIssuesChip = "Check Issues & Gaps",
            quickDraftChip = "Draft Ruling / Judgment",
            quickSummarizePrompt = "Summarize the pleadings, claims, defenses, and any attached document photos in this case. Clearly extract parties, key dates, claims, defenses, and evidence.",
            quickIssuesPrompt = "Analyze the case record and list the core legal and factual issues to resolve, overlooked points, and evidentiary gaps.",
            quickDraftPrompt = "Based on the current case summary, chat context, and writing style guide, prepare an initial draft ruling or judgment.",
            photoButton = "Photo",
            voiceButton = "Voice",
            stopVoiceButton = "Stop",
            sendButton = "Send",
            chatInputHint = "Paste pleadings, attach photos, or dictate with voice for Zemeni...",
            readAloudButton = "Read",
            stopReadingButton = "Stop",
            toSummaryButton = "To Summary",
            toDraftButton = "To Draft",
            copyButton = "Copy",
            copiedNotice = "Copied to clipboard.",
            thinkingStatus = "Zemeni is thinking and writing...",
            summaryCardTitle = "Consolidated Claims, Defenses & Hearing Notes",
            addPhotosButton = "Add Photos",
            aiSummarizeButton = "Summarize (AI)",
            saveButton = "Save",
            summaryNotice = "Paste pleadings or attach multiple document photos at once to extract parties, key arguments, dates, and evidence into your saved summary.",
            rawPleadingsHint = "Paste claim or defense text here (optional — you can also use photos only)...",
            savedSummaryLabel = "Saved Summary:",
            summaryEditorHint = "Structured summary of the case record appears here...",
            draftCardTitle = "Ruling / Judgment Draft (Using Your Style Guide)",
            rulingOption = "Ruling (ብይን)",
            judgmentOption = "Judgment (ውሳኔ)",
            generateDraftButton = "Generate Draft",
            exportTxtButton = "Export .txt",
            draftNotice = "Zemeni follows the structure and legal phrasing learned in your Style Guide. Final factual assessment and decision remain strictly with the judge.",
            draftEditorHint = "Your ruling or judgment draft will appear here...",
            styleCardTitle = "Writing Style Guide & Reference Documents",
            uploadDocsButton = "Upload Docs",
            learnStyleButton = "Learn Style (AI)",
            styleNotice = "Upload multiple sample rulings, judgments, or templates (.txt/.md). Tap Learn Style to distill your formatting, issue-framing, and legal tone permanently.",
            learnedStyleLabel = "Learned Writing Style Blueprint (Applied to all drafts):",
            styleEditorHint = "Synthesized writing style guidelines from your uploaded documents...",
            saveGuideButton = "Save Guide",
            removeButton = "Remove",
            newCaseButton = "+ Open New Case",
            exportJsonButton = "Export JSON",
            importJsonButton = "Import JSON",
            exportCaseTxtButton = "Download Case (.txt)",
            newCaseDialogTitle = "Open New Case",
            caseTitleLabel = "Case Title or Docket Number",
            caseCategoryLabel = "Case Category (Civil, Appeal, Criminal...)",
            defaultCaseTitle = "Docket — Sample Case",
            defaultCaseCategory = "Civil / Consultation",
            createButton = "Create",
            cancelButton = "Cancel",
            deleteCaseTitle = "Delete Case?",
            deleteButton = "Delete",
            settingsTitle = "Zemeni Settings",
            languageLabel = "Language",
            modelLabel = "Gemini AI Model",
            modelHydrogenLabel = "Gemini 4 Hydrogen / 3.1 Pro (Recommended — Fast & Capable)",
            modelFlashLiteLabel = "Gemini 3.5 / 3.1 Flash-Lite (Ultra Fast)",
            modelFlashLabel = "Gemini 3.8 / 3.0 Flash (Deep Analysis)",
            courtNameLabel = "Court / Bench Identifier",
            courtNameHint = "e.g. Federal High Court",
            accountLabel = "Signed-in Account",
            signOutButton = "Sign Out",
            closeButton = "Close",
            saveSettingsButton = "Save Settings",
            signInTitle = "ዘመናይ • Zemeni",
            signInSubtitle = "Multilingual AI Legal Consultation, Case Summary & Judicial Drafting",
            signInButton = "Sign in with Google",
            welcomeMessage = "Hello! I am Zemeni. Attach multiple document photos, dictate by voice, or upload your reference style documents to summarize cases and draft rulings or judgments in your chosen language.",
            emptyChatTitle = "Start a Consultation",
            emptyChatSubtitle = "Type a legal question, attach document photos, or tap a quick prompt below.",
            emptyDocsHint = "No reference documents uploaded yet. Upload .txt or .md samples.",
            needDocWarning = "Please upload at least one sample document first.",
            needInputWarning = "Please enter pleadings text or attach at least one photo.",
            savedNotice = "Saved successfully.",
            importedNoticePrefix = "Import complete — cases added: ",
            voiceUnavailableNotice = "Speech recognition is not available on this device.",
            micPermissionDeniedNotice = "Microphone permission is required for voice dictation.",
            ttsUnavailableNotice = "Text-to-speech is not available on this device.",
            timeoutErrorNotice = "Request timed out. Please try again.",
            archivesCardTitle = "Closed Cases Archive & Style Learning",
            archivesSubtitle = "Bulk upload past rulings (.txt, .docx, .pdf) or paste text, tag by Case Type, and feed live judicial style matching.",
            bulkUploadButton = "Bulk Upload (.txt/.docx/.pdf)",
            pasteTextButton = "Paste Text (በጽሁፍ ለጥፍ)",
            pasteDialogTitle = "Quick-Add Past Decision",
            docTitleLabel = "Decision Title or Docket",
            docContentLabel = "Decision / Decree Text",
            docContentHint = "Paste the full past ruling or judgment text here...",
            caseTypeLabel = "Case Type",
            styleRefToggleLabel = "የአጻጻፍ ስልት ናሙና (Style Reference)",
            styleRefBadge = "የአጻጻፍ ስልት ናሙና (Style Reference)",
            searchArchivesHint = "Search by title, Case Type, or text...",
            allCaseTypesFilter = "All",
            caseTypeOptions = listOf("Civil", "Criminal", "Appeal", "Family & Succession", "Land & Property", "Commercial & Contract", "Administrative"),
            liveLearningTitle = "Live Style Learning Status",
            liveLearningCountFormat = "%1\$d references informing style matching (%2\$d Style Refs • %3\$d Excellent cases)",
            emptyArchivesHint = "No archived decisions yet. Bulk upload .txt, .docx, or .pdf files or tap Paste Text.",
            archiveCurrentCaseButton = "Archive Current Case",
            archivedCaseBadge = "Archived Case",
            exportLockedPdfButton = "ወደ PDF ቀይር (Export Locked PDF)",
            pdfExportedNotice = "Locked print-ready PDF exported successfully.",
            importingFilesNotice = "Extracting text from uploaded files...",
            draftViewModeLabel = "Draft Viewer",
            draftEditModeLabel = "Edit Text",
            draftGradeTitle = "Draft Quality Rating",
            gradeBadLabel = "ዝቅተኛ (Bad)",
            gradeGoodLabel = "ጥሩ (Good)",
            gradeExcellentLabel = "እጅግ በጣም ጥሩ (Excellent)",
            gradeExcellentNote = "Excellent-rated drafts automatically inform Zemeni's live style matching.",
            refineChatTitle = "የውይይት ማሻሻያ (Interactive Refinement)",
            refineChatSubtitle = "Ask Zemeni to revise specific paragraphs, facts, or operative orders while keeping your judicial style intact.",
            refineInputHint = "e.g. Tighten the factual summary in paragraph 2 and clarify the final order...",
            refineSendButton = "Refine",
            refineQuickParagraph = "Strengthen legal reasoning paragraphs",
            refineQuickFacts = "Tighten statement of facts",
            refineQuickOrders = "Clarify operative orders & costs",
            refineAppliedPrefix = "Refinement applied: ",
            needDraftFirstNotice = "Please generate or enter a draft first before refining.",
            legalSearchButton = "⚖️ Search Law & Cassation",
            legalSearchModalTitle = "⚖️ Cassation, Ethiopian Law & Archive Search",
            legalSearchScopeAll = "All",
            legalSearchScopeCassation = "Cassation Decisions",
            legalSearchScopeLaw = "Ethiopian Laws / Proclamations",
            legalSearchQueryHint = "Search (e.g. Cassation Vol 24, land dispute, contract breach)...",
            legalSearchSiteHint = "Specific website (optional): e.g. ethiopianlegalbrief.com",
            legalSearchLocalSectionFormat = "📚 Matched in Learning Records & Archives (%1\$d)",
            legalSearchEnterQueryHint = "Enter search terms (Ge'ez homophones like ሀ/ሐ/ኀ, ሰ/ሠ, አ/ዐ, ጸ/ፀ match automatically).",
            legalSearchNoLocalMatch = "No matching passage found in your uploaded learning records.",
            legalSearchOpenRecordBtn = "👁️ Open Record",
            legalSearchSendToChatBtn = "💬 Send to Chat",
            legalSearchOnlineSectionTitle = "🌐 Online Web Search (Google)",
            legalSearchBuiltQueryPrefix = "Built Query: ",
            legalSearchGoogleWebBtn = "🌐 Search Google / Web",
            legalSearchAskZemeniChatBtn = "💬 Send to Zemeni Chat",
            legalSearchChatPromptFormat = "Analyze \"%1\$s\" under Ethiopian law and Federal Supreme Court Cassation jurisprudence (Query: %2\$s).",
            legalSearchLocalChatPromptFormat = "Analyze this excerpt from archived record \"%1\$s\":\n\n\"%2\$s\"",
            legalSearchDisclaimer = "Note: Always verify specific Cassation volume citations and Negarit Gazeta articles against official primary publications.",
            wordSheetCloseBtn = "Close ✕",
            wordSheetOpenButton = "Word Sheet View",
            browserUnavailableNotice = "No web browser available on this device.",
            exportFailedNotice = "Failed to export file.",
            voiceReaderTitle = "Zemeni — Response Reader (Charon)",
            voiceNameLabel = "Voice:",
            voiceStatusLabel = "Status:",
            voiceChunkProgressFormat = "Chunk %1\$d / %2\$d",
            voiceStatusIdle = "Idle",
            voiceStatusLoading = "Preparing audio...",
            voiceStatusPlaying = "Playing",
            voiceStatusPaused = "Paused",
            voiceStatusStopped = "Stopped",
            voiceStatusError = "Error",
            voicePlayBtn = "Play",
            voiceReplayBtn = "Replay",
            voicePauseBtn = "Pause",
            voiceResumeBtn = "Resume",
            voicePrevBtn = "Prev",
            voiceNextBtn = "Next",
            voiceStopBtn = "Stop",
            voiceChunksTitle = "Reading Queue (Tap to jump)",
            voiceChatSourceTitle = "Zemeni Reply",
            voiceDraftSourceTitle = "Ruling / Judgment Draft",
            voiceExpandReaderDesc = "Expand voice reader",
        ),
        workspace = WorkspaceZemeniStrings(
            switchAccountButton = "Switch / Add Google Account",
            authChooseAccountButton = "Choose / Add Google Account",
            authMultiAccountHint = "Sign in with any of your Google accounts or add a new account on this device.",
            recentAccountsLabel = "Used Google Accounts",
            activeAccountBadge = "Active",
            geminiApiKeyLabel = "Gemini API Key (Optional)",
            geminiApiKeyHint = "AIza... (leave blank for default Firebase AI)",
            geminiApiKeyHelp = "Enter your own Gemini API key to route chat, drafting, and Charon voice reading through your key. Leave blank to use Firebase AI.",
            clearApiKeyButton = "Clear",
            voiceEnterApiKeyBtn = "Set Gemini API Key",
            navWorkspaceMenu = "Case & Draft",
            navWorkspaceSubtitle = "Workspace",
            navChatMenu = "Zemeni Gemini",
            navChatSubtitleFormat = "%1\$d legal chats",
            navArchivesMenu = "Archives",
            navArchivesSubtitleFormat = "%1\$d records",
            newCasePillBtn = "New Case",
            caseMetadataTitle = "Case Metadata",
            docketNumberLabel = "Docket / File No (e.g. 31513)",
            docketNumberHint = "e.g. 31513",
            ethDateLabel = "Date (E.C.)",
            ethDateHint = "06/04/2019 ዓ.ም.",
            caseDecisionTypeLabel = "Case Type (Required)",
            templateAppealLabel = "Appeal Judgment",
            templateDirectLabel = "Direct Judgment",
            templateRulingLabel = "Ruling (Preliminary Objection)",
            judgesLabel = "Judge / Judges",
            judgesHint = "ኑህ መሀመድ",
            quickAddJudgesLabel = "Add Judges:",
            judgeDirectionLabel = "Judge's Personal Direction / Notes (Optional)",
            judgeDirectionHint = "Judge's personal direction / notes (optional)",
            voiceDictationTitle = "Voice Dictation / Audio → Text:",
            voiceTargetJudgeBtn = "Judge Notes",
            voiceTargetPlaintiffBtn = "Plaintiff Notes",
            voiceTargetDefendantBtn = "Defendant Notes",
            speakNowBtn = "Speak Now",
            stopSpeakingBtn = "Stop",
            audioFileToTextBtn = "Transcribe Audio File",
            transcribingAudioNotice = "Transcribing audio recording to text...",
            plaintiffPhotosTitle = "1. Plaintiff / Appellant Claim Photos & Docs",
            plaintiffPhotosSubtitle = "Photos & Files (PDF / DOCX / TXT)",
            plaintiffPleadingsHint = "Optional plaintiff claim notes or summary...",
            defendantPhotosTitle = "2. Defendant / Respondent Defense Photos & Docs",
            defendantPhotosSubtitle = "Photos & Files (PDF / DOCX / TXT)",
            defendantPleadingsHint = "Optional defendant defense or objection notes...",
            witnessDocsTitle = "3. Witness Statements & Court Documents",
            witnessDocsSubtitle = "Photos & Files (PDF / DOCX / TXT)",
            witnessNotesHint = "Optional witness testimony or court document notes...",
            selectMultiplePhotosBtn = "Photos (%1\$d)",
            selectDocumentsBtn = "Docs/PDF (%1\$d)",
            selectedPhotosCountFormat = "%1\$d photo(s) attached",
            selectedDocsCountFormat = "%1\$d document(s) attached",
            readinessSectionTitle = "Case Readiness, Triage & Scoring (Sort, Score & Decide)",
            readinessSectionSubtitle = "Scores case 0–100, suggests best template, and flags missing documents.",
            readinessActionBtn = "Score & Inspect Case Readiness",
            readinessAssessingNotice = "Scoring case readiness and checking missing documents...",
            readinessScoreFormat = "Readiness Score: %1\$d / 100",
            readinessSuggestedTypeLabel = "Suggested Case Type:",
            applySuggestedTypeBtn = "Apply Type",
            readinessMissingDocsLabel = "Missing Items / Recommendations:",
            styleLearningLiveFormat = "Draws directly from %1\$d Archive style records",
            prepareDirectDecisionBtn = "ውሳኔ ወይም ብይን በቀጥታ አዘጋጅ",
            directDecisionGeneratingNotice = "Reading uploaded pleadings, witness statements & court documents, framing issues, and drafting full decision directly...",
            generatedDraftHeader = "Generated Decision / Ruling Draft",
            generatedDraftEmptyGuide = "Select Plaintiff and Defendant photos (or documents), then tap «ውሳኔ ወይም ብይን በቀጥታ አዘጋጅ». The app summarizes claims and defenses, frames the legal issues, learns from your Archive style exemplars, and writes the complete legal analysis and judgment directly here.",
            assistantCardTitle = "Zemeni & Assistant Judge Gemini",
            assistantCardSubtitleFormat = "Connected to %1\$d court records & legal chats",
            openFullChatBtn = "Open Full Gemini Chat",
            apiKeyBarButton = "API Key",
            apiKeyModalTitle = "Gemini API Key & Connection Check",
            testConnectionButton = "Test Connection",
            testingConnectionLabel = "Testing...",
            connectionSuccessFormat = "Connected! Gemini responded (%1\$d ms)",
            connectionFailedPrefix = "Connection failed: ",
            syncOnlineLabel = "Synced • Online",
            syncOfflineLabel = "Offline • Local Cache",
            passcodeTitle = "Judicial Passcode Lock",
            passcodeUnlockHint = "Enter your 4–8 digit PIN to unlock Zemeni",
            passcodeEnterButton = "Unlock",
            passcodeForgotFallback = "Forgot PIN? Unlock with Google",
            passcodeWrongNotice = "Incorrect PIN. Please try again.",
            passcodeSettingsLabel = "Optional Device Passcode Lock (PIN)",
            passcodePinHint = "4–8 digit PIN (leave empty to disable)",
            passcodeSetButton = "Set PIN",
            passcodeClearButton = "Remove PIN",
            passcodeActiveBadge = "PIN Enabled",
            passcodeInvalidFormatNotice = "Please enter 4 to 8 numeric digits.",
            saveToArchiveMenuBtn = "Save to Archives (ወደ መዝገብ ቤት አስቀምጥ)",
            savedToArchivesSuccessNotice = "Decision saved to Archives & Style References successfully.",
            savedToArchivesBadge = "Saved in Archives ✓",
            chatWorkspaceSyncFormat = "Synced with Workspace • %1\$d photos • %2\$d docs",
            chatWorkspaceSyncEmpty = "Live synced with Case & Draft Workspace",
            chatBackToWorkspaceBtn = "Workspace",
            chatDraftSyncedBadge = "Draft Ready",
            chatAnalyzeWorkspacePhotosChip = "Analyze Workspace Files & Photos",
            chatAnalyzeWorkspacePhotosPrompt = "Inspect all Plaintiff, Defendant, and Witness photos, uploaded PDF/DOCX files, and notes currently in my Case & Draft Workspace, then summarize the key facts, claims, defenses, and framed legal issues.",
            chatReviewDraftChip = "Review Active Draft",
            chatReviewDraftPrompt = "Review the current decision/ruling draft in my Workspace against my writing style blueprint and matched archive precedents, and suggest improvements.",
            notificationsLabel = "App Notifications (Decisions & Alerts)",
            notificationsEnabledBadge = "Allowed ✓",
            notificationsAllowBtn = "Allow Notifications",
            notificationsOpenSettingsBtn = "Open System Settings",
            notificationDecisionReadyTitle = "Zemeni • Decision Draft Ready",
            notificationDecisionReadyBodyFormat = "Draft for %1\$s is ready. Tap to review.",
            dismissErrorLabel = "Dismiss",
            exportDocxButton = "Word (.docx)",
            docxExportedNotice = "Court decision Word (.docx) exported (Power Geez Unicode1, 12pt).",
            docxExportFailedNotice = "Failed to export Word (.docx) document.",
            sidebarSearchHint = "Filter docket or title...",
            sidebarCasesCountFormat = "%1\$d cases",
            chatUserLabel = "Judge",
            shareButton = "Share",
            printButton = "Print",
            shareDocxBtn = "Share Word",
            sharePdfBtn = "Share PDF",
            shareFailedNotice = "Could not share document.",
            printFailedNotice = "Could not start printing.",
            scanEnhanceLabel = "Smart Scan Clean-up",
            scanEnhanceHint = "Sharpens contrast for photographed pleadings",
            photosPreparedBadgeFormat = "%1\$d ready",
            ethDatePickerTitle = "Ethiopian Calendar Date",
            ethDateApplyBtn = "Apply Date",
            ethDateTodayBtn = "Today",
            undoBtn = "Undo",
            redoBtn = "Redo",
            historyBtn = "History",
            historyDialogTitle = "Draft Version History",
            historyEmptyLabel = "No draft revisions saved yet.",
            historyRestoreBtn = "Restore",
            historyRestoredNotice = "Draft revision restored.",
            historyWordsFormat = "%1\$d words",
            remindersBtn = "Reminders",
            remindersDialogTitle = "Hearing Reminders",
            reminderAddBtn = "Schedule",
            reminderEmptyLabel = "No hearing reminders scheduled yet.",
            reminderNoteHint = "e.g. For judgment / witness hearing",
            reminderTimeLabel = "Time",
            reminderSavedNotice = "Hearing reminder scheduled.",
            reminderDeletedNotice = "Reminder removed.",
            citationsBtn = "Citations",
            citationsDialogTitle = "Quick Legal Citations & Clauses",
            citationsInsertBtn = "Insert",
            citationsInsertedNotice = "Clause inserted into draft.",
            offlineCacheLoadedNotice = "Loaded from offline cache",
        ),
    )
}
