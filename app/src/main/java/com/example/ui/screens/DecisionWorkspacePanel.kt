package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddAlarm
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ai.CaseReadinessAssessment
import com.example.data.ai.JudicialTemplates
import com.example.data.model.AppLanguage
import com.example.data.model.CaseJudicialMeta
import com.example.data.model.DraftGrade
import com.example.data.model.JudicialTemplateType
import com.example.ui.i18n.ZemeniStrings
import com.example.ui.theme.ZemeniBgCard
import com.example.ui.theme.ZemeniBgElevated
import com.example.ui.theme.ZemeniBgSurface
import com.example.ui.theme.ZemeniBorder
import com.example.ui.theme.ZemeniCyan
import com.example.ui.theme.ZemeniCyanBorder
import com.example.ui.theme.ZemeniCyanLight
import com.example.ui.theme.ZemeniCyanSoft
import com.example.ui.theme.ZemeniDanger
import com.example.ui.theme.ZemeniGold
import com.example.ui.theme.ZemeniGoldBorder
import com.example.ui.theme.ZemeniGoldBright
import com.example.ui.theme.ZemeniGoldLight
import com.example.ui.theme.ZemeniGoldSoft
import com.example.ui.theme.ZemeniOnGold
import com.example.ui.theme.ZemeniSuccess
import com.example.ui.theme.ZemeniTextMain
import com.example.ui.theme.ZemeniTextMuted
import com.example.ui.viewmodel.DraftRefineTurn
import com.example.ui.viewmodel.VoiceDictationTarget
import com.example.util.AttachedCaseDocument
import java.util.Locale

