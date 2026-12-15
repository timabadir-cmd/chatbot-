package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DraftGrade
import com.example.data.model.DraftType
import com.example.data.model.StyleDoc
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SummaryPanel(
    strings: ZemeniStrings,
    rawPleadings: String,
    summaryText: String,
    pendingImages: List<Uri>,
    isGenerating: Boolean,
    onRawPleadingsChange: (String) -> Unit,
    onSummaryChange: (String) -> Unit,
    onAddPhotos: () -> Unit,
    onRemovePhoto: (Int) -> Unit,
    onSummarizeAi: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ZemeniBgCard,
            border = BorderStroke(1.dp, ZemeniBorder),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = strings.summaryCardTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = ZemeniGoldLight,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SecondaryActionButton(
                        icon = Icons.Filled.PhotoCamera,
                        label = strings.addPhotosButton,
                        isCyan = true,
                        onClick = onAddPhotos,
                        modifier = Modifier.testTag("summary_add_photos_btn"),
                    )
                    GoldActionButton(
                        icon = Icons.Filled.AutoAwesome,
                        label = strings.aiSummarizeButton,
                        isLoading = isGenerating,
                        onClick = onSummarizeAi,
                        modifier = Modifier.testTag("summary_ai_btn"),
                    )
                    SecondaryActionButton(
                        icon = Icons.Filled.Save,
                        label = strings.saveButton,
                        onClick = onSave,
                        modifier = Modifier.testTag("summary_save_btn"),
                    )
                }

                NoticeBanner(text = strings.summaryNotice)

                if (pendingImages.isNotEmpty()) {
                    AttachmentThumbnailStrip(
                        uris = pendingImages,
                        onRemove = onRemovePhoto,
                    )
                }

                OutlinedTextField(
                    value = rawPleadings,
                    onValueChange = onRawPleadingsChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp, max = 180.dp)
                        .testTag("raw_pleadings_input"),
                    placeholder = {
                        Text(
                            text = strings.rawPleadingsHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZemeniTextMuted,
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = ZemeniTextMain),
                    shape = RoundedCornerShape(12.dp),
                    colors = zemeniFieldColors(),
                )

                Text(
                    text = strings.savedSummaryLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = ZemeniGoldLight,
                )

                OutlinedTextField(
                    value = summaryText,
                    onValueChange = onSummaryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp)
                        .testTag("summary_editor_field"),
                    placeholder = {
                        Text(
                            text = strings.summaryEditorHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZemeniTextMuted,
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = ZemeniTextMain),
                    shape = RoundedCornerShape(12.dp),
                    colors = zemeniFieldColors(),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DraftPanel(
    strings: ZemeniStrings,
    draftType: DraftType,
    draftGrade: DraftGrade,
    draftText: String,
    isCaseArchived: Boolean = false,
    refineInput: String,
    refineTurns: List<DraftRefineTurn>,
    isGenerating: Boolean,
    isSpeaking: Boolean,
    onDraftTypeChange: (DraftType) -> Unit,
    onDraftGradeChange: (DraftGrade) -> Unit,
    onSaveExcellentToArchives: () -> Unit = {},
    onDraftTextChange: (String) -> Unit,
    onRefineInputChange: (String) -> Unit,
    onRefineDraft: (String?) -> Unit,
    onGenerateDraft: () -> Unit,
    onSpeakDraft: () -> Unit,
    onCopyDraft: () -> Unit,
    onExportTxt: () -> Unit,
    onExportLockedPdf: () -> Unit,
    onOpenWordSheet: () -> Unit,
    onSaveDraft: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var typeMenuOpen by remember { mutableStateOf(false) }
    var isViewerMode by remember { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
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
                    // Draft Viewer / Edit Mode Toggle
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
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
                    Box {
                        OutlinedButton(
                            onClick = { typeMenuOpen = true },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ZemeniBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ZemeniBgElevated,
                                contentColor = ZemeniTextMain,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 42.dp),
                        ) {
                            Text(
                                text = if (draftType == DraftType.RULING) strings.rulingOption else strings.judgmentOption,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        DropdownMenu(
                            expanded = typeMenuOpen,
                            onDismissRequest = { typeMenuOpen = false },
                            modifier = Modifier.background(ZemeniBgElevated),
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.rulingOption, color = ZemeniTextMain) },
                                onClick = {
                                    typeMenuOpen = false
                                    onDraftTypeChange(DraftType.RULING)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(strings.judgmentOption, color = ZemeniTextMain) },
                                onClick = {
                                    typeMenuOpen = false
                                    onDraftTypeChange(DraftType.JUDGMENT)
                                },
                            )
                        }
                    }

                    GoldActionButton(
                        icon = Icons.Filled.AutoAwesome,
                        label = strings.generateDraftButton,
                        isLoading = isGenerating,
                        onClick = onGenerateDraft,
                        modifier = Modifier.testTag("generate_draft_btn"),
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

                NoticeBanner(text = strings.draftNotice)

                if (isViewerMode) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ZemeniBgSurface,
                        border = BorderStroke(1.dp, ZemeniGoldBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 260.dp)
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
                            .heightIn(min = 280.dp)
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

                // 3-Tier Grading Bar (ዝቅተኛ (Bad), ጥሩ (Good), እጅግ በጣም ጥሩ (Excellent))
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
            }
        }

        // Interactive "የውይይት ማሻሻያ" Chat Box Below the Draft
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

                // Quick refinement suggestion chips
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

                // Recent refinement turns for this case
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

                // Interactive refinement input row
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
                        if (isGenerating) {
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

@Composable
internal fun ModeTogglePill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) ZemeniGoldSoft else ZemeniBgElevated,
        border = BorderStroke(1.dp, if (selected) ZemeniGoldBorder else ZemeniBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) ZemeniGoldLight else ZemeniTextMuted,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) ZemeniGoldLight else ZemeniTextMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun DraftGradeTierButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    activeBg: androidx.compose.ui.graphics.Color,
    activeBorder: androidx.compose.ui.graphics.Color,
    activeText: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) activeBg else ZemeniBgElevated,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) activeBorder else ZemeniBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) activeText else ZemeniTextMuted,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) activeText else ZemeniTextMuted,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StyleGuidePanel(
    strings: ZemeniStrings,
    styleDocs: List<StyleDoc>,
    styleGuideText: String,
    isGenerating: Boolean,
    onUploadDocs: () -> Unit,
    onPreviewDoc: (StyleDoc) -> Unit,
    onDeleteDoc: (String) -> Unit,
    onLearnStyleAi: () -> Unit,
    onStyleGuideChange: (String) -> Unit,
    onSaveStyleGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ZemeniBgCard,
            border = BorderStroke(1.dp, ZemeniBorder),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = strings.styleCardTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = ZemeniGoldLight,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SecondaryActionButton(
                        icon = Icons.Filled.UploadFile,
                        label = strings.uploadDocsButton,
                        isCyan = true,
                        onClick = onUploadDocs,
                        modifier = Modifier.testTag("upload_style_docs_btn"),
                    )
                    GoldActionButton(
                        icon = Icons.Filled.AutoAwesome,
                        label = strings.learnStyleButton,
                        isLoading = isGenerating,
                        onClick = onLearnStyleAi,
                        modifier = Modifier.testTag("learn_style_ai_btn"),
                    )
                }

                NoticeBanner(text = strings.styleNotice)

                if (styleDocs.isEmpty()) {
                    Text(
                        text = strings.emptyDocsHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZemeniTextMuted,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        styleDocs.forEach { doc ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onPreviewDoc(doc) },
                                shape = RoundedCornerShape(10.dp),
                                color = ZemeniBgSurface,
                                border = BorderStroke(1.dp, ZemeniBorder),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Description,
                                        contentDescription = null,
                                        tint = ZemeniCyanLight,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${doc.name} (${doc.content.length})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ZemeniTextMain,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = buildString {
                                                append(doc.caseType)
                                                if (doc.styleReference) {
                                                    append(" • ${strings.styleRefBadge}")
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (doc.styleReference) ZemeniGoldLight else ZemeniTextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteDoc(doc.id) },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = strings.removeButton,
                                            tint = ZemeniDanger,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = strings.learnedStyleLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = ZemeniGoldLight,
                )

                OutlinedTextField(
                    value = styleGuideText,
                    onValueChange = onStyleGuideChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 210.dp)
                        .testTag("style_guide_editor"),
                    placeholder = {
                        Text(
                            text = strings.styleEditorHint,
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
                    GoldActionButton(
                        icon = Icons.Filled.Save,
                        label = strings.saveGuideButton,
                        isLoading = false,
                        onClick = onSaveStyleGuide,
                        modifier = Modifier.testTag("save_style_guide_btn"),
                    )
                }
            }
        }
    }
}

