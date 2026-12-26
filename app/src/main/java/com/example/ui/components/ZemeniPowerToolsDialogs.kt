package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.AddAlarm
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.ui.i18n.ZemeniStrings
import com.example.ui.theme.ZemeniBgCard
import com.example.ui.theme.ZemeniBgDeep
import com.example.ui.theme.ZemeniBgElevated
import com.example.ui.theme.ZemeniBorder
import com.example.ui.theme.ZemeniCyan
import com.example.ui.theme.ZemeniCyanBorder
import com.example.ui.theme.ZemeniCyanSoft
import com.example.ui.theme.ZemeniDanger
import com.example.ui.theme.ZemeniGold
import com.example.ui.theme.ZemeniGoldBorder
import com.example.ui.theme.ZemeniGoldLight
import com.example.ui.theme.ZemeniGoldSoft
import com.example.ui.theme.ZemeniOnGold
import com.example.ui.theme.ZemeniTextMain
import com.example.ui.theme.ZemeniTextMuted
import com.example.util.CitationCategory
import com.example.util.DraftVersionEntry
import com.example.util.EthiopianCalendarHelper
import com.example.util.EthiopianDate
import com.example.util.HearingReminder
import com.example.util.QuickCitationsBank
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EthiopianDatePickerDialog(
    initialRawDate: String,
    language: AppLanguage,
    strings: ZemeniStrings,
    onDismiss: () -> Unit,
    onSelectDate: (EthiopianDate) -> Unit,
) {
    val initial = remember(initialRawDate) {
        EthiopianCalendarHelper.parseEthiopianDate(initialRawDate)
            ?: EthiopianCalendarHelper.todayEthiopian()
    }
    var selectedYear by remember { mutableIntStateOf(initial.year) }
    var selectedMonth by remember { mutableIntStateOf(initial.month) }
    var selectedDay by remember { mutableIntStateOf(initial.day) }

    val maxDay = EthiopianCalendarHelper.daysInMonth(selectedYear, selectedMonth)
    if (selectedDay > maxDay) {
        selectedDay = maxDay
    }
    val previewDate = EthiopianDate(selectedYear, selectedMonth, selectedDay)
    val monthLabel = if (language == AppLanguage.AMHARIC) {
        EthiopianCalendarHelper.monthNameAmharic(selectedMonth)
    } else {
        EthiopianCalendarHelper.monthNameEnglish(selectedMonth)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 460.dp)
                .testTag("eth_date_picker_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = ZemeniBgCard,
            border = BorderStroke(1.dp, ZemeniGoldBorder),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = ZemeniGoldLight,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.ethDatePickerTitle,
                            color = ZemeniTextMain,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("eth_date_picker_close_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = strings.closeButton,
                            tint = ZemeniTextMuted,
                        )
                    }
                }

                // Preview banner
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = ZemeniGoldSoft,
                    border = BorderStroke(1.dp, ZemeniGoldBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = previewDate.formatted(),
                            color = ZemeniGoldLight,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "$monthLabel $selectedDay, $selectedYear",
                            color = ZemeniTextMuted,
                            fontSize = 12.sp,
                        )
                    }
                }

                // Year stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { selectedYear = (selectedYear - 1).coerceAtLeast(1900) },
                        modifier = Modifier.testTag("eth_year_prev_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous year",
                            tint = ZemeniGoldLight,
                        )
                    }
                    Text(
                        text = "$selectedYear ዓ.ም.",
                        color = ZemeniTextMain,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                    )
                    IconButton(
                        onClick = { selectedYear = (selectedYear + 1).coerceAtMost(2200) },
                        modifier = Modifier.testTag("eth_year_next_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next year",
                            tint = ZemeniGoldLight,
                        )
                    }
                }

                // Month strip (all 13 months)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items((1..13).toList()) { m ->
                        val label = if (language == AppLanguage.AMHARIC) {
                            EthiopianCalendarHelper.monthNameAmharic(m)
                        } else {
                            EthiopianCalendarHelper.monthNameEnglish(m)
                        }
                        val active = m == selectedMonth
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedMonth = m
                                val cap = EthiopianCalendarHelper.daysInMonth(selectedYear, m)
                                if (selectedDay > cap) selectedDay = cap
                            },
                            label = {
                                Text(
                                    text = "$m. $label",
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ZemeniCyanSoft,
                                selectedLabelColor = ZemeniCyan,
                                labelColor = ZemeniTextMuted,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = ZemeniBorder,
                                selectedBorderColor = ZemeniCyanBorder,
                            ),
                            modifier = Modifier.testTag("eth_month_chip_$m"),
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Day grid (5 columns × up to 6 rows; 48.dp touch target per cell)
                val rows = remember(maxDay) { (1..maxDay).toList().chunked(6) }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            week.forEach { day ->
                                val isSelected = day == selectedDay
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) ZemeniGold else ZemeniBgDeep)
                                        .clickable { selectedDay = day }
                                        .testTag("eth_day_$day"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = day.toString(),
                                        color = if (isSelected) ZemeniOnGold else ZemeniTextMain,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.sp,
                                    )
                                }
                            }
                            repeat(6 - week.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            val today = EthiopianCalendarHelper.todayEthiopian()
                            selectedYear = today.year
                            selectedMonth = today.month
                            selectedDay = today.day
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("eth_date_today_btn"),
                    ) {
                        Text(strings.ethDateTodayBtn, color = ZemeniCyan, fontWeight = FontWeight.SemiBold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.dp, ZemeniBorder),
                        ) {
                            Text(strings.cancelButton, color = ZemeniTextMuted)
                        }
                        Button(
                            onClick = { onSelectDate(previewDate) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ZemeniGold,
                                contentColor = ZemeniOnGold,
                            ),
                            modifier = Modifier.testTag("eth_date_apply_btn"),
                        ) {
                            Text(strings.ethDateApplyBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DraftVersionHistoryDialog(
    versions: List<DraftVersionEntry>,
    currentIndex: Int,
    strings: ZemeniStrings,
    onRestore: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .heightIn(max = 580.dp)
                .testTag("draft_history_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = ZemeniBgCard,
            border = BorderStroke(1.dp, ZemeniCyanBorder),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = ZemeniCyan,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.historyDialogTitle,
                            color = ZemeniTextMain,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = strings.closeButton,
                            tint = ZemeniTextMuted,
                        )
                    }
                }

                HorizontalDivider(color = ZemeniBorder, modifier = Modifier.padding(vertical = 8.dp))

                if (versions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strings.historyEmptyLabel,
                            color = ZemeniTextMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false),
                    ) {
                        itemsIndexed(versions.reversed(), key = { _, e -> e.id }) { revIdx, entry ->
                            val actualIdx = versions.lastIndex - revIdx
                            val isCurrent = actualIdx == currentIndex
                            val prevWords = if (actualIdx > 0) versions[actualIdx - 1].wordCount else entry.wordCount
                            val delta = entry.wordCount - prevWords
                            val deltaLabel = when {
                                actualIdx == 0 -> ""
                                delta > 0 -> " (+$delta)"
                                delta < 0 -> " ($delta)"
                                else -> ""
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isCurrent) ZemeniGoldSoft else ZemeniBgDeep,
                                border = BorderStroke(
                                    1.dp,
                                    if (isCurrent) ZemeniGoldBorder else ZemeniBorder,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "#${actualIdx + 1} • ${entry.label}",
                                            color = if (isCurrent) ZemeniGoldLight else ZemeniTextMain,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "${timeFormatter.format(Date(entry.timestampMillis))} • ${
                                                strings.historyWordsFormat.format(entry.wordCount)
                                            }$deltaLabel",
                                            color = ZemeniTextMuted,
                                            fontSize = 12.sp,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = entry.text.replace('\n', ' ').take(96),
                                            color = ZemeniTextMuted,
                                            fontSize = 11.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    if (isCurrent) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = ZemeniGoldSoft,
                                            border = BorderStroke(1.dp, ZemeniGoldBorder),
                                        ) {
                                            Text(
                                                text = "✓",
                                                color = ZemeniGoldLight,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            )
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { onRestore(actualIdx) },
                                            border = BorderStroke(1.dp, ZemeniCyanBorder),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("history_restore_btn_$actualIdx"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Restore,
                                                contentDescription = null,
                                                tint = ZemeniCyan,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = strings.historyRestoreBtn,
                                                color = ZemeniCyan,
                                                fontSize = 12.sp,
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
fun HearingRemindersDialog(
    reminders: List<HearingReminder>,
    defaultCaseNumber: String,
    language: AppLanguage,
    strings: ZemeniStrings,
    onAddReminder: (caseNumber: String, ethDate: EthiopianDate, hour24: Int, minute: Int, note: String) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var caseNo by remember(defaultCaseNumber) { mutableStateOf(defaultCaseNumber) }
    var selectedDate by remember { mutableStateOf(EthiopianCalendarHelper.todayEthiopian()) }
    var hour24 by remember { mutableIntStateOf(9) }
    var minute by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .heightIn(max = 640.dp)
                .testTag("hearing_reminders_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = ZemeniBgCard,
            border = BorderStroke(1.dp, ZemeniGoldBorder),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.AddAlarm,
                            contentDescription = null,
                            tint = ZemeniGoldLight,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.remindersDialogTitle,
                            color = ZemeniTextMain,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = strings.closeButton,
                            tint = ZemeniTextMuted,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Form
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ZemeniBgDeep,
                    border = BorderStroke(1.dp, ZemeniBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = caseNo,
                            onValueChange = { caseNo = it },
                            label = { Text(strings.docketNumberLabel) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reminder_case_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { showDatePicker = true },
                                border = BorderStroke(1.dp, ZemeniGoldBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("reminder_date_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    tint = ZemeniGoldLight,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = selectedDate.formatted(),
                                    color = ZemeniGoldLight,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ZemeniBgElevated,
                                border = BorderStroke(1.dp, ZemeniBorder),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { hour24 = (hour24 + 23) % 24 },
                                        modifier = Modifier.testTag("reminder_hour_prev"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = "Earlier hour",
                                            tint = ZemeniCyan,
                                        )
                                    }
                                    Text(
                                        text = "${hour24.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}",
                                        color = ZemeniTextMain,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        modifier = Modifier
                                            .clickable { minute = (minute + 15) % 60 }
                                            .padding(vertical = 8.dp),
                                    )
                                    IconButton(
                                        onClick = { hour24 = (hour24 + 1) % 24 },
                                        modifier = Modifier.testTag("reminder_hour_next"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Later hour",
                                            tint = ZemeniCyan,
                                        )
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            placeholder = { Text(strings.reminderNoteHint) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reminder_note_input"),
                        )
                        Button(
                            onClick = {
                                onAddReminder(
                                    caseNo.trim().ifBlank { "—" },
                                    selectedDate,
                                    hour24,
                                    minute,
                                    note.trim(),
                                )
                                note = ""
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ZemeniGold,
                                contentColor = ZemeniOnGold,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("reminder_add_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddAlarm,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.reminderAddBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (reminders.isEmpty()) {
                    Text(
                        text = strings.reminderEmptyLabel,
                        color = ZemeniTextMuted,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        textAlign = TextAlign.Center,
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false),
                    ) {
                        items(reminders, key = { it.id }) { rem ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ZemeniBgDeep,
                                border = BorderStroke(1.dp, ZemeniBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${rem.caseNumber} • ${rem.ethiopianDateText} @ ${rem.timeLabel}",
                                            color = ZemeniGoldLight,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                        )
                                        if (rem.note.isNotBlank()) {
                                            Text(
                                                text = rem.note,
                                                color = ZemeniTextMuted,
                                                fontSize = 12.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onDeleteReminder(rem.id) },
                                        modifier = Modifier.testTag("reminder_delete_${rem.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = strings.deleteButton,
                                            tint = ZemeniDanger,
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

    if (showDatePicker) {
        EthiopianDatePickerDialog(
            initialRawDate = selectedDate.formatted(),
            language = language,
            strings = strings,
            onDismiss = { showDatePicker = false },
            onSelectDate = {
                selectedDate = it
                showDatePicker = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickCitationsDialog(
    language: AppLanguage,
    strings: ZemeniStrings,
    onInsert: (String) -> Unit,
    onCopy: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var activeCategory by remember { mutableStateOf(CitationCategory.PROCEDURE) }
    val snippets = remember(activeCategory) { QuickCitationsBank.byCategory(activeCategory) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 540.dp)
                .heightIn(max = 620.dp)
                .testTag("quick_citations_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = ZemeniBgCard,
            border = BorderStroke(1.dp, ZemeniCyanBorder),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.AutoStories,
                            contentDescription = null,
                            tint = ZemeniCyan,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.citationsDialogTitle,
                            color = ZemeniTextMain,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = strings.closeButton,
                            tint = ZemeniTextMuted,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CitationCategory.entries.forEach { cat ->
                        val selected = cat == activeCategory
                        val label = if (language == AppLanguage.AMHARIC) cat.amharicLabel else cat.englishLabel
                        FilterChip(
                            selected = selected,
                            onClick = { activeCategory = cat },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ZemeniGoldSoft,
                                selectedLabelColor = ZemeniGoldLight,
                                labelColor = ZemeniTextMuted,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ZemeniBorder,
                                selectedBorderColor = ZemeniGoldBorder,
                            ),
                            modifier = Modifier.testTag("citation_cat_${cat.name.lowercase()}"),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    items(snippets, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ZemeniBgDeep,
                            border = BorderStroke(1.dp, ZemeniBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = if (language == AppLanguage.AMHARIC) item.titleAm else item.titleEn,
                                    color = ZemeniGoldLight,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = item.citationText,
                                    color = ZemeniTextMain,
                                    fontSize = 12.5.sp,
                                    lineHeight = 19.sp,
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedButton(
                                        onClick = { onCopy(item.citationText) },
                                        border = BorderStroke(1.dp, ZemeniBorder),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("citation_copy_${item.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = null,
                                            tint = ZemeniTextMuted,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.copyButton, color = ZemeniTextMuted, fontSize = 12.sp)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = { onInsert(item.citationText) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ZemeniGold,
                                            contentColor = ZemeniOnGold,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("citation_insert_${item.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.PlaylistAdd,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            strings.citationsInsertBtn,
                                            fontSize = 12.sp,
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
    }
}
