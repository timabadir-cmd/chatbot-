package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Visibility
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
import com.example.data.ai.JudicialTemplates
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
import com.example.ui.theme.ZemeniGoldLight
import com.example.ui.theme.ZemeniGoldSoft
import com.example.ui.theme.ZemeniOnGold
import com.example.ui.theme.ZemeniSuccess
import com.example.ui.theme.ZemeniTextMain
import com.example.ui.theme.ZemeniTextMuted
import com.example.ui.viewmodel.DraftRefineTurn
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DecisionWorkspacePanel(
    strings: ZemeniStrings,
    activeCaseId: String,
    meta: CaseJudicialMeta,
    plaintiffPleadings: String,
    defendantPleadings: String,
    plaintiffImages: List<Uri>,
    defendantImages: List<Uri>,
    summaryText: String,
    draftText: String,
    draftGrade: DraftGrade,
    refineInput: String,
    refineTurns: List<DraftRefineTurn>,
    isGenerating: Boolean,
    twoStepStage: Int,
    isSpeaking: Boolean,
    onMetaChange: (CaseJudicialMeta) -> Unit,
    onPlaintiffPleadingsChange: (String) -> Unit,
    onDefendantPleadingsChange: (String) -> Unit,
    onPickPlaintiffPhotos: () -> Unit,
    onRemovePlaintiffPhoto: (Int) -> Unit,
    onPickDefendantPhotos: () -> Unit,
    onRemoveDefendantPhoto: (Int) -> Unit,
    onPrepareTwoStepDecision: () -> Unit,
    onSummaryChange: (String) -> Unit,
    onSaveSummary: () -> Unit,
    onDraftTextChange: (String) -> Unit,
    onDraftGradeChange: (DraftGrade) -> Unit,
    onRefineInputChange: (String) -> Unit,
    onRefineDraft: (String?) -> Unit,
    onSpeakDraft: () -> Unit,
    onCopyDraft: () -> Unit,
    onExportTxt: () -> Unit,
    onExportLockedPdf: () -> Unit,
    onOpenWordSheet: () -> Unit,
    onSaveDraft: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var judgesText by remember(activeCaseId) { mutableStateOf(meta.judges.joinToString("፣ ")) }
    var isExtractionExpanded by remember { mutableStateOf(true) }
    var isViewerMode by remember { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. CASE METADATA CARD
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ZemeniBgCard,
            border = BorderStroke(1.dp, ZemeniGoldBorder),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Gavel,
                        contentDescription = null,
                        tint = ZemeniGoldLight,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = strings.caseMetadataTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = ZemeniGoldLight,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = meta.fileNumber,
                        onValueChange = { onMetaChange(meta.copy(fileNumber = it)) },
                        label = { Text(strings.docketNumberLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        placeholder = { Text(strings.docketNumberHint) },
                        singleLine = true,
                        colors = zemeniFieldColors(),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = ZemeniTextMain),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("meta_docket_input"),
                    )
                    OutlinedTextField(
                        value = meta.ethiopianDate,
                        onValueChange = { onMetaChange(meta.copy(ethiopianDate = it)) },
                        label = { Text(strings.ethDateLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        placeholder = { Text(strings.ethDateHint) },
                        singleLine = true,
                        colors = zemeniFieldColors(),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = ZemeniTextMain),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("meta_date_input"),
                    )
                }

                Text(
                    text = strings.caseDecisionTypeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = ZemeniGoldLight,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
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
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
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
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meta_judges_input"),
                )

                // Quick-add judge chips (ኑህ መሀመድ, አብራሂም ረሺድ, ቲማጅ አብዱልቃድር)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    JudicialTemplates.QUICK_ADD_JUDGES.forEach { judgeName ->
                        val active = meta.judges.any { it == judgeName }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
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
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) ZemeniCyanSoft else ZemeniBgElevated,
                            border = BorderStroke(1.dp, if (active) ZemeniCyan else ZemeniBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (active) Icons.Filled.CheckCircle else Icons.Filled.Add,
                                    contentDescription = judgeName,
                                    tint = if (active) ZemeniCyanLight else ZemeniTextMuted,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = judgeName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) ZemeniCyanLight else ZemeniTextMain,
                                )
                            }
                        }
                    }
                }

                // Optional Judge's Preliminary Direction
                OutlinedTextField(
                    value = meta.judgeDirection,
                    onValueChange = { onMetaChange(meta.copy(judgeDirection = it)) },
                    label = { Text(strings.judgeDirectionLabel) },
                    placeholder = {
                        Text(
                            text = strings.judgeDirectionHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZemeniTextMuted,
                        )
                    },
                    colors = zemeniFieldColors(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = ZemeniTextMain),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 76.dp, max = 140.dp)
                        .testTag("meta_judge_direction_input"),
                )
            }
        }

        // 2. DUAL MULTI-IMAGE UPLOADERS (Plaintiff Claim Photos + Defendant Defense Photos)
        PleadingImageUploaderCard(
            title = strings.plaintiffPhotosTitle,
            subtitle = strings.plaintiffPhotosSubtitle,
            selectButtonLabel = strings.selectMultiplePhotosBtn,
            selectedCountText = String.format(Locale.getDefault(), strings.selectedPhotosCountFormat, plaintiffImages.size),
            textHint = strings.plaintiffPleadingsHint,
            pleadingsText = plaintiffPleadings,
            images = plaintiffImages,
            accentColor = ZemeniGoldLight,
            borderColor = ZemeniGoldBorder,
            onPickPhotos = onPickPlaintiffPhotos,
            onRemovePhoto = onRemovePlaintiffPhoto,
            onTextChange = onPlaintiffPleadingsChange,
            pickButtonTag = "plaintiff_pick_photos_btn",
            textFieldTag = "plaintiff_pleadings_input",
        )

        PleadingImageUploaderCard(
            title = strings.defendantPhotosTitle,
            subtitle = strings.defendantPhotosSubtitle,
            selectButtonLabel = strings.selectMultiplePhotosBtn,
            selectedCountText = String.format(Locale.getDefault(), strings.selectedPhotosCountFormat, defendantImages.size),
            textHint = strings.defendantPleadingsHint,
            pleadingsText = defendantPleadings,
            images = defendantImages,
            accentColor = ZemeniCyanLight,
            borderColor = ZemeniCyanBorder,
            onPickPhotos = onPickDefendantPhotos,
            onRemovePhoto = onRemoveDefendantPhoto,
            onTextChange = onDefendantPleadingsChange,
            pickButtonTag = "defendant_pick_photos_btn",
            textFieldTag = "defendant_pleadings_input",
        )

        // 3. PROMINENT TWO-STEP DECISION BUTTON + PROGRESS INDICATOR
        Button(
            onClick = onPrepareTwoStepDecision,
            enabled = !isGenerating,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("prepare_decision_and_issues_btn"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ZemeniGold,
                contentColor = ZemeniOnGold,
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (isGenerating && twoStepStage > 0) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = ZemeniOnGold,
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = strings.prepareDecisionAndIssuesBtn,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.prepareDecisionAndIssuesBtn,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }

        if (isGenerating && twoStepStage > 0) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ZemeniBgCard,
                border = BorderStroke(1.dp, ZemeniCyanBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("two_step_progress_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (twoStepStage == 1) strings.step1ExtractingNotice else strings.step2DraftingNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (twoStepStage == 1) ZemeniCyanLight else ZemeniGoldLight,
                        fontWeight = FontWeight.SemiBold,
                    )
                    LinearProgressIndicator(
                        progress = { if (twoStepStage == 1) 0.45f else 0.88f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = if (twoStepStage == 1) ZemeniCyan else ZemeniGold,
                        trackColor = ZemeniBgElevated,
                    )
                }
            }
        }

        // 4. EXTRACTED CASE CHRONOLOGY & FRAMED ISSUES (STEP 1 RESULT)
        if (summaryText.isNotBlank() || twoStepStage == 1) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ZemeniBgCard,
                border = BorderStroke(1.dp, ZemeniCyanBorder),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isExtractionExpanded = !isExtractionExpanded },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.extractedIssuesSectionTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = ZemeniCyanLight,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = if (isExtractionExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = ZemeniCyanLight,
                        )
                    }

                    if (isExtractionExpanded) {
                        OutlinedTextField(
                            value = summaryText,
                            onValueChange = onSummaryChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 180.dp)
                                .testTag("summary_editor_field"),
                            placeholder = {
                                Text(
                                    text = strings.summaryEditorHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZemeniTextMuted,
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = ZemeniTextMain),
                            shape = RoundedCornerShape(12.dp),
                            colors = zemeniFieldColors(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            SecondaryActionButton(
                                icon = Icons.Filled.Save,
                                label = strings.saveButton,
                                onClick = onSaveSummary,
                                modifier = Modifier.testTag("summary_save_btn"),
                            )
                        }
                    }
                }
            }
        }

        // 5. DRAFT VIEWER + ACTIONS + 3-TIER GRADING BAR
        Surface(
            shape = RoundedCornerShape(16.dp),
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
                    Text(
                        text = strings.draftCardTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = ZemeniGoldLight,
                        modifier = Modifier.weight(1f),
                    )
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

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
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
                    SecondaryActionButton(
                        icon = Icons.Filled.PictureAsPdf,
                        label = strings.exportLockedPdfButton,
                        isCyan = true,
                        onClick = onExportLockedPdf,
                        modifier = Modifier.testTag("export_locked_pdf_btn"),
                    )
                    if (draftText.isNotBlank()) {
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
                }

                if (isViewerMode) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ZemeniBgSurface,
                        border = BorderStroke(1.dp, ZemeniGoldBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp)
                            .testTag("draft_viewer_surface"),
                    ) {
                        if (draftText.isBlank()) {
                            Text(
                                text = strings.draftEditorHint,
                                style = MaterialTheme.typography.bodyMedium,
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
                            .heightIn(min = 260.dp)
                            .testTag("draft_editor_field"),
                        placeholder = {
                            Text(
                                text = strings.draftEditorHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = ZemeniTextMuted,
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = ZemeniTextMain),
                        shape = RoundedCornerShape(12.dp),
                        colors = zemeniFieldColors(),
                    )
                }

                // 3-Tier Grading Bar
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
                    }
                }
            }
        }

        // 6. INTERACTIVE "የውይይት ማሻሻያ" CHAT BOX BELOW THE DRAFT
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ZemeniBgCard,
            border = BorderStroke(1.dp, ZemeniCyanBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("draft_refinement_box"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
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
                                color = ZemeniBgSurface,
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
                        if (isGenerating && twoStepStage == 0) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PleadingImageUploaderCard(
    title: String,
    subtitle: String,
    selectButtonLabel: String,
    selectedCountText: String,
    textHint: String,
    pleadingsText: String,
    images: List<Uri>,
    accentColor: Color,
    borderColor: Color,
    onPickPhotos: () -> Unit,
    onRemovePhoto: (Int) -> Unit,
    onTextChange: (String) -> Unit,
    pickButtonTag: String,
    textFieldTag: String,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ZemeniBgCard,
        border = BorderStroke(1.dp, borderColor),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = accentColor,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZemeniTextMuted,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onPickPhotos,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, borderColor),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ZemeniBgElevated,
                        contentColor = accentColor,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag(pickButtonTag),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhotoCamera,
                        contentDescription = selectButtonLabel,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(selectButtonLabel, style = MaterialTheme.typography.labelMedium)
                }
            }

            if (images.isNotEmpty()) {
                Text(
                    text = selectedCountText,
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
                                    .border(1.dp, borderColor, RoundedCornerShape(10.dp)),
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

            OutlinedTextField(
                value = pleadingsText,
                onValueChange = onTextChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp, max = 140.dp)
                    .testTag(textFieldTag),
                placeholder = {
                    Text(
                        text = textHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZemeniTextMuted,
                    )
                },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = ZemeniTextMain),
                shape = RoundedCornerShape(12.dp),
                colors = zemeniFieldColors(),
            )
        }
    }
}