@Composable
fun StyleBlueprintCard(
    strings: ZemeniStrings,
    styleGuideText: String,
    isLearningStyle: Boolean,
    onLearnStyleAi: () -> Unit,
    onStyleGuideChange: (String) -> Unit,
    onSaveStyleGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ZemeniBgCard,
        border = BorderStroke(1.dp, ZemeniGoldBorder),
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
                    text = strings.learnedStyleLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = ZemeniGoldLight,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                GoldActionButton(
                    icon = Icons.Filled.AutoAwesome,
                    label = strings.learnStyleButton,
                    isLoading = isLearningStyle,
                    onClick = onLearnStyleAi,
                    modifier = Modifier.testTag("archives_learn_style_btn"),
                )
            }

            OutlinedTextField(
                value = styleGuideText,
                onValueChange = onStyleGuideChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp)
                    .testTag("style_guide_editor"),
                placeholder = {
                    Text(
                        text = strings.styleEditorHint,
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
                GoldActionButton(
                    icon = Icons.Filled.Save,
                    label = strings.saveGuideButton,
                    isLoading = false,
                    onClick = onSaveStyleGuide,
                    modifier = Modifier.testTag("save_style_guide_btn"),
                )
            }
        }
    }
}

@Composable
internal fun NoticeBanner(text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ZemeniGoldSoft,
        border = BorderStroke(1.dp, ZemeniGoldBorder),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = ZemeniGoldLight,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
        )
    }
}

@Composable
internal fun GoldActionButton(
    icon: ImageVector,
    label: String,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        modifier = modifier.heightIn(min = 42.dp),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ZemeniGold,
            contentColor = ZemeniOnGold,
        ),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = ZemeniOnGold,
                strokeWidth = 2.dp,
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
internal fun SecondaryActionButton(
    icon: ImageVector,
    label: String,
    isCyan: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 42.dp),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isCyan) ZemeniCyanBorder else ZemeniBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isCyan) ZemeniCyanSoft else ZemeniBgElevated,
            contentColor = if (isCyan) ZemeniCyanLight else ZemeniTextMain,
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
fun zemeniFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = ZemeniBgSurface,
    unfocusedContainerColor = ZemeniBgSurface,
    focusedBorderColor = ZemeniGold,
    unfocusedBorderColor = ZemeniBorder,
    cursorColor = ZemeniGold,
)