private val ZemeniReadinessBlue = Color(0xFF93C5FD)
private val ZemeniDefendantBlue = Color(0xFF60A5FA)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DecisionWorkspacePanel(
    strings: ZemeniStrings,
    language: AppLanguage,
    activeCaseId: String,
    meta: CaseJudicialMeta,
    styleExemplarCount: Int,
    plaintiffPleadings: String,
    defendantPleadings: String,
    witnessNotes: String,
    plaintiffImages: List<Uri>,
    defendantImages: List<Uri>,
    witnessImages: List<Uri>,
    plaintiffDocs: List<AttachedCaseDocument>,
    defendantDocs: List<AttachedCaseDocument>,
    witnessDocs: List<AttachedCaseDocument>,
    voiceDictationTarget: VoiceDictationTarget,
    isRecording: Boolean,
    isTranscribingAudio: Boolean,
    isAssessingReadiness: Boolean,
    caseReadiness: CaseReadinessAssessment?,
    draftText: String,
    draftGrade: DraftGrade,
    isCaseArchived: Boolean,
    refineInput: String,
    refineTurns: List<DraftRefineTurn>,
    isGenerating: Boolean,
    isDirectDecisionGenerating: Boolean,
    isSpeaking: Boolean,
    errorMessage: String? = null,
    onDismissError: () -> Unit = {},
    onNewCaseClick: () -> Unit,
    onMetaChange: (CaseJudicialMeta) -> Unit,
    onVoiceTargetChange: (VoiceDictationTarget) -> Unit,
    onToggleVoice: () -> Unit,
    onPickAudioFile: () -> Unit,
    onPlaintiffPleadingsChange: (String) -> Unit,
    onDefendantPleadingsChange: (String) -> Unit,
    onWitnessNotesChange: (String) -> Unit,
    onPickPlaintiffPhotos: () -> Unit,
    onPickPlaintiffDocs: () -> Unit,
    onRemovePlaintiffPhoto: (Int) -> Unit,
    onRemovePlaintiffDoc: (Int) -> Unit,
    onPickDefendantPhotos: () -> Unit,
    onPickDefendantDocs: () -> Unit,
    onRemoveDefendantPhoto: (Int) -> Unit,
    onRemoveDefendantDoc: (Int) -> Unit,
    onPickWitnessPhotos: () -> Unit,
    onPickWitnessDocs: () -> Unit,
    onRemoveWitnessPhoto: (Int) -> Unit,
    onRemoveWitnessDoc: (Int) -> Unit,
    onAssessReadiness: () -> Unit,
    onPrepareDirectDecision: () -> Unit,
    onDraftTextChange: (String) -> Unit,
    onDraftGradeChange: (DraftGrade) -> Unit,
    onSaveExcellentToArchives: () -> Unit,
    onRefineInputChange: (String) -> Unit,
    onRefineDraft: (String?) -> Unit,
    onSpeakDraft: () -> Unit,
    onCopyDraft: () -> Unit,
    onExportTxt: () -> Unit,
    onExportDocx: () -> Unit = {},
    onExportLockedPdf: () -> Unit,
    onOpenWordSheet: () -> Unit,
    onSaveDraft: () -> Unit,
    onOpenFullChat: (String?) -> Unit,
    enhanceDocumentScan: Boolean = true,
    preparedPhotoCount: Int = 0,
    canUndoDraft: Boolean = false,
    canRedoDraft: Boolean = false,
    reminderCount: Int = 0,
    onToggleEnhanceScan: (Boolean) -> Unit = {},
    onOpenEthDatePicker: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
    onUndoDraft: () -> Unit = {},
    onRedoDraft: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenCitations: () -> Unit = {},
    onShareDocx: () -> Unit = {},
    onSharePdf: () -> Unit = {},
    onPrintPdf: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var judgesText by remember(activeCaseId) { mutableStateOf(meta.judges.joinToString("፣ ")) }
    var isViewerMode by remember { mutableStateOf(true) }
    var assistantExpanded by remember { mutableStateOf(false) }

    val activeTemplateLabel = remember(meta.templateType, language) {
        if (language == AppLanguage.AMHARIC) meta.templateType.amharicLabel else meta.templateType.englishLabel
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!errorMessage.isNullOrBlank()) {
            InlineErrorBanner(
                message = errorMessage,
                dismissLabel = strings.dismissErrorLabel,
                onDismiss = onDismissError,
            )
        }

        // 1. CASE METADATA + EMBEDDED VOICE DICTATION CARD (Screenshot 2)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ZemeniBgCard,
            border = BorderStroke(1.dp, ZemeniBorder),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.caseMetadataTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = ZemeniGoldLight,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onNewCaseClick)
                            .testTag("metadata_new_case_pill_btn"),
                        shape = RoundedCornerShape(999.dp),
                        color = ZemeniSuccess.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ZemeniSuccess.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.NoteAdd,
                                contentDescription = strings.newCasePillBtn,
                                tint = ZemeniSuccess,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.newCasePillBtn,
                                style = MaterialTheme.typography.labelMedium,
                                color = ZemeniSuccess,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = meta.fileNumber,
                        onValueChange = { onMetaChange(meta.copy(fileNumber = it)) },
                        label = {
                            Text(
                                text = strings.docketNumberLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        placeholder = { Text(strings.docketNumberHint) },
                        singleLine = true,
                        colors = zemeniFieldColors(),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = ZemeniTextMain),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("meta_docket_input"),
                    )
                    OutlinedTextField(
                        value = meta.ethiopianDate,
                        onValueChange = { onMetaChange(meta.copy(ethiopianDate = it)) },
                        label = {
                            Text(
                                text = strings.ethDateLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        placeholder = { Text(strings.ethDateHint) },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(
                                onClick = onOpenEthDatePicker,
                                modifier = Modifier.testTag("meta_date_picker_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = strings.ethDatePickerTitle,
                                    tint = ZemeniGoldLight,
                                )
                            }
                        },
                        colors = zemeniFieldColors(),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = ZemeniTextMain),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("meta_date_input"),
                    )
                }

                // Hearing reminders quick launcher
                Surface(
                    onClick = onOpenReminders,
                    shape = RoundedCornerShape(12.dp),
                    color = ZemeniCyanSoft,
                    border = BorderStroke(1.dp, ZemeniCyanBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_hearing_reminders_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddAlarm,
                            contentDescription = strings.remindersBtn,
                            tint = ZemeniCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (reminderCount > 0) "${strings.remindersBtn} ($reminderCount)" else strings.remindersBtn,
                            style = MaterialTheme.typography.labelLarge,
                            color = ZemeniCyanLight,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Text(
                    text = strings.caseDecisionTypeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = ZemeniTextMain,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        JudicialTemplateType.APPEAL_JUDGMENT to strings.templateAppealLabel,
                        JudicialTemplateType.DIRECT_JUDGMENT to strings.templateDirectLabel,
                        JudicialTemplateType.RULING to strings.templateRulingLabel,
                    ).forEach { (tpl, label) ->
                        val selected = meta.templateType == tpl
                        FilterChip(
                            selected = selected,
                            onClick = { onMetaChange(meta.copy(templateType = tpl)) },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ZemeniBgSurface,
                                selectedContainerColor = ZemeniGoldSoft,
                                selectedLabelColor = ZemeniGoldLight,
                                labelColor = ZemeniTextMuted,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ZemeniBorder,
                                selectedBorderColor = ZemeniGold,
                            ),
                            modifier = Modifier.testTag("template_chip_${tpl.name.lowercase()}"),
                        )
                    }
                }

                OutlinedTextField(
                    value = judgesText,
                    onValueChange = { raw ->
                        judgesText = raw
                        val parsed = raw.split(',', '፣', ';')
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                        onMetaChange(meta.copy(judges = parsed.ifEmpty { listOf(JudicialTemplates.DEFAULT_JUDGE) }))
                    },
                    label = { Text(strings.judgesLabel) },
                    placeholder = { Text(strings.judgesHint) },
                    singleLine = true,
                    colors = zemeniFieldColors(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = ZemeniTextMain),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meta_judges_input"),
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = strings.quickAddJudgesLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = ZemeniTextMuted,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .padding(end = 2.dp),
                    )
                    JudicialTemplates.QUICK_ADD_JUDGES.forEach { judgeName ->
                        val active = meta.judges.any { it == judgeName }
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val current = meta.judges.toMutableList()
                                    if (active && current.size > 1) {
                                        current.remove(judgeName)
                                    } else if (!active) {
                                        current.add(judgeName)
                                    }
                                    judgesText = current.joinToString("፣ ")
                                    onMetaChange(meta.copy(judges = current))
                                }
                                .testTag("quick_judge_${judgeName.hashCode()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) ZemeniSuccess.copy(alpha = 0.16f) else ZemeniBgSurface,
                            border = BorderStroke(1.dp, if (active) ZemeniSuccess else ZemeniBorder),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = judgeName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) ZemeniSuccess else ZemeniTextMuted,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = meta.judgeDirection,
                    onValueChange = { onMetaChange(meta.copy(judgeDirection = it)) },
                    placeholder = {
                        Text(
                            text = strings.judgeDirectionHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZemeniTextMuted,
                        )
                    },
                    colors = zemeniFieldColors(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = ZemeniTextMain),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 84.dp, max = 150.dp)
                        .testTag("meta_judge_direction_input"),
                )

                // Embedded Emerald-Bordered Voice Dictation / Audio -> Text Box (Screenshot 2)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ZemeniBgSurface,
                    border = BorderStroke(1.dp, ZemeniSuccess.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_dictation_box"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = null,
                                tint = ZemeniSuccess,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.voiceDictationTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = ZemeniReadinessBlue,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                VoiceDictationTarget.JUDGE_DIRECTION to strings.voiceTargetJudgeBtn,
                                VoiceDictationTarget.PLAINTIFF_NOTES to strings.voiceTargetPlaintiffBtn,
                                VoiceDictationTarget.DEFENDANT_NOTES to strings.voiceTargetDefendantBtn,
                            ).forEach { (target, label) ->
                                val selected = voiceDictationTarget == target
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onVoiceTargetChange(target) }
                                        .testTag("voice_target_${target.name.lowercase()}"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) ZemeniGoldSoft else ZemeniBgCard,
                                    border = BorderStroke(1.dp, if (selected) ZemeniGold else ZemeniBorder),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) ZemeniGoldLight else ZemeniTextMuted,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = onToggleVoice,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isRecording) ZemeniDanger else ZemeniCyanBorder,
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isRecording) ZemeniDanger.copy(alpha = 0.16f) else ZemeniBgCard,
                                    contentColor = if (isRecording) ZemeniDanger else ZemeniReadinessBlue,
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("dictation_speak_btn"),
                            ) {
                                Icon(
                                    imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                                    contentDescription = if (isRecording) strings.stopSpeakingBtn else strings.speakNowBtn,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isRecording) strings.stopSpeakingBtn else strings.speakNowBtn,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            OutlinedButton(
                                onClick = onPickAudioFile,
                                enabled = !isTranscribingAudio,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ZemeniSuccess.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = ZemeniSuccess.copy(alpha = 0.12f),
                                    contentColor = ZemeniSuccess,
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("dictation_audio_file_btn"),
                            ) {
                                if (isTranscribingAudio) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        color = ZemeniSuccess,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.AudioFile,
                                        contentDescription = strings.audioFileToTextBtn,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.audioFileToTextBtn,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Smart Document Scan Clean-up toggle chip + prepared photo badge
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            FilterChip(
                selected = enhanceDocumentScan,
                onClick = { onToggleEnhanceScan(!enhanceDocumentScan) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.AutoFixHigh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = {
                    Text(
                        text = strings.scanEnhanceLabel,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ZemeniGoldSoft,
                    selectedLabelColor = ZemeniGoldLight,
                    selectedLeadingIconColor = ZemeniGoldLight,
                    labelColor = ZemeniTextMuted,
                    iconColor = ZemeniTextMuted,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = enhanceDocumentScan,
                    borderColor = ZemeniBorder,
                    selectedBorderColor = ZemeniGoldBorder,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("smart_scan_enhance_chip"),
            )
            if (preparedPhotoCount > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ZemeniSuccess.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ZemeniSuccess.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = ZemeniSuccess,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = String.format(Locale.getDefault(), strings.photosPreparedBadgeFormat, preparedPhotoCount),
                            color = ZemeniSuccess,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        // 2. THREE NUMBERED EVIDENCE UPLOADERS (Screenshot 1 + Witness Statements)
        CaseEvidenceUploaderCard(
            title = strings.plaintiffPhotosTitle,
            subtitle = strings.plaintiffPhotosSubtitle,
            selectPhotosLabel = String.format(Locale.getDefault(), strings.selectMultiplePhotosBtn, plaintiffImages.size),
            selectDocsLabel = String.format(Locale.getDefault(), strings.selectDocumentsBtn, plaintiffDocs.size),
            selectedPhotosText = String.format(Locale.getDefault(), strings.selectedPhotosCountFormat, plaintiffImages.size),
            selectedDocsText = String.format(Locale.getDefault(), strings.selectedDocsCountFormat, plaintiffDocs.size),
            textHint = strings.plaintiffPleadingsHint,
            pleadingsText = plaintiffPleadings,
            images = plaintiffImages,
            docs = plaintiffDocs,
            accentColor = ZemeniSuccess,
            borderColor = ZemeniBorder,
            pillBorderColor = ZemeniSuccess.copy(alpha = 0.65f),
            pillFillColor = ZemeniSuccess.copy(alpha = 0.16f),
            onPickPhotos = onPickPlaintiffPhotos,
            onPickDocs = onPickPlaintiffDocs,
            onRemovePhoto = onRemovePlaintiffPhoto,
            onRemoveDoc = onRemovePlaintiffDoc,
            onTextChange = onPlaintiffPleadingsChange,
            pickPhotosTag = "plaintiff_pick_photos_btn",
            pickDocsTag = "plaintiff_pick_docs_btn",
            textFieldTag = "plaintiff_pleadings_input",
        )

        CaseEvidenceUploaderCard(
            title = strings.defendantPhotosTitle,
            subtitle = strings.defendantPhotosSubtitle,
            selectPhotosLabel = String.format(Locale.getDefault(), strings.selectMultiplePhotosBtn, defendantImages.size),
            selectDocsLabel = String.format(Locale.getDefault(), strings.selectDocumentsBtn, defendantDocs.size),
            selectedPhotosText = String.format(Locale.getDefault(), strings.selectedPhotosCountFormat, defendantImages.size),
            selectedDocsText = String.format(Locale.getDefault(), strings.selectedDocsCountFormat, defendantDocs.size),
            textHint = strings.defendantPleadingsHint,
            pleadingsText = defendantPleadings,
            images = defendantImages,
            docs = defendantDocs,
            accentColor = ZemeniDefendantBlue,
            borderColor = ZemeniBorder,
            pillBorderColor = ZemeniDefendantBlue.copy(alpha = 0.65f),
            pillFillColor = ZemeniDefendantBlue.copy(alpha = 0.14f),
            onPickPhotos = onPickDefendantPhotos,
            onPickDocs = onPickDefendantDocs,
            onRemovePhoto = onRemoveDefendantPhoto,
            onRemoveDoc = onRemoveDefendantDoc,
            onTextChange = onDefendantPleadingsChange,
            pickPhotosTag = "defendant_pick_photos_btn",
            pickDocsTag = "defendant_pick_docs_btn",
            textFieldTag = "defendant_pleadings_input",
        )

        CaseEvidenceUploaderCard(
            title = strings.witnessDocsTitle,
            subtitle = strings.witnessDocsSubtitle,
            selectPhotosLabel = String.format(Locale.getDefault(), strings.selectMultiplePhotosBtn, witnessImages.size),
            selectDocsLabel = String.format(Locale.getDefault(), strings.selectDocumentsBtn, witnessDocs.size),
            selectedPhotosText = String.format(Locale.getDefault(), strings.selectedPhotosCountFormat, witnessImages.size),
            selectedDocsText = String.format(Locale.getDefault(), strings.selectedDocsCountFormat, witnessDocs.size),
            textHint = strings.witnessNotesHint,
            pleadingsText = witnessNotes,
            images = witnessImages,
            docs = witnessDocs,
            accentColor = ZemeniGoldLight,
            borderColor = ZemeniBorder,
            pillBorderColor = ZemeniGoldBorder,
            pillFillColor = ZemeniGoldSoft,
            onPickPhotos = onPickWitnessPhotos,
            onPickDocs = onPickWitnessDocs,
            onRemovePhoto = onRemoveWitnessPhoto,
            onRemoveDoc = onRemoveWitnessDoc,
            onTextChange = onWitnessNotesChange,
            pickPhotosTag = "witness_pick_photos_btn",
            pickDocsTag = "witness_pick_docs_btn",
            textFieldTag = "witness_notes_input",
        )

        // 3. CASE READINESS & TRIAGE CARD (Screenshots 1 & 3)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ZemeniBgCard,
            border = BorderStroke(1.dp, ZemeniCyanBorder.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("case_readiness_card"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.FactCheck,
                        contentDescription = null,
                        tint = ZemeniReadinessBlue,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = strings.readinessSectionTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = ZemeniReadinessBlue,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = strings.readinessSectionSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZemeniTextMuted,
                        )
                    }
                }

                OutlinedButton(
                    onClick = onAssessReadiness,
                    enabled = !isAssessingReadiness && !isGenerating,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ZemeniDefendantBlue.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ZemeniBgSurface,
                        contentColor = ZemeniReadinessBlue,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("assess_readiness_btn"),
                ) {
                    if (isAssessingReadiness) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = ZemeniReadinessBlue,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FactCheck,
                            contentDescription = strings.readinessActionBtn,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.readinessActionBtn,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (caseReadiness != null) {
                    val scoreColor = when {
                        caseReadiness.score >= 75 -> ZemeniSuccess
                        caseReadiness.score >= 45 -> ZemeniGoldBright
                        else -> ZemeniDanger
                    }
                    val suggestedLabel = if (language == AppLanguage.AMHARIC) {
                        caseReadiness.suggestedTemplate.amharicLabel
                    } else {
                        caseReadiness.suggestedTemplate.englishLabel
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ZemeniBgSurface,
                        border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("case_readiness_result"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = String.format(
                                        Locale.getDefault(),
                                        strings.readinessScoreFormat,
                                        caseReadiness.score,
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = scoreColor,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { caseReadiness.score / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = scoreColor,
                                trackColor = ZemeniBgElevated,
                            )
                            if (caseReadiness.summaryNote.isNotBlank()) {
                                Text(
                                    text = caseReadiness.summaryNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZemeniTextMain,
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "${strings.readinessSuggestedTypeLabel} $suggestedLabel",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ZemeniGoldLight,
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                )
                                if (caseReadiness.suggestedTemplate != meta.templateType) {
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable {
                                                onMetaChange(meta.copy(templateType = caseReadiness.suggestedTemplate))
                                            }
                                            .testTag("apply_suggested_template_btn"),
                                        shape = RoundedCornerShape(999.dp),
                                        color = ZemeniGoldSoft,
                                        border = BorderStroke(1.dp, ZemeniGold),
                                    ) {
                                        Text(
                                            text = strings.applySuggestedTypeBtn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ZemeniGoldLight,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                            if (caseReadiness.missingItems.isNotEmpty()) {
                                Text(
                                    text = strings.readinessMissingDocsLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZemeniReadinessBlue,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                caseReadiness.missingItems.forEach { item ->
                                    Text(
                                        text = "• $item",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZemeniTextMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. ARCHIVE STYLE LEARNING LINE + BRIGHT GOLD DIRECT DECISION CTA (Screenshots 1 & 3)
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "📚",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = String.format(
                    Locale.getDefault(),
                    strings.styleLearningLiveFormat,
                    styleExemplarCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = ZemeniSuccess,
                fontWeight = FontWeight.Medium,
            )
        }

        Button(
            onClick = onPrepareDirectDecision,
            enabled = !isGenerating,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .testTag("prepare_direct_decision_btn"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ZemeniGoldBright,
                contentColor = ZemeniOnGold,
            ),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        ) {
            if (isGenerating && isDirectDecisionGenerating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = ZemeniOnGold,
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Gavel,
                    contentDescription = strings.prepareDirectDecisionBtn,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.prepareDirectDecisionBtn,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }

        if (isGenerating && isDirectDecisionGenerating) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ZemeniBgCard,
                border = BorderStroke(1.dp, ZemeniGoldBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("direct_decision_progress_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = strings.directDecisionGeneratingNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZemeniGoldLight,
                        fontWeight = FontWeight.SemiBold,
                    )
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = ZemeniGold,
                        trackColor = ZemeniBgElevated,
                    )
                }
            }
        }

        // 5. GENERATED DRAFT CARD (Screenshot 3)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ZemeniBgCard,
            border = BorderStroke(1.dp, ZemeniBorder),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = strings.generatedDraftHeader,
                            style = MaterialTheme.typography.titleMedium,
                            color = ZemeniGoldLight,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "$activeTemplateLabel • መ/ቁ ${meta.fileNumber.ifBlank { "---" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZemeniTextMuted,
                        )
                    }
                    if (draftText.isNotBlank() || !isViewerMode) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ModeTogglePill(
                                icon = Icons.Filled.Visibility,
                                label = strings.draftViewModeLabel,
                                selected = isViewerMode,
                                onClick = { isViewerMode = true },
                                modifier = Modifier.testTag("draft_viewer_mode_btn"),
                            )
                            ModeTogglePill(
                                icon = Icons.Filled.Edit,
                                label = strings.draftEditModeLabel,
                                selected = !isViewerMode,
                                onClick = { isViewerMode = false },
                                modifier = Modifier.testTag("draft_edit_mode_btn"),
                            )
                        }
                    }
                }

                if (draftText.isNotBlank() || !isViewerMode) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Undo / Redo / History / Citations
                        IconButton(
                            onClick = onUndoDraft,
                            enabled = canUndoDraft,
                            modifier = Modifier.testTag("draft_undo_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = strings.undoBtn,
                                tint = if (canUndoDraft) ZemeniGoldLight else ZemeniTextMuted.copy(alpha = 0.4f),
                            )
                        }
                        IconButton(
                            onClick = onRedoDraft,
                            enabled = canRedoDraft,
                            modifier = Modifier.testTag("draft_redo_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Redo,
                                contentDescription = strings.redoBtn,
                                tint = if (canRedoDraft) ZemeniGoldLight else ZemeniTextMuted.copy(alpha = 0.4f),
                            )
                        }
                        SecondaryActionButton(
                            icon = Icons.Filled.History,
                            label = strings.historyBtn,
                            onClick = onOpenHistory,
                            modifier = Modifier.testTag("draft_history_btn"),
                        )
                        SecondaryActionButton(
                            icon = Icons.Filled.AutoStories,
                            label = strings.citationsBtn,
                            isCyan = true,
                            onClick = onOpenCitations,
                            modifier = Modifier.testTag("draft_citations_btn"),
                        )
                        SecondaryActionButton(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            label = if (isSpeaking) strings.stopReadingButton else strings.readAloudButton,
                            isCyan = true,
                            onClick = onSpeakDraft,
                        )
                        SecondaryActionButton(
                            icon = Icons.Filled.ContentCopy,
                            label = strings.copyButton,
                            onClick = onCopyDraft,
                        )
                        SecondaryActionButton(
                            icon = Icons.Filled.Download,
                            label = strings.exportTxtButton,
                            onClick = onExportTxt,
                        )
                        if (draftText.isNotBlank()) {
                            SecondaryActionButton(
                                icon = Icons.Filled.Description,
                                label = strings.exportDocxButton,
                                isCyan = true,
                                onClick = onExportDocx,
                                modifier = Modifier.testTag("export_docx_btn"),
                            )
                            SecondaryActionButton(
                                icon = Icons.Filled.Share,
                                label = strings.shareDocxBtn,
                                onClick = onShareDocx,
                                modifier = Modifier.testTag("share_docx_btn"),
                            )
                        }
                        SecondaryActionButton(
                            icon = Icons.Filled.PictureAsPdf,
                            label = strings.exportLockedPdfButton,
                            isCyan = true,
                            onClick = onExportLockedPdf,
                            modifier = Modifier.testTag("export_locked_pdf_btn"),
                        )
                        if (draftText.isNotBlank()) {
                            SecondaryActionButton(
                                icon = Icons.Filled.Share,
                                label = strings.sharePdfBtn,
                                onClick = onSharePdf,
                                modifier = Modifier.testTag("share_pdf_btn"),
                            )
                            SecondaryActionButton(
                                icon = Icons.Filled.Print,
                                label = strings.printButton,
                                onClick = onPrintPdf,
                                modifier = Modifier.testTag("print_pdf_btn"),
                            )
                            SecondaryActionButton(
                                icon = Icons.Filled.Visibility,
                                label = strings.wordSheetOpenButton,
                                onClick = onOpenWordSheet,
                                modifier = Modifier.testTag("draft_word_sheet_btn"),
                            )
                        }
                        SecondaryActionButton(
                            icon = Icons.Filled.Save,
                            label = strings.saveButton,
                            onClick = onSaveDraft,
                            modifier = Modifier.testTag("save_draft_btn"),
                        )
                        if (draftGrade == DraftGrade.EXCELLENT && draftText.isNotBlank()) {
                            GoldActionButton(
                                icon = Icons.Filled.Archive,
                                label = strings.saveToArchiveMenuBtn,
                                isLoading = false,
                                onClick = onSaveExcellentToArchives,
                                modifier = Modifier.testTag("toolbar_save_excellent_to_archives_btn"),
                            )
                        }
                    }
                }

                if (isViewerMode) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ZemeniBgSurface,
                        border = BorderStroke(
                            1.dp,
                            if (draftText.isBlank()) ZemeniBorder else ZemeniGoldBorder,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = if (draftText.isBlank()) 130.dp else 240.dp)
                            .testTag("draft_viewer_surface"),
                    ) {
                        if (draftText.isBlank()) {
                            Text(
                                text = strings.generatedDraftEmptyGuide,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                                color = ZemeniTextMuted,
                                modifier = Modifier.padding(16.dp),
                            )
                        } else {
                            SelectionContainer {
                                Text(
                                    text = draftText,
                                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                                    color = ZemeniTextMain,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = onDraftTextChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp)
                            .testTag("draft_editor_field"),
                        placeholder = {
                            Text(
                                text = strings.draftEditorHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = ZemeniTextMuted,
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = ZemeniTextMain),
                        shape = RoundedCornerShape(14.dp),
                        colors = zemeniFieldColors(),
                    )
                }

                if (draftText.isNotBlank()) {
                    // 3-Tier Grading Bar + Archive Save
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ZemeniBgSurface,
                        border = BorderStroke(1.dp, ZemeniBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("draft_grading_bar"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.draftGradeTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = ZemeniGoldLight,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                DraftGradeTierButton(
                                    icon = Icons.Filled.ThumbDown,
                                    label = strings.gradeBadLabel,
                                    selected = draftGrade == DraftGrade.BAD,
                                    activeBg = ZemeniDanger.copy(alpha = 0.22f),
                                    activeBorder = ZemeniDanger,
                                    activeText = ZemeniTextMain,
                                    onClick = { onDraftGradeChange(DraftGrade.BAD) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("grade_bad_btn"),
                                )
                                DraftGradeTierButton(
                                    icon = Icons.Filled.ThumbUp,
                                    label = strings.gradeGoodLabel,
                                    selected = draftGrade == DraftGrade.GOOD,
                                    activeBg = ZemeniCyanSoft,
                                    activeBorder = ZemeniCyan,
                                    activeText = ZemeniCyanLight,
                                    onClick = { onDraftGradeChange(DraftGrade.GOOD) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("grade_good_btn"),
                                )
                                DraftGradeTierButton(
                                    icon = Icons.Filled.Star,
                                    label = strings.gradeExcellentLabel,
                                    selected = draftGrade == DraftGrade.EXCELLENT,
                                    activeBg = ZemeniGoldSoft,
                                    activeBorder = ZemeniGold,
                                    activeText = ZemeniGoldLight,
                                    onClick = { onDraftGradeChange(DraftGrade.EXCELLENT) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("grade_excellent_btn"),
                                )
                            }
                            Text(
                                text = strings.gradeExcellentNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (draftGrade == DraftGrade.EXCELLENT) ZemeniSuccess else ZemeniTextMuted,
                            )
                            if (draftGrade == DraftGrade.EXCELLENT) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    GoldActionButton(
                                        icon = Icons.Filled.Archive,
                                        label = strings.saveToArchiveMenuBtn,
                                        isLoading = false,
                                        onClick = onSaveExcellentToArchives,
                                        modifier = Modifier.testTag("save_excellent_to_archives_btn"),
                                    )
                                    if (isCaseArchived) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = ZemeniSuccess.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, ZemeniSuccess.copy(alpha = 0.5f)),
                                        ) {
                                            Text(
                                                text = strings.savedToArchivesBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ZemeniSuccess,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Interactive Refinement Box
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ZemeniBgSurface,
                        border = BorderStroke(1.dp, ZemeniCyanBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("draft_refinement_box"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = ZemeniCyanLight,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.refineChatTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ZemeniCyanLight,
                                    )
                                    Text(
                                        text = strings.refineChatSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZemeniTextMuted,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(
                                    strings.refineQuickParagraph,
                                    strings.refineQuickFacts,
                                    strings.refineQuickOrders,
                                ).forEach { quickInstr ->
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 34.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable(enabled = !isGenerating) {
                                                onRefineDraft(quickInstr)
                                            },
                                        shape = RoundedCornerShape(999.dp),
                                        color = ZemeniBgElevated,
                                        border = BorderStroke(1.dp, ZemeniBorder),
                                    ) {
                                        Text(
                                            text = quickInstr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ZemeniTextMain,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }

                            if (refineTurns.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    refineTurns.takeLast(5).forEach { turn ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = ZemeniBgCard,
                                            border = BorderStroke(1.dp, ZemeniBorder),
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Text(
                                                    text = turn.instruction,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = ZemeniTextMain,
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CheckCircle,
                                                        contentDescription = null,
                                                        tint = ZemeniSuccess,
                                                        modifier = Modifier.size(13.dp),
                                                    )
                                                    Text(
                                                        text = turn.resultNotice,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ZemeniSuccess,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = refineInput,
                                    onValueChange = onRefineInputChange,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp, max = 120.dp)
                                        .testTag("refine_draft_input"),
                                    placeholder = {
                                        Text(
                                            text = strings.refineInputHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ZemeniTextMuted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = ZemeniTextMain),
                                    shape = RoundedCornerShape(12.dp),
                                    maxLines = 4,
                                    colors = zemeniFieldColors(),
                                )
                                Button(
                                    onClick = { onRefineDraft(null) },
                                    enabled = !isGenerating && refineInput.isNotBlank(),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("refine_draft_send_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ZemeniGold,
                                        contentColor = ZemeniOnGold,
                                    ),
                                ) {
                                    if (isGenerating && !isDirectDecisionGenerating) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = ZemeniOnGold,
                                            strokeWidth = 2.dp,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = strings.refineSendButton,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = strings.refineSendButton,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. COLLAPSIBLE ASSISTANT CARD ("ወዳጄ እና ረዳት ዳኛዬ Gemini" - Screenshot 3)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ZemeniBgCard,
            border = BorderStroke(1.dp, ZemeniCyanBorder.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("assistant_collapsible_card"),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clickable { assistantExpanded = !assistantExpanded }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = ZemeniReadinessBlue,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = strings.assistantCardTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = ZemeniTextMain,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = String.format(
                                Locale.getDefault(),
                                strings.assistantCardSubtitleFormat,
                                styleExemplarCount,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = ZemeniSuccess,
                        )
                    }
                    Icon(
                        imageVector = if (assistantExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = strings.assistantCardTitle,
                        tint = ZemeniGoldLight,
                        modifier = Modifier.size(22.dp),
                    )
                }

                AnimatedVisibility(visible = assistantExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                strings.quickSummarizeChip to strings.quickSummarizePrompt,
                                strings.quickIssuesChip to strings.quickIssuesPrompt,
                            ).forEach { (chipLabel, promptText) ->
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onOpenFullChat(promptText) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = ZemeniBgSurface,
                                    border = BorderStroke(1.dp, ZemeniCyanBorder),
                                ) {
                                    Text(
                                        text = chipLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ZemeniCyanLight,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { onOpenFullChat(null) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ZemeniCyanSoft,
                                contentColor = ZemeniCyanLight,
                            ),
                            border = BorderStroke(1.dp, ZemeniCyanBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("open_full_gemini_chat_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = strings.openFullChatBtn,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.openFullChatBtn,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }

        // Bottom spacing so the floating emerald Mic FAB never overlaps bottom card controls
        Spacer(modifier = Modifier.height(78.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CaseEvidenceUploaderCard(
    title: String,
    subtitle: String,
    selectPhotosLabel: String,
    selectDocsLabel: String,
    selectedPhotosText: String,
    selectedDocsText: String,
    textHint: String,
    pleadingsText: String,
    images: List<Uri>,
    docs: List<AttachedCaseDocument>,
    accentColor: Color,
    borderColor: Color,
    pillBorderColor: Color,
    pillFillColor: Color,
    onPickPhotos: () -> Unit,
    onPickDocs: () -> Unit,
    onRemovePhoto: (Int) -> Unit,
    onRemoveDoc: (Int) -> Unit,
    onTextChange: (String) -> Unit,
    pickPhotosTag: String,
    pickDocsTag: String,
    textFieldTag: String,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ZemeniBgCard,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZemeniTextMuted,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onPickPhotos,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, pillBorderColor),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = pillFillColor,
                        contentColor = accentColor,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag(pickPhotosTag),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddPhotoAlternate,
                        contentDescription = selectPhotosLabel,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = selectPhotosLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                OutlinedButton(
                    onClick = onPickDocs,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, pillBorderColor),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ZemeniBgSurface,
                        contentColor = accentColor,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag(pickDocsTag),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AttachFile,
                        contentDescription = selectDocsLabel,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = selectDocsLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            if (images.isNotEmpty()) {
                Text(
                    text = selectedPhotosText,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    images.forEachIndexed { index, uri ->
                        Box(modifier = Modifier.size(74.dp)) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Page ${index + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, pillBorderColor, RoundedCornerShape(10.dp)),
                            )
                            Surface(
                                color = Color.Black.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(4.dp),
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(ZemeniDanger)
                                    .clickable { onRemovePhoto(index) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (docs.isNotEmpty()) {
                Text(
                    text = selectedDocsText,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    docs.forEachIndexed { index, doc ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ZemeniBgElevated,
                            border = BorderStroke(1.dp, pillBorderColor),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Description,
                                    contentDescription = doc.extensionBadge,
                                    tint = accentColor,
                                    modifier = Modifier.size(15.dp),
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = accentColor.copy(alpha = 0.18f),
                                ) {
                                    Text(
                                        text = doc.extensionBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accentColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                                Text(
                                    text = doc.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZemeniTextMain,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .widthIn(max = 180.dp)
                                        .padding(end = 2.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(ZemeniDanger.copy(alpha = 0.85f))
                                        .clickable { onRemoveDoc(index) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove document",
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = pleadingsText,
                onValueChange = onTextChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 84.dp, max = 160.dp)
                    .testTag(textFieldTag),
                placeholder = {
                    Text(
                        text = textHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZemeniTextMuted,
                    )
                },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = ZemeniTextMain),
                shape = RoundedCornerShape(14.dp),
                colors = zemeniFieldColors(),
            )
        }
    }
}
