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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.AppLanguage
import com.example.data.model.LegalCase
import com.example.data.model.ZemeniModelOption
import com.example.data.preferences.KnownGoogleAccount
import com.example.ui.i18n.ZemeniStrings
import com.example.ui.screens.zemeniFieldColors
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CasesPanelContent(
    strings: ZemeniStrings,
    cases: List<LegalCase>,
    activeCaseId: String,
    onNewCaseClick: () -> Unit,
    onSelectCase: (String) -> Unit,
    onDeleteCaseRequest: (LegalCase) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onExportCaseTxt: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredCases = remember(cases, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            cases
        } else {
            cases.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.category.contains(q, ignoreCase = true)
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Brand Sidebar Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ZemeniPrismBadge(size = 38.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = ZemeniGoldLight,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = String.format(Locale.getDefault(), strings.sidebarCasesCountFormat, cases.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = ZemeniCyanLight,
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ZemeniCyanSoft,
                border = BorderStroke(1.dp, ZemeniCyanBorder),
            ) {
                Text(
                    text = "${cases.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZemeniCyanLight,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onNewCaseClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("new_case_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ZemeniGold,
                    contentColor = ZemeniOnGold,
                ),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.newCaseButton,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = ZemeniCyanLight,
                        modifier = Modifier.size(18.dp),
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = strings.cancelButton,
                                tint = ZemeniTextMuted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                },
                placeholder = {
                    Text(
                        text = strings.sidebarSearchHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZemeniTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                textStyle = MaterialTheme.typography.bodySmall.copy(color = ZemeniTextMain),
                shape = RoundedCornerShape(12.dp),
                colors = zemeniFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sidebar_search_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onExportJson,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ZemeniBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ZemeniBgElevated,
                        contentColor = ZemeniTextMain,
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.exportJsonButton, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onImportJson,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ZemeniBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ZemeniBgElevated,
                        contentColor = ZemeniTextMain,
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.importJsonButton, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = onExportCaseTxt,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ZemeniCyanBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ZemeniCyanSoft,
                    contentColor = ZemeniCyanLight,
                ),
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.exportCaseTxtButton, style = MaterialTheme.typography.labelMedium)
            }
        }

        HorizontalDivider(color = ZemeniBorder, thickness = 1.dp)

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filteredCases, key = { it.id }) { legalCase ->
                val active = legalCase.id == activeCaseId
                val dateText = remember(legalCase.updatedAt) {
                    val ts = legalCase.updatedAt?.toDate() ?: Date()
                    SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(ts)
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectCase(legalCase.id) }
                        .testTag("case_card_${legalCase.id}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) ZemeniGoldSoft else ZemeniBgSurface,
                    border = BorderStroke(
                        width = if (active) 1.25.dp else 1.dp,
                        color = if (active) ZemeniGold else ZemeniBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 0.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Active Docket Accent Bar
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                                .background(if (active) ZemeniGold else ZemeniBorder.copy(alpha = 0.4f))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = legalCase.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (active) ZemeniGoldLight else ZemeniTextMain,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${legalCase.category} • $dateText",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (active) ZemeniCyanLight.copy(alpha = 0.85f) else ZemeniTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (cases.size > 1) {
                            IconButton(
                                onClick = { onDeleteCaseRequest(legalCase) },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = strings.deleteButton,
                                    tint = ZemeniTextMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NewCaseDialog(
    strings: ZemeniStrings,
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var category by remember(strings.defaultCaseCategory) { mutableStateOf(strings.defaultCaseCategory) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZemeniBgCard,
        titleContentColor = ZemeniGoldLight,
        textContentColor = ZemeniTextMain,
        title = { Text(strings.newCaseDialogTitle, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.caseTitleLabel) },
                    placeholder = { Text(strings.defaultCaseTitle) },
                    singleLine = true,
                    colors = zemeniFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("new_case_title_input"),
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(strings.caseCategoryLabel) },
                    singleLine = true,
                    colors = zemeniFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("new_case_category_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, category) },
                colors = ButtonDefaults.buttonColors(containerColor = ZemeniGold, contentColor = ZemeniOnGold),
                modifier = Modifier.testTag("confirm_new_case_btn"),
            ) {
                Text(strings.createButton, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelButton, color = ZemeniTextMuted)
            }
        },
    )
}

@Composable
fun DeleteCaseDialog(
    strings: ZemeniStrings,
    caseToDelete: LegalCase,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZemeniBgCard,
        titleContentColor = ZemeniGoldLight,
        textContentColor = ZemeniTextMain,
        title = { Text(strings.deleteCaseTitle) },
        text = { Text(caseToDelete.title) },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(containerColor = ZemeniDanger, contentColor = ZemeniTextMain),
            ) {
                Text(strings.deleteButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelButton, color = ZemeniTextMuted)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDialog(
    strings: ZemeniStrings,
    currentLanguage: AppLanguage,
    currentModel: ZemeniModelOption,
    currentCourtName: String,
    currentGeminiApiKey: String,
    currentPasscode: String,
    isTestingConnection: Boolean,
    connectionTestResult: String?,
    userEmail: String?,
    knownAccounts: List<KnownGoogleAccount>,
    notificationsEnabled: Boolean = false,
    isSwitchingAccount: Boolean = false,
    switchAccountError: String? = null,
    onDismiss: () -> Unit,
    onTestConnection: (String) -> Unit,
    onSetPasscode: (String) -> Boolean,
    onRequestNotificationPermission: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onSave: (AppLanguage, ZemeniModelOption, String, String) -> Unit,
    onSwitchAccount: () -> Unit,
    onSignOut: () -> Unit,
) {
    var selectedLang by remember(currentLanguage) { mutableStateOf(currentLanguage) }
    var selectedModel by remember(currentModel) { mutableStateOf(currentModel) }
    var courtName by remember(currentCourtName) { mutableStateOf(currentCourtName) }
    var geminiApiKey by remember(currentGeminiApiKey) { mutableStateOf(currentGeminiApiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var pinInput by remember(currentPasscode) { mutableStateOf(currentPasscode) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ZemeniBgSurface,
            border = BorderStroke(1.dp, ZemeniGoldBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = ZemeniGoldLight,
                )

                // Language selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.languageLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = ZemeniGoldLight,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = lang == selectedLang
                            FilterChip(
                                selected = selected,
                                onClick = { selectedLang = lang },
                                label = { Text(lang.nativeLabel, style = MaterialTheme.typography.labelMedium) },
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
                            )
                        }
                    }
                }

                // Gemini Model selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.modelLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = ZemeniGoldLight,
                    )
                    ZemeniModelOption.entries.forEach { option ->
                        val selected = option == selectedModel
                        val label = when (option) {
                            ZemeniModelOption.HYDROGEN -> strings.modelHydrogenLabel
                            ZemeniModelOption.FLASH_LITE -> strings.modelFlashLiteLabel
                            ZemeniModelOption.FLASH -> strings.modelFlashLabel
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedModel = option },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) ZemeniCyanSoft else ZemeniBgCard,
                            border = BorderStroke(1.dp, if (selected) ZemeniCyan else ZemeniBorder),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) ZemeniCyanLight else ZemeniTextMain,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }

                // Court Name
                OutlinedTextField(
                    value = courtName,
                    onValueChange = { courtName = it },
                    label = { Text(strings.courtNameLabel) },
                    placeholder = { Text(strings.courtNameHint) },
                    singleLine = true,
                    colors = zemeniFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("settings_court_input"),
                )

                // Optional End-User Gemini API Key
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = geminiApiKey,
                        onValueChange = { geminiApiKey = it },
                        label = { Text(strings.geminiApiKeyLabel) },
                        placeholder = { Text(strings.geminiApiKeyHint) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = strings.geminiApiKeyLabel,
                                tint = ZemeniGoldLight,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (geminiApiKey.isNotEmpty()) {
                                    IconButton(
                                        onClick = { geminiApiKey = "" },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Clear,
                                            contentDescription = strings.clearApiKeyButton,
                                            tint = ZemeniTextMuted,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showApiKey = !showApiKey },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = if (showApiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = strings.geminiApiKeyLabel,
                                        tint = ZemeniCyanLight,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        },
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        colors = zemeniFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("settings_api_key_input"),
                    )
                    Text(
                        text = strings.geminiApiKeyHelp,
                        style = MaterialTheme.typography.labelSmall,
                        color = ZemeniTextMuted,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onTestConnection(geminiApiKey) },
                            enabled = !isTestingConnection,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ZemeniCyanBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ZemeniCyanSoft,
                                contentColor = ZemeniCyanLight,
                            ),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("settings_test_connection_btn"),
                        ) {
                            if (isTestingConnection) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    color = ZemeniCyanLight,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.testConnectionButton, style = MaterialTheme.typography.labelSmall)
                        }
                        if (!connectionTestResult.isNullOrBlank()) {
                            Text(
                                text = connectionTestResult,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (connectionTestResult.startsWith(strings.connectionFailedPrefix)) {
                                    ZemeniDanger
                                } else {
                                    ZemeniSuccess
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Optional Device Passcode Lock (PIN)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ZemeniBgCard,
                    border = BorderStroke(1.dp, ZemeniBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = ZemeniGoldLight,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = strings.passcodeSettingsLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ZemeniGoldLight,
                                )
                            }
                            if (currentPasscode.isNotBlank()) {
                                Text(
                                    text = strings.passcodeActiveBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZemeniSuccess,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { raw ->
                                pinInput = raw.filter { it.isDigit() }.take(8)
                            },
                            placeholder = { Text(strings.passcodePinHint) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            colors = zemeniFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_passcode_input"),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onSetPasscode(pinInput) },
                                enabled = pinInput.length >= 4,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ZemeniGoldBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = ZemeniGoldSoft,
                                    contentColor = ZemeniGoldLight,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_set_pin_btn"),
                            ) {
                                Text(strings.passcodeSetButton, style = MaterialTheme.typography.labelSmall)
                            }
                            if (currentPasscode.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        pinInput = ""
                                        onSetPasscode("")
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, ZemeniBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = ZemeniBgElevated,
                                        contentColor = ZemeniDanger,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_clear_pin_btn"),
                                ) {
                                    Text(strings.passcodeClearButton, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                // App Notifications Access
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ZemeniBgCard,
                    border = BorderStroke(
                        1.dp,
                        if (notificationsEnabled) ZemeniCyanBorder else ZemeniGoldBorder,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = null,
                                    tint = if (notificationsEnabled) ZemeniCyanLight else ZemeniGoldLight,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = strings.notificationsLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ZemeniGoldLight,
                                )
                            }
                            if (notificationsEnabled) {
                                Text(
                                    text = strings.notificationsEnabledBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZemeniSuccess,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (!notificationsEnabled) {
                                Button(
                                    onClick = onRequestNotificationPermission,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ZemeniGold,
                                        contentColor = ZemeniOnGold,
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_allow_notifications_btn"),
                                ) {
                                    Text(
                                        text = strings.notificationsAllowBtn,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenNotificationSettings,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ZemeniCyanBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = ZemeniCyanSoft,
                                    contentColor = ZemeniCyanLight,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_notification_system_btn"),
                            ) {
                                Text(
                                    text = strings.notificationsOpenSettingsBtn,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }

                // Multiple Google Accounts & Sign Out
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ZemeniBgCard,
                    border = BorderStroke(1.dp, ZemeniBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (!userEmail.isNullOrBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.accountLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ZemeniTextMuted,
                                    )
                                    Text(
                                        text = userEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZemeniTextMain,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                TextButton(
                                    onClick = onSignOut,
                                    modifier = Modifier.testTag("sign_out_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = strings.signOutButton,
                                        tint = ZemeniDanger,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.signOutButton, color = ZemeniDanger)
                                }
                            }
                        }

                        if (knownAccounts.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = strings.recentAccountsLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZemeniTextMuted,
                                )
                                knownAccounts.forEach { acc ->
                                    val isCurrent = !userEmail.isNullOrBlank() &&
                                        acc.email.equals(userEmail, ignoreCase = true)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = if (acc.displayName.isNotBlank()) {
                                                "${acc.displayName} (${acc.email})"
                                            } else {
                                                acc.email
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCurrent) ZemeniGoldLight else ZemeniTextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (isCurrent) {
                                            Text(
                                                text = strings.activeAccountBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ZemeniCyanLight,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onSwitchAccount,
                            enabled = !isSwitchingAccount,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .testTag("switch_google_account_btn"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ZemeniCyanBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ZemeniCyanSoft,
                                contentColor = ZemeniCyanLight,
                            ),
                        ) {
                            if (isSwitchingAccount) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = ZemeniCyanLight,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.ManageAccounts,
                                    contentDescription = strings.switchAccountButton,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.switchAccountButton,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        if (!switchAccountError.isNullOrBlank()) {
                            Text(
                                text = switchAccountError,
                                style = MaterialTheme.typography.labelSmall,
                                color = ZemeniDanger,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.closeButton, color = ZemeniTextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(selectedLang, selectedModel, courtName, geminiApiKey) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ZemeniGold,
                            contentColor = ZemeniOnGold,
                        ),
                        modifier = Modifier.testTag("save_settings_btn"),
                    ) {
                        Text(strings.saveSettingsButton, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ApiKeyQuickDialog(
    strings: ZemeniStrings,
    currentApiKey: String,
    isTestingConnection: Boolean,
    connectionTestResult: String?,
    onTestConnection: (String) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var apiKey by remember(currentApiKey) { mutableStateOf(currentApiKey) }
    var showKey by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZemeniBgSurface,
        titleContentColor = ZemeniGoldLight,
        textContentColor = ZemeniTextMain,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.Key, contentDescription = null, tint = ZemeniGoldLight)
                Text(strings.apiKeyModalTitle, style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text(strings.geminiApiKeyLabel) },
                    placeholder = { Text(strings.geminiApiKeyHint) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (apiKey.isNotEmpty()) {
                                IconButton(
                                    onClick = { apiKey = "" },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(Icons.Filled.Clear, contentDescription = strings.clearApiKeyButton, tint = ZemeniTextMuted)
                                }
                            }
                            IconButton(
                                onClick = { showKey = !showKey },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = strings.geminiApiKeyLabel,
                                    tint = ZemeniCyanLight,
                                )
                            }
                        }
                    },
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    colors = zemeniFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_api_key_input"),
                )

                Text(
                    text = strings.geminiApiKeyHelp,
                    style = MaterialTheme.typography.labelSmall,
                    color = ZemeniTextMuted,
                )

                OutlinedButton(
                    onClick = { onTestConnection(apiKey) },
                    enabled = !isTestingConnection,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("quick_test_connection_btn"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ZemeniCyanBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ZemeniCyanSoft,
                        contentColor = ZemeniCyanLight,
                    ),
                ) {
                    if (isTestingConnection) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = ZemeniCyanLight,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.testConnectionButton, style = MaterialTheme.typography.labelMedium)
                }

                if (!connectionTestResult.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ZemeniBgCard,
                        border = BorderStroke(
                            1.dp,
                            if (connectionTestResult.startsWith(strings.connectionFailedPrefix)) ZemeniDanger else ZemeniSuccess,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = if (connectionTestResult.startsWith(strings.connectionFailedPrefix)) ZemeniDanger else ZemeniSuccess,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = connectionTestResult,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (connectionTestResult.startsWith(strings.connectionFailedPrefix)) ZemeniDanger else ZemeniSuccess,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveApiKey(apiKey)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = ZemeniGold, contentColor = ZemeniOnGold),
                modifier = Modifier.testTag("quick_api_key_save_btn"),
            ) {
                Text(strings.saveButton, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.closeButton, color = ZemeniTextMuted)
            }
        },
    )
}

@Composable
fun PasscodeLockOverlay(
    strings: ZemeniStrings,
    onVerifyPin: (String) -> Boolean,
    onForgotUnlockWithGoogle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pin by remember { mutableStateOf("") }
    var wrongAttempt by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ZemeniBgSurface.copy(alpha = 0.98f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ZemeniBgCard,
            border = BorderStroke(1.dp, ZemeniGoldBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = strings.passcodeTitle,
                    tint = ZemeniGoldLight,
                    modifier = Modifier.size(38.dp),
                )
                Text(
                    text = strings.passcodeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = ZemeniGoldLight,
                )
                Text(
                    text = strings.passcodeUnlockHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZemeniTextMuted,
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw ->
                        wrongAttempt = false
                        pin = raw.filter { it.isDigit() }.take(8)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    colors = zemeniFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("passcode_gate_input"),
                )
                if (wrongAttempt) {
                    Text(
                        text = strings.passcodeWrongNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = ZemeniDanger,
                    )
                }
                Button(
                    onClick = {
                        if (!onVerifyPin(pin)) {
                            wrongAttempt = true
                            pin = ""
                        }
                    },
                    enabled = pin.length >= 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("passcode_unlock_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ZemeniGold,
                        contentColor = ZemeniOnGold,
                    ),
                ) {
                    Text(strings.passcodeEnterButton, fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = onForgotUnlockWithGoogle,
                    modifier = Modifier.testTag("passcode_google_fallback_btn"),
                ) {
                    Text(strings.passcodeForgotFallback, color = ZemeniCyanLight)
                }
            }
        }
    }
}
