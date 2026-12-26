package com.example.ui.components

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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.LegalCase
import com.example.data.model.StyleDoc
import com.example.ui.i18n.ZemeniStrings
import com.example.ui.theme.EthiopicFontFamily
import com.example.util.AmharicNormalizer
import com.example.util.LegalReferenceMatch
import com.example.util.LegalSearchScope
import java.util.Locale

// Exact colors from the user's Word-like Page Sheet & Legal Modal styling
private val ModalBackdropDark = Color(0xFF111827)
private val ModalToolbarDark = Color(0xFF0F172A)
private val ModalBorderSlate = Color(0xFF374151)
private val ModalDividerDark = Color(0xFF1F2937)
private val ModalGoldAccent = Color(0xFFFBBF24)
private val ModalCloseBg = Color(0xFF1F2937)
private val ModalCloseText = Color(0xFFE5E7EB)
private val ModalSectionBoxBg = Color(0xFF0B1120)
private val ModalMatchCardBg = Color(0xFF162033)
private val ModalMatchCardBorder = Color(0xFF2A3954)
private val WordSheetPaper = Color(0xFFFDFBF7)
private val WordSheetInk = Color(0xFF111827)
private val WordSheetTableHeaderBg = Color(0xFFF1F5F9)
private val HighlightBgGold = Color(0x4DFBBF24)
private val HighlightInkGold = Color(0xFFFDE68A)

private sealed interface WordSheetBlock {
    data class CenterHeading(val text: String) : WordSheetBlock
    data class IntroCenter(val text: String) : WordSheetBlock
    data class MetaRight(val text: String) : WordSheetBlock
    data class PartyLine(val text: String) : WordSheetBlock
    data class ListItem(val text: String) : WordSheetBlock
    data class Paragraph(val text: String) : WordSheetBlock
    data class TableBlock(val rows: List<List<String>>) : WordSheetBlock
}

private val CENTER_HEADINGS = setOf("ፍርድ", "ውሳኔ", "ብይን", "ትዕዛዝ")
private val META_RIGHT_REGEX = Regex("^(የ/?መ/ቁ|መ/ቁ|ቀን)\\s*[:：-]")
private val PARTY_LINE_REGEX = Regex("^(ዳኛ|ከሳሽ|ከሳሾች|ተከሳሽ|ተከሳሾች|ጠበቃ)\\s*[:：-]")
private val LIST_ITEM_REGEX = Regex("^([0-9፩-፼]+[.)]|[-•*])\\s+.+")

private fun parseWordSheetBlocks(rawContent: String): List<WordSheetBlock> {
    val lines = rawContent.split('\n')
    val blocks = mutableListOf<WordSheetBlock>()
    var idx = 0

    while (idx < lines.size) {
        val rawLine = lines[idx]
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) {
            idx++
            continue
        }

        // Detect consecutive pipe-delimited table rows
        if (trimmed.startsWith("|") && trimmed.endsWith("|") && trimmed.count { it == '|' } >= 2) {
            val tableRows = mutableListOf<List<String>>()
            while (idx < lines.size) {
                val candidate = lines[idx].trim()
                if (candidate.startsWith("|") && candidate.endsWith("|") && candidate.count { it == '|' } >= 2) {
                    val cells = candidate
                        .removePrefix("|")
                        .removeSuffix("|")
                        .split('|')
                        .map { it.trim() }
                    if (cells.any { it.isNotEmpty() }) {
                        tableRows.add(cells)
                    }
                    idx++
                } else {
                    break
                }
            }
            if (tableRows.isNotEmpty()) {
                blocks.add(WordSheetBlock.TableBlock(tableRows))
            }
            continue
        }

        val compact = trimmed.replace(Regex("\\s+"), "")
        val block = when {
            compact.length <= 14 && compact in CENTER_HEADINGS ->
                WordSheetBlock.CenterHeading(trimmed)

            trimmed.startsWith("መዝገቡ የተቀጠረው") && trimmed.length < 95 ->
                WordSheetBlock.IntroCenter(trimmed)

            META_RIGHT_REGEX.containsMatchIn(trimmed) ->
                WordSheetBlock.MetaRight(trimmed)

            PARTY_LINE_REGEX.containsMatchIn(trimmed) ->
                WordSheetBlock.PartyLine(trimmed)

            LIST_ITEM_REGEX.containsMatchIn(trimmed) ->
                WordSheetBlock.ListItem(trimmed)

            else ->
                WordSheetBlock.Paragraph(trimmed)
        }
        blocks.add(block)
        idx++
    }

    return blocks
}

