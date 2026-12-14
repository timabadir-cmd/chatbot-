package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DraftGrade
import com.example.data.model.LegalCase
import com.example.data.model.StyleDoc
import com.example.ui.components.WordLikeDocxSheetDialog
import com.example.ui.i18n.ZemeniStrings
import com.example.util.AmharicNormalizer
import java.util.Locale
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArchivesPanel(
    strings: ZemeniStrings,
    styleDocs: List<StyleDoc>,
    cases: List<LegalCase>,
    activeCase: LegalCase?,
    searchQuery: String,
    selectedCaseTypeFilter: String?,
    isImportingDocs: Boolean,
    isLearningStyle: Boolean,
    onSearchChange: (String) -> Unit,
    onCaseTypeFilterChange: (String?) -> Unit,
    onBulkUploadClick: (caseType: String, isStyleRef: Boolean) -> Unit,
    onAddPastedDoc: (title: String, content: String, caseType: String, isStyleRef: Boolean) -> Unit,
    onToggleStyleReference: (docId: String, currentValue: Boolean) -> Unit,
    onUpdateDocCaseType: (docId: String, newCaseType: String) -> Unit,
    onDeleteStyleDoc: (docId: String) -> Unit,
    onExportStyleDocPdf: (StyleDoc) -> Unit,
    onExportCasePdf: (LegalCase) -> Unit,
    onArchiveActiveCase: (String) -> Unit,
    onSelectCase: (String) -> Unit,
    styleGuideText: String,
    onStyleGuideChange: (String) -> Unit,
    onSaveStyleGuide: () -> Unit,
    onLearnStyleAi: () -> Unit,
    onOpenLegalSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPasteDialog by remember { mutableStateOf(false) }
    var docPreview by remember { mutableStateOf<Pair<String, String>?>(null) }
    var uploadCaseType by remember(strings.caseTypeOptions) {
        mutableStateOf(strings.caseTypeOptions.firstOrNull() ?: strings.defaultCaseCategory)
    }
    var uploadTagMenuOpen by remember { mutableStateOf(false) }
    var uploadMarkAsStyleRef by remember { mutableStateOf(true) }

    val activeStyleRefCount = remember(styleDocs) {
        styleDocs.count { it.styleReference && it.content.isNotBlank() }
    }
    val excellentCases = remember(cases) {
        cases.filter { it.draftGradeEnum() == DraftGrade.EXCELLENT && it.draft.isNotBlank() }
    }
    val archivedCases = remember(cases) {
        cases.filter { it.archived || it.draftGradeEnum() == DraftGrade.EXCELLENT }
    }
    val totalInformingCount = activeStyleRefCount + excellentCases.size

    val availableCaseTypes = remember(strings.caseTypeOptions, styleDocs, archivedCases) {
        (strings.caseTypeOptions + styleDocs.map { it.caseType } + archivedCases.map { it.category })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    val normalizedTokens = remember(searchQuery) {
        AmharicNormalizer.normalizeAmharic(searchQuery)
            .split(' ')
            .filter { it.isNotEmpty() }
    }
    val filteredDocs = remember(styleDocs, normalizedTokens, selectedCaseTypeFilter) {
        styleDocs.filter { doc ->
            val matchesType = selectedCaseTypeFilter == null ||
                doc.caseType.equals(selectedCaseTypeFilter, ignoreCase = true)
            val matchesSearch = if (normalizedTokens.isEmpty()) {
                true
            } else {
                val searchable = AmharicNormalizer.normalizeAmharic("${doc.name}\n${doc.caseType}\n${doc.content}")
                normalizedTokens.all { searchable.contains(it) }
            }
            matchesType && matchesSearch
        }
    }
    val filteredCases = remember(archivedCases, normalizedTokens, selectedCaseTypeFilter) {
        archivedCases.filter { c ->
            val matchesType = selectedCaseTypeFilter == null ||
                c.category.equals(selectedCaseTypeFilter, ignoreCase = true)
            val matchesSearch = if (normalizedTokens.isEmpty()) {
                true
            } else {
                val searchable = AmharicNormalizer.normalizeAmharic("${c.title}\n${c.category}\n${c.draft}\n${c.summary}")
                normalizedTokens.all { searchable.contains(it) }
            }
            matchesType && matchesSearch
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Live Style Learning Status Banner Card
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
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (totalInformingCount > 0) ZemeniSuccess else ZemeniGold)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.liveLearningTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = ZemeniGoldLight,
                        )
                        Text(
                            text = String.format(
                                Locale.getDefault(),
                                strings.liveLearningCountFormat,
                                totalInformingCount,
                                activeStyleRefCount,
                                excellentCases.size,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = ZemeniCyanLight,
                        )
                    }
                    OutlinedButton(
                        onClick = onLearnStyleAi,
                        enabled = !isLearningStyle && totalInformingCount > 0,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ZemeniGoldBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ZemeniGoldSoft,
                            contentColor = ZemeniGoldLight,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 38.dp),
                    ) {
                        if (isLearningStyle) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                color = ZemeniGoldLight,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(strings.learnStyleButton, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Main Archives Ingestion & Filter Card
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
                    text = strings.archivesCardTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = ZemeniGoldLight,
                )
                Text(
                    text = strings.archivesSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZemeniTextMuted,
                )

                // Upload Tagging Bar (Case Type + Style Reference default)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ZemeniBgSurface,
                    border = BorderStroke(1.dp, ZemeniBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${strings.caseTypeLabel}:",
                            style = MaterialTheme.typography.labelSmall,
                            color = ZemeniTextMuted,
                        )
                        Box {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { uploadTagMenuOpen = true },
                                shape = RoundedCornerShape(8.dp),
                                color = ZemeniCyanSoft,
                                border = BorderStroke(1.dp, ZemeniCyanBorder),
                            ) {
                                Text(
                                    text = uploadCaseType,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZemeniCyanLight,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = uploadTagMenuOpen,
                                onDismissRequest = { uploadTagMenuOpen = false },
                                modifier = Modifier.background(ZemeniBgElevated),
                            ) {
                                availableCaseTypes.forEach { ct ->
                                    DropdownMenuItem(
                                        text = { Text(ct, color = ZemeniTextMain) },
                                        onClick = {
                                            uploadCaseType = ct
                                            uploadTagMenuOpen = false
                                        },
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.clickable { uploadMarkAsStyleRef = !uploadMarkAsStyleRef },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (uploadMarkAsStyleRef) ZemeniGold else ZemeniTextMuted,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.styleRefBadge.substringBefore(" ("),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (uploadMarkAsStyleRef) ZemeniGoldLight else ZemeniTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Switch(
                                checked = uploadMarkAsStyleRef,
                                onCheckedChange = { uploadMarkAsStyleRef = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ZemeniOnGold,
                                    checkedTrackColor = ZemeniGold,
                                ),
                            )
                        }
                    }
                }

                // Ingestion Buttons: Bulk Upload (.txt/.docx/.pdf) + Paste Text + Archive Current Case
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { onBulkUploadClick(uploadCaseType, uploadMarkAsStyleRef) },
                        enabled = !isImportingDocs,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ZemeniGold,
                            contentColor = ZemeniOnGold,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .testTag("archives_bulk_upload_btn"),
                    ) {
                        if (isImportingDocs) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = ZemeniOnGold,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.bulkUploadButton,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    OutlinedButton(
                        onClick = { showPasteDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ZemeniCyanBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ZemeniCyanSoft,
                            contentColor = ZemeniCyanLight,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .testTag("archives_paste_text_btn"),
                    ) {
                        Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.pasteTextButton, style = MaterialTheme.typography.labelMedium)
                    }

                    if (activeCase != null && !activeCase.archived) {
                        OutlinedButton(
                            onClick = { onArchiveActiveCase(activeCase.id) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ZemeniBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ZemeniBgElevated,
                                contentColor = ZemeniTextMain,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("archive_current_case_btn"),
                        ) {
                            Icon(Icons.Filled.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.archiveCurrentCaseButton, style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenLegalSearch,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ZemeniGoldBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ZemeniGoldSoft,
                            contentColor = ZemeniGoldLight,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .testTag("archives_legal_search_btn"),
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.legalSearchButton, style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Search Box
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = ZemeniTextMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = strings.cancelButton,
                                    tint = ZemeniTextMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    },
                    placeholder = {
                        Text(
                            text = strings.searchArchivesHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZemeniTextMuted,
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = ZemeniTextMain),
                    shape = RoundedCornerShape(12.dp),
                    colors = zemeniFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("archives_search_input"),
                )

                // Case Type Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedCaseTypeFilter == null,
                        onClick = { onCaseTypeFilterChange(null) },
                        label = { Text(strings.allCaseTypesFilter, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ZemeniGoldSoft,
                            selectedLabelColor = ZemeniGoldLight,
                            labelColor = ZemeniTextMuted,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedCaseTypeFilter == null,
                            borderColor = ZemeniBorder,
                            selectedBorderColor = ZemeniGold,
                        ),
                    )
                    availableCaseTypes.forEach { caseType ->
                        val selected = selectedCaseTypeFilter.equals(caseType, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onCaseTypeFilterChange(if (selected) null else caseType)
                            },
                            label = { Text(caseType, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ZemeniCyanSoft,
                                selectedLabelColor = ZemeniCyanLight,
                                labelColor = ZemeniTextMuted,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ZemeniBorder,
                                selectedBorderColor = ZemeniCyan,
                            ),
                        )
                    }
                }
            }
        }

        // Archived Decisions & Excellent Cases List
        if (filteredDocs.isEmpty() && filteredCases.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ZemeniBgCard,
                border = BorderStroke(1.dp, ZemeniBorder),
            ) {
                Text(
                    text = strings.emptyArchivesHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZemeniTextMuted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                )
            }
        } else {
            filteredDocs.forEach { doc ->
                ArchiveStyleDocCard(
                    doc = doc,
                    strings = strings,
                    caseTypeOptions = availableCaseTypes,
                    onToggleStyleRef = { onToggleStyleReference(doc.id, doc.styleReference) },
                    onChangeCaseType = { newType -> onUpdateDocCaseType(doc.id, newType) },
                    onPreview = { docPreview = doc.name to doc.content },
                    onExportPdf = { onExportStyleDocPdf(doc) },
                    onDelete = { onDeleteStyleDoc(doc.id) },
                )
            }

            filteredCases.forEach { c ->
                ArchivedCaseCard(
                    legalCase = c,
                    strings = strings,
                    onOpenCase = { onSelectCase(c.id) },
                    onPreview = { docPreview = c.title to c.draft.ifBlank { c.summary } },
                    onExportPdf = { onExportCasePdf(c) },
                )
            }
        }

        // Learned Writing Style Blueprint Editor (integrated directly in Archives)
        StyleBlueprintCard(
            strings = strings,
            styleGuideText = styleGuideText,
            isLearningStyle = isLearningStyle,
            onLearnStyleAi = onLearnStyleAi,
            onStyleGuideChange = onStyleGuideChange,
            onSaveStyleGuide = onSaveStyleGuide,
        )
    }

    if (showPasteDialog) {
        PasteArchiveDocDialog(
            strings = strings,
            caseTypeOptions = availableCaseTypes,
            onDismiss = { showPasteDialog = false },
            onAdd = { title, content, caseType, isStyleRef ->
                showPasteDialog = false
                onAddPastedDoc(title, content, caseType, isStyleRef)
            },
        )
    }

    docPreview?.let { (title, body) ->
        WordLikeDocxSheetDialog(
            fileName = title,
            content = body,
            closeLabel = strings.wordSheetCloseBtn,
            onDismiss = { docPreview = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArchiveStyleDocCard(
    doc: StyleDoc,
    strings: ZemeniStrings,
    caseTypeOptions: List<String>,
    onToggleStyleRef: () -> Unit,
    onChangeCaseType: (String) -> Unit,
    onPreview: () -> Unit,
    onExportPdf: () -> Unit,
    onDelete: () -> Unit,
) {
    var tagMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onPreview),
        shape = RoundedCornerShape(14.dp),
        color = ZemeniBgCard,
        border = BorderStroke(1.dp, if (doc.styleReference) ZemeniGoldBorder else ZemeniBorder),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Description,
                    contentDescription = null,
                    tint = ZemeniCyanLight,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = doc.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = ZemeniTextMain,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = strings.removeButton,
                        tint = ZemeniDanger,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Case Type Tag Pill (clickable to re-tag)
                Box {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { tagMenuExpanded = true },
                        shape = RoundedCornerShape(999.dp),
                        color = ZemeniCyanSoft,
                        border = BorderStroke(1.dp, ZemeniCyanBorder),
                    ) {
                        Text(
                            text = doc.caseType.ifBlank { strings.defaultCaseCategory },
                            style = MaterialTheme.typography.labelSmall,
                            color = ZemeniCyanLight,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = tagMenuExpanded,
                        onDismissRequest = { tagMenuExpanded = false },
                        modifier = Modifier.background(ZemeniBgElevated),
                    ) {
                        caseTypeOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option, color = ZemeniTextMain) },
                                onClick = {
                                    tagMenuExpanded = false
                                    onChangeCaseType(option)
                                },
                            )
                        }
                    }
                }

                // "የአጻጻፍ ስልት ናሙና (Style Reference)" Toggle Badge
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleStyleRef)
                        .testTag("style_ref_badge_${doc.id}"),
                    shape = RoundedCornerShape(999.dp),
                    color = if (doc.styleReference) ZemeniGoldSoft else ZemeniBgSurface,
                    border = BorderStroke(1.dp, if (doc.styleReference) ZemeniGold else ZemeniBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (doc.styleReference) Icons.Filled.CheckCircle else Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (doc.styleReference) ZemeniGold else ZemeniTextMuted,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = strings.styleRefBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (doc.styleReference) ZemeniGoldLight else ZemeniTextMuted,
                        )
                    }
                }
            }

            Text(
                text = doc.content.take(240),
                style = MaterialTheme.typography.bodySmall,
                color = ZemeniTextMuted,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                OutlinedButton(
                    onClick = onExportPdf,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ZemeniCyanBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ZemeniCyanSoft,
                        contentColor = ZemeniCyanLight,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 38.dp),
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.exportLockedPdfButton, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArchivedCaseCard(
    legalCase: LegalCase,
    strings: ZemeniStrings,
    onOpenCase: () -> Unit,
    onPreview: () -> Unit,
    onExportPdf: () -> Unit,
) {
    val grade = legalCase.draftGradeEnum()
    val gradeLabel = when (grade) {
        DraftGrade.EXCELLENT -> strings.gradeExcellentLabel
        DraftGrade.GOOD -> strings.gradeGoodLabel
        DraftGrade.BAD -> strings.gradeBadLabel
        DraftGrade.NONE -> ""
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onPreview),
        shape = RoundedCornerShape(14.dp),
        color = ZemeniBgCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (grade == DraftGrade.EXCELLENT) ZemeniGold else ZemeniBorder,
        ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Archive,
                    contentDescription = null,
                    tint = ZemeniGoldLight,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = legalCase.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = ZemeniGoldLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onOpenCase) {
                    Text(strings.casesButton, color = ZemeniCyanLight, style = MaterialTheme.typography.labelSmall)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ZemeniCyanSoft,
                    border = BorderStroke(1.dp, ZemeniCyanBorder),
                ) {
                    Text(
                        text = legalCase.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = ZemeniCyanLight,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                if (legalCase.archived) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ZemeniBgElevated,
                        border = BorderStroke(1.dp, ZemeniBorder),
                    ) {
                        Text(
                            text = strings.archivedCaseBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = ZemeniTextMain,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                if (gradeLabel.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (grade == DraftGrade.EXCELLENT) ZemeniGoldSoft else ZemeniBgSurface,
                        border = BorderStroke(1.dp, if (grade == DraftGrade.EXCELLENT) ZemeniGold else ZemeniBorder),
                    ) {
                        Text(
                            text = gradeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (grade == DraftGrade.EXCELLENT) ZemeniGoldLight else ZemeniTextMain,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            val previewBody = legalCase.draft.ifBlank { legalCase.summary }
            if (previewBody.isNotBlank()) {
                Text(
                    text = previewBody.take(240),
                    style = MaterialTheme.typography.bodySmall,
                    color = ZemeniTextMuted,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                OutlinedButton(
                    onClick = onExportPdf,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ZemeniCyanBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ZemeniCyanSoft,
                        contentColor = ZemeniCyanLight,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 38.dp),
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.exportLockedPdfButton, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PasteArchiveDocDialog(
    strings: ZemeniStrings,
    caseTypeOptions: List<String>,
    onDismiss: () -> Unit,
    onAdd: (title: String, content: String, caseType: String, isStyleRef: Boolean) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var caseType by remember(caseTypeOptions) {
        mutableStateOf(caseTypeOptions.firstOrNull() ?: strings.defaultCaseCategory)
    }
    var content by remember { mutableStateOf("") }
    var isStyleRef by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZemeniBgCard,
        titleContentColor = ZemeniGoldLight,
        textContentColor = ZemeniTextMain,
        title = { Text(strings.pasteDialogTitle, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.docTitleLabel) },
                    singleLine = true,
                    colors = zemeniFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("paste_archive_title_input"),
                )

                Text(
                    text = strings.caseTypeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = ZemeniGoldLight,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    caseTypeOptions.forEach { ct ->
                        val selected = caseType.equals(ct, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { caseType = ct },
                            label = { Text(ct, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ZemeniCyanSoft,
                                selectedLabelColor = ZemeniCyanLight,
                                labelColor = ZemeniTextMuted,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ZemeniBorder,
                                selectedBorderColor = ZemeniCyan,
                            ),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isStyleRef = !isStyleRef },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.styleRefToggleLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZemeniGoldLight,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = isStyleRef,
                        onCheckedChange = { isStyleRef = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ZemeniOnGold,
                            checkedTrackColor = ZemeniGold,
                        ),
                    )
                }

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(strings.docContentLabel) },
                    placeholder = { Text(strings.docContentHint) },
                    colors = zemeniFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 220.dp)
                        .testTag("paste_archive_content_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(title, content, caseType, isStyleRef) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ZemeniGold,
                    contentColor = ZemeniOnGold,
                ),
                modifier = Modifier.testTag("confirm_paste_archive_btn"),
            ) {
                Text(strings.saveButton, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelButton, color = ZemeniTextMuted)
            }
        },
    )
}
