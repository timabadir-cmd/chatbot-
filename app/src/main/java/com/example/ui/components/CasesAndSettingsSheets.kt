package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.ManageAccounts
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
    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onExportJson,
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp),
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
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp),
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
                modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp),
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
            items(cases, key = { it.id }) { legalCase ->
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
                        width = 1.dp,
                        color = if (active) ZemeniGold else ZemeniBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = legalCase.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (active) ZemeniGoldLight else ZemeniTextMain,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${legalCase.category} • $dateText",
                                style = MaterialTheme.typography.bodySmall,
                                color = ZemeniTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (cases.size > 1) {
                            IconButton(
                                onClick = { onDeleteCaseRequest(legalCase) },
                                modifier = Modifier.size(36.dp),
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
    userEmail: String?,
    knownAccounts: List<KnownGoogleAccount>,
    isSwitchingAccount: Boolean = false,
    switchAccountError: String? = null,
    onDismiss: () -> Unit,
    onSave: (AppLanguage, ZemeniModelOption, String, String) -> Unit,
    onSwitchAccount: () -> Unit,
    onSignOut: () -> Unit,
) {
    var selectedLang by remember(currentLanguage) { mutableStateOf(currentLanguage) }
    var selectedModel by remember(currentModel) { mutableStateOf(currentModel) }
    var courtName by remember(currentCourtName) { mutableStateOf(currentCourtName) }
    var geminiApiKey by remember(currentGeminiApiKey) { mutableStateOf(currentGeminiApiKey) }
    var showApiKey by remember { mutableStateOf(false) }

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