@Composable
fun WordLikeDocxSheetDialog(
    fileName: String,
    content: String,
    closeLabel: String,
    exportDocxLabel: String = "Word (.docx)",
    shareLabel: String = "Share",
    printLabel: String = "Print",
    onExportDocx: (() -> Unit)? = null,
    onShareDocx: (() -> Unit)? = null,
    onPrint: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val blocks = remember(content) { parseWordSheetBlocks(content) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .fillMaxHeight(0.90f)
                    .testTag("docx_word_sheet_dialog"),
                shape = RoundedCornerShape(14.dp),
                color = ModalBackdropDark,
                border = BorderStroke(1.dp, ModalBorderSlate),
                shadowElevation = 16.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Toolbar (.docx-viewer-toolbar)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ModalToolbarDark)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = fileName,
                            color = ModalGoldAccent,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EthiopicFontFamily,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (onExportDocx != null) {
                            Button(
                                onClick = onExportDocx,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ModalGoldAccent,
                                    contentColor = Color(0xFF090D16),
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("docx_sheet_export_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = exportDocxLabel,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = exportDocxLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = EthiopicFontFamily,
                                )
                            }
                        }
                        if (onShareDocx != null) {
                            IconButton(
                                onClick = onShareDocx,
                                modifier = Modifier.testTag("docx_sheet_share_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = shareLabel,
                                    tint = ModalGoldAccent,
                                )
                            }
                        }
                        if (onPrint != null) {
                            IconButton(
                                onClick = onPrint,
                                modifier = Modifier.testTag("docx_sheet_print_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Print,
                                    contentDescription = printLabel,
                                    tint = ModalGoldAccent,
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onDismiss)
                                .testTag("docx_sheet_close_btn"),
                            shape = RoundedCornerShape(8.dp),
                            color = ModalCloseBg,
                            border = BorderStroke(1.dp, ModalBorderSlate),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = closeLabel,
                                    color = ModalCloseText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = EthiopicFontFamily,
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = ModalDividerDark, thickness = 1.dp)

                    // Ivory Paper Sheet (.docx-viewer-sheet)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(WordSheetPaper)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 22.dp, vertical = 26.dp),
                    ) {
                        SelectionContainer {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                val baseSheetStyle = TextStyle(
                                    fontFamily = EthiopicFontFamily,
                                    color = WordSheetInk,
                                    fontSize = 15.5.sp,
                                    lineHeight = 27.5.sp,
                                )

                                blocks.forEach { block ->
                                    when (block) {
                                        is WordSheetBlock.MetaRight -> {
                                            Text(
                                                text = block.text,
                                                style = baseSheetStyle.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = TextAlign.End,
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 4.dp),
                                            )
                                        }

                                        is WordSheetBlock.PartyLine -> {
                                            Text(
                                                text = block.text,
                                                style = baseSheetStyle.copy(
                                                    textAlign = TextAlign.Start,
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 4.dp),
                                            )
                                        }

                                        is WordSheetBlock.CenterHeading -> {
                                            Text(
                                                text = block.text,
                                                style = baseSheetStyle.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 17.sp,
                                                    letterSpacing = 2.4.sp,
                                                    textDecoration = TextDecoration.Underline,
                                                    textAlign = TextAlign.Center,
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 16.dp, bottom = 10.dp),
                                            )
                                        }

                                        is WordSheetBlock.IntroCenter -> {
                                            Text(
                                                text = block.text,
                                                style = baseSheetStyle.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    textAlign = TextAlign.Center,
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 10.dp),
                                            )
                                        }

                                        is WordSheetBlock.ListItem -> {
                                            Text(
                                                text = block.text,
                                                style = baseSheetStyle.copy(
                                                    textAlign = TextAlign.Justify,
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 18.dp, bottom = 6.dp),
                                            )
                                        }

                                        is WordSheetBlock.Paragraph -> {
                                            Text(
                                                text = block.text,
                                                style = baseSheetStyle.copy(
                                                    textAlign = TextAlign.Justify,
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 12.dp),
                                            )
                                        }

                                        is WordSheetBlock.TableBlock -> {
                                            WordSheetTable(
                                                rows = block.rows,
                                                baseStyle = baseSheetStyle.copy(
                                                    fontSize = 14.sp,
                                                    lineHeight = 22.sp,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordSheetTable(
    rows: List<List<String>>,
    baseStyle: TextStyle,
) {
    val maxCols = remember(rows) { rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1 }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .horizontalScroll(rememberScrollState())
            .border(1.dp, ModalBorderSlate),
    ) {
        rows.forEachIndexed { rowIndex, row ->
            Row(
                modifier = Modifier
                    .height(IntrinsicSize.Min)
                    .background(if (rowIndex == 0) WordSheetTableHeaderBg else WordSheetPaper),
            ) {
                for (colIdx in 0 until maxCols) {
                    val cellText = row.getOrElse(colIdx) { "" }
                    Box(
                        modifier = Modifier
                            .widthIn(min = 96.dp, max = 220.dp)
                            .fillMaxHeight()
                            .border(0.5.dp, ModalBorderSlate)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = cellText,
                            style = if (rowIndex == 0) {
                                baseStyle.copy(fontWeight = FontWeight.Bold)
                            } else {
                                baseStyle
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LegalSearchDialog(
    strings: ZemeniStrings,
    styleDocs: List<StyleDoc>,
    cases: List<LegalCase>,
    initialQuery: String = "",
    onDismiss: () -> Unit,
    onOpenWordSheet: (title: String, content: String) -> Unit,
    onOpenWebSearch: (builtQuery: String) -> Unit,
    onSendPromptToChat: (prompt: String) -> Unit,
) {
    var query by remember { mutableStateOf(initialQuery) }
    var siteFilter by remember { mutableStateOf("") }
    var selectedScope by remember { mutableStateOf(LegalSearchScope.ALL) }

    val localMatches = remember(styleDocs, cases, query) {
        AmharicNormalizer.searchInReferenceDocs(
            docs = styleDocs,
            cases = cases,
            query = query,
        )
    }

    val builtOnlineQuery = remember(query, siteFilter, selectedScope) {
        AmharicNormalizer.buildOnlineLegalQuery(
            query = query,
            site = siteFilter,
            scope = selectedScope,
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .fillMaxHeight(0.90f)
                    .testTag("legal_search_dialog"),
                shape = RoundedCornerShape(14.dp),
                color = ModalBackdropDark,
                border = BorderStroke(1.dp, ModalBorderSlate),
                shadowElevation = 20.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = strings.legalSearchModalTitle,
                            color = ModalGoldAccent,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EthiopicFontFamily,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onDismiss)
                                .testTag("legal_search_close_btn"),
                            shape = RoundedCornerShape(8.dp),
                            color = ModalCloseBg,
                            border = BorderStroke(1.dp, ModalBorderSlate),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = strings.wordSheetCloseBtn,
                                    color = ModalCloseText,
                                    fontSize = 13.sp,
                                    fontFamily = EthiopicFontFamily,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = Color(0xFF263042), thickness = 1.dp)
                    Spacer(modifier = Modifier.height(10.dp))

                    // Scrollable Body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Filter Radio Row
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            LegalScopeRadioOption(
                                label = strings.legalSearchScopeAll,
                                selected = selectedScope == LegalSearchScope.ALL,
                                onClick = { selectedScope = LegalSearchScope.ALL },
                                modifier = Modifier.testTag("legal_scope_all"),
                            )
                            LegalScopeRadioOption(
                                label = strings.legalSearchScopeCassation,
                                selected = selectedScope == LegalSearchScope.CASSATION,
                                onClick = { selectedScope = LegalSearchScope.CASSATION },
                                modifier = Modifier.testTag("legal_scope_cassation"),
                            )
                            LegalScopeRadioOption(
                                label = strings.legalSearchScopeLaw,
                                selected = selectedScope == LegalSearchScope.LAW,
                                onClick = { selectedScope = LegalSearchScope.LAW },
                                modifier = Modifier.testTag("legal_scope_law"),
                            )
                        }

                        // Query Input
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = ModalGoldAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = strings.cancelButton,
                                            tint = Color(0xFF9CA3AF),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            },
                            placeholder = {
                                Text(
                                    text = strings.legalSearchQueryHint,
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            textStyle = TextStyle(
                                color = Color(0xFFF9FAFB),
                                fontSize = 14.sp,
                                fontFamily = EthiopicFontFamily,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = ModalCloseBg,
                                unfocusedContainerColor = ModalCloseBg,
                                focusedBorderColor = ModalGoldAccent,
                                unfocusedBorderColor = ModalBorderSlate,
                                cursorColor = ModalGoldAccent,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("legal_search_query_input"),
                        )

                        // Optional Site Filter Input
                        OutlinedTextField(
                            value = siteFilter,
                            onValueChange = { siteFilter = it },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Language,
                                    contentDescription = null,
                                    tint = Color(0xFF67E8F9),
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            placeholder = {
                                Text(
                                    text = strings.legalSearchSiteHint,
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            textStyle = TextStyle(
                                color = Color(0xFFF9FAFB),
                                fontSize = 13.5.sp,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = ModalCloseBg,
                                unfocusedContainerColor = ModalCloseBg,
                                focusedBorderColor = Color(0xFF22D3EE),
                                unfocusedBorderColor = ModalBorderSlate,
                                cursorColor = Color(0xFF22D3EE),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("legal_search_site_input"),
                        )

                        // Section 1: Local Matches (.docx & Archives)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ModalSectionBoxBg,
                            border = BorderStroke(1.dp, ModalDividerDark),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = String.format(Locale.getDefault(), strings.legalSearchLocalSectionFormat, localMatches.size),
                                    color = ModalGoldAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = EthiopicFontFamily,
                                )

                                if (query.trim().isEmpty()) {
                                    Text(
                                        text = strings.legalSearchEnterQueryHint,
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 12.5.sp,
                                        fontFamily = EthiopicFontFamily,
                                    )
                                } else if (localMatches.isEmpty()) {
                                    Text(
                                        text = strings.legalSearchNoLocalMatch,
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 12.5.sp,
                                        fontFamily = EthiopicFontFamily,
                                    )
                                } else {
                                    localMatches.forEach { match ->
                                        LocalLegalMatchCard(
                                            match = match,
                                            openRecordLabel = strings.legalSearchOpenRecordBtn,
                                            sendToChatLabel = strings.legalSearchSendToChatBtn,
                                            onOpenRecord = {
                                                onOpenWordSheet(match.title, match.fullContent)
                                            },
                                            onSendToChat = {
                                                val excerptText = buildString {
                                                    append(match.excerptBefore)
                                                    append(match.excerptHighlight)
                                                    append(match.excerptAfter)
                                                }.trim()
                                                val prompt = String.format(
                                                    Locale.getDefault(),
                                                    strings.legalSearchLocalChatPromptFormat,
                                                    match.title,
                                                    excerptText.ifBlank { match.fullContent.take(300) },
                                                )
                                                onSendPromptToChat(prompt)
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        // Section 2: Online Web Search (Google / Web + Zemeni Chat)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ModalSectionBoxBg,
                            border = BorderStroke(1.dp, ModalDividerDark),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = strings.legalSearchOnlineSectionTitle,
                                    color = ModalGoldAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = EthiopicFontFamily,
                                )

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ModalCloseBg,
                                    border = BorderStroke(1.dp, ModalBorderSlate),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "${strings.legalSearchBuiltQueryPrefix}$builtOnlineQuery",
                                        color = Color(0xFFD1D5DB),
                                        fontSize = 12.5.sp,
                                        fontFamily = EthiopicFontFamily,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = { onOpenWebSearch(builtOnlineQuery) },
                                        enabled = builtOnlineQuery.isNotBlank(),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ModalGoldAccent,
                                            contentColor = Color(0xFF090D16),
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .testTag("legal_search_google_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Language,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.legalSearchGoogleWebBtn,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = EthiopicFontFamily,
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val topic = query.trim().ifBlank { builtOnlineQuery }
                                            val prompt = String.format(
                                                Locale.getDefault(),
                                                strings.legalSearchChatPromptFormat,
                                                topic,
                                                builtOnlineQuery,
                                            )
                                            onSendPromptToChat(prompt)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0x6622D3EE)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = Color(0x2422D3EE),
                                            contentColor = Color(0xFF67E8F9),
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .testTag("legal_search_chat_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ChatBubbleOutline,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.legalSearchAskZemeniChatBtn,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = EthiopicFontFamily,
                                        )
                                    }
                                }
                            }
                        }

                        // Verification disclaimer note
                        Row(
                            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(14.dp),
                            )
                            Text(
                                text = strings.legalSearchDisclaimer,
                                color = Color(0xFF94A3B8),
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                fontFamily = EthiopicFontFamily,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegalScopeRadioOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) Color(0x26F59E0B) else ModalCloseBg,
        border = BorderStroke(1.dp, if (selected) ModalGoldAccent else ModalBorderSlate),
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = ModalGoldAccent,
                    unselectedColor = Color(0xFF9CA3AF),
                ),
                modifier = Modifier.size(30.dp),
            )
            Text(
                text = label,
                color = if (selected) Color(0xFFFDE68A) else Color(0xFFE5E7EB),
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                fontFamily = EthiopicFontFamily,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LocalLegalMatchCard(
    match: LegalReferenceMatch,
    openRecordLabel: String,
    sendToChatLabel: String,
    onOpenRecord: () -> Unit,
    onSendToChat: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ModalMatchCardBg,
        border = BorderStroke(1.dp, ModalMatchCardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = match.title,
                    color = Color(0xFFF3F4F6),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EthiopicFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (match.subtitle.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0x2422D3EE),
                        border = BorderStroke(1.dp, Color(0x6622D3EE)),
                    ) {
                        Text(
                            text = match.subtitle,
                            color = Color(0xFF67E8F9),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            val annotatedExcerpt = buildAnnotatedString {
                append(match.excerptBefore)
                if (match.excerptHighlight.isNotEmpty()) {
                    withStyle(
                        SpanStyle(
                            background = HighlightBgGold,
                            color = HighlightInkGold,
                            fontWeight = FontWeight.Bold,
                        )
                    ) {
                        append(match.excerptHighlight)
                    }
                }
                append(match.excerptAfter)
            }

            Text(
                text = annotatedExcerpt,
                color = Color(0xFFD1D5DB),
                fontSize = 12.5.sp,
                lineHeight = 19.sp,
                fontFamily = EthiopicFontFamily,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenRecord,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, ModalGoldAccent),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0x26F59E0B),
                        contentColor = HighlightInkGold,
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 38.dp),
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = openRecordLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EthiopicFontFamily,
                    )
                }

                OutlinedButton(
                    onClick = onSendToChat,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0x6622D3EE)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0x2422D3EE),
                        contentColor = Color(0xFF67E8F9),
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 38.dp),
                ) {
                    Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = sendToChatLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EthiopicFontFamily,
                    )
                }
            }
        }
    }
}
