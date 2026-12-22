package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ChatMessage
import com.example.data.model.MessageRole
import com.example.ui.components.ZemeniPrismBadge
import com.example.ui.i18n.ZemeniStrings
import com.example.ui.theme.ZemeniBgCard
import com.example.ui.theme.ZemeniBgDeep
import com.example.ui.theme.ZemeniBgElevated
import com.example.ui.theme.ZemeniBgHeader
import com.example.ui.theme.ZemeniBgSurface
import com.example.ui.theme.ZemeniBorder
import com.example.ui.theme.ZemeniCyan
import com.example.ui.theme.ZemeniCyanBorder
import com.example.ui.theme.ZemeniCyanLight
import com.example.ui.theme.ZemeniCyanSoft
import com.example.ui.theme.ZemeniDanger
import com.example.ui.theme.ZemeniGold
import com.example.ui.theme.ZemeniGoldBorder
import com.example.ui.theme.ZemeniGoldDeep
import com.example.ui.theme.ZemeniGoldLight
import com.example.ui.theme.ZemeniGoldSoft
import com.example.ui.theme.ZemeniOnGold
import com.example.ui.theme.ZemeniSuccess
import com.example.ui.theme.ZemeniTextMain
import com.example.ui.theme.ZemeniTextMuted
import com.example.ui.viewmodel.WorkspaceChatSyncInfo
import java.util.Locale

@Composable
fun ChatPanel(
    strings: ZemeniStrings,
    messages: List<ChatMessage>,
    chatInput: String,
    pendingImages: List<Uri>,
    isGenerating: Boolean,
    streamingText: String?,
    isRecording: Boolean,
    isSpeaking: Boolean,
    workspaceSyncInfo: WorkspaceChatSyncInfo,
    errorMessage: String? = null,
    onDismissError: () -> Unit = {},
    onBackToWorkspace: () -> Unit = {},
    onChatInputChange: (String) -> Unit,
    onPickPhotos: () -> Unit,
    onRemovePhoto: (Int) -> Unit,
    onToggleVoice: () -> Unit,
    onSend: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    onSendToSummary: (String) -> Unit,
    onSendToDraft: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onOpenLegalSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingText) {
        val total = messages.size + if (streamingText != null) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Bidirectional Workspace Sync Banner
        WorkspaceSyncBanner(
            strings = strings,
            syncInfo = workspaceSyncInfo,
            onBackToWorkspace = onBackToWorkspace,
        )

        // Dismissible Inline AI Error Banner
        if (!errorMessage.isNullOrBlank()) {
            InlineErrorBanner(
                message = errorMessage,
                dismissLabel = strings.dismissErrorLabel,
                onDismiss = onDismissError,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }

        // Message list
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty() && streamingText == null) {
                EmptyChatPlaceholder(strings = strings, modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(messages, key = { it.id.ifEmpty { it.hashCode().toString() } }) { msg ->
                        ChatBubble(
                            message = msg,
                            strings = strings,
                            isSpeaking = isSpeaking,
                            onSpeak = { onSpeakText(msg.text) },
                            onToSummary = { onSendToSummary(msg.text) },
                            onToDraft = { onSendToDraft(msg.text) },
                            onCopy = { onCopyText(msg.text) },
                        )
                    }

                    if (streamingText != null) {
                        item(key = "streaming_bubble") {
                            StreamingBotBubble(
                                text = streamingText,
                                statusLabel = strings.thinkingStatus,
                            )
                        }
                    }
                }
            }
        }

        // Quick Prompt Chips Row (matching screenshot above composer)
        HorizontalDivider(color = ZemeniBorder, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ZemeniBgHeader.copy(alpha = 0.92f))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (workspaceSyncInfo.totalAttachments > 0 || workspaceSyncInfo.hasNotesOrSummary) {
                QuickPromptChip(
                    text = strings.chatAnalyzeWorkspacePhotosChip,
                    containerColor = ZemeniSuccess.copy(alpha = 0.16f),
                    borderColor = ZemeniSuccess.copy(alpha = 0.55f),
                    textColor = ZemeniSuccess,
                    iconTint = ZemeniSuccess,
                    onClick = { onQuickPrompt(strings.chatAnalyzeWorkspacePhotosPrompt) },
                    modifier = Modifier.testTag("quick_workspace_photos_chip"),
                )
            }
            if (workspaceSyncInfo.hasDraft) {
                QuickPromptChip(
                    text = strings.chatReviewDraftChip,
                    containerColor = ZemeniGoldSoft,
                    borderColor = ZemeniGold,
                    textColor = ZemeniGoldLight,
                    iconTint = ZemeniGoldLight,
                    onClick = { onQuickPrompt(strings.chatReviewDraftPrompt) },
                    modifier = Modifier.testTag("quick_review_draft_chip"),
                )
            }
            QuickPromptChip(
                text = strings.quickSummarizeChip,
                containerColor = ZemeniCyanSoft,
                borderColor = ZemeniCyanBorder,
                textColor = ZemeniCyanLight,
                iconTint = ZemeniCyan,
                onClick = { onQuickPrompt(strings.quickSummarizePrompt) },
                modifier = Modifier.testTag("quick_summarize_chip"),
            )
            QuickPromptChip(
                text = strings.quickIssuesChip,
                containerColor = ZemeniBgElevated.copy(alpha = 0.72f),
                borderColor = ZemeniBorder,
                textColor = ZemeniTextMain,
                iconTint = ZemeniCyanLight,
                onClick = { onQuickPrompt(strings.quickIssuesPrompt) },
                modifier = Modifier.testTag("quick_issues_chip"),
            )
            QuickPromptChip(
                text = strings.quickDraftChip,
                containerColor = ZemeniGoldSoft,
                borderColor = ZemeniGoldBorder,
                textColor = ZemeniGoldLight,
                iconTint = ZemeniGold,
                onClick = { onQuickPrompt(strings.quickDraftPrompt) },
                modifier = Modifier.testTag("quick_draft_chip"),
            )
            QuickPromptChip(
                text = strings.legalSearchButton,
                containerColor = ZemeniCyanSoft,
                borderColor = ZemeniCyanBorder,
                textColor = ZemeniCyanLight,
                iconTint = ZemeniGold,
                onClick = onOpenLegalSearch,
                modifier = Modifier.testTag("quick_legal_search_chip"),
            )
        }

        // Attached Photos Preview Strip
        if (pendingImages.isNotEmpty()) {
            AttachmentThumbnailStrip(
                uris = pendingImages,
                onRemove = onRemovePhoto,
            )
        }

        // Bottom Composer Bar matching screenshot
        Surface(
            color = ZemeniBgHeader,
            border = BorderStroke(1.dp, ZemeniBorder),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                // Photo Button
                ComposerToolButton(
                    icon = Icons.Filled.PhotoCamera,
                    label = strings.photoButton,
                    accentColor = ZemeniCyanLight,
                    borderColor = ZemeniCyanBorder,
                    backgroundColor = ZemeniBgElevated,
                    onClick = onPickPhotos,
                    modifier = Modifier.testTag("chat_photo_button"),
                )

                // Voice Dictation Button
                val voiceBg by animateColorAsState(
                    targetValue = if (isRecording) ZemeniDanger.copy(alpha = 0.25f) else ZemeniBgElevated,
                    label = "voiceBg",
                )
                val voiceBorder by animateColorAsState(
                    targetValue = if (isRecording) ZemeniDanger else ZemeniGoldBorder,
                    label = "voiceBorder",
                )
                ComposerToolButton(
                    icon = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                    label = if (isRecording) strings.stopVoiceButton else strings.voiceButton,
                    accentColor = if (isRecording) Color(0xFFFECDD3) else ZemeniGoldLight,
                    borderColor = voiceBorder,
                    backgroundColor = voiceBg,
                    onClick = onToggleVoice,
                    modifier = Modifier.testTag("chat_voice_button"),
                )

                // Input Field
                OutlinedTextField(
                    value = chatInput,
                    onValueChange = onChatInputChange,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp, max = 140.dp)
                        .testTag("chat_input_field"),
                    placeholder = {
                        Text(
                            text = strings.chatInputHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZemeniTextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = ZemeniTextMain),
                    shape = RoundedCornerShape(14.dp),
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ZemeniBgSurface,
                        unfocusedContainerColor = ZemeniBgSurface,
                        focusedBorderColor = ZemeniGold,
                        unfocusedBorderColor = ZemeniBorder,
                        cursorColor = ZemeniGold,
                    ),
                )

                // Send Gold Button
                Button(
                    onClick = onSend,
                    enabled = !isGenerating && (chatInput.isNotBlank() || pendingImages.isNotEmpty()),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("chat_send_button"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ZemeniGold,
                        contentColor = ZemeniOnGold,
                        disabledContainerColor = ZemeniGold.copy(alpha = 0.4f),
                        disabledContentColor = ZemeniOnGold.copy(alpha = 0.7f),
                    ),
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = ZemeniOnGold,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = strings.sendButton,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceSyncBanner(
    strings: ZemeniStrings,
    syncInfo: WorkspaceChatSyncInfo,
    onBackToWorkspace: () -> Unit,
) {
    val hasSyncedContent = syncInfo.totalAttachments > 0 || syncInfo.hasNotesOrSummary || syncInfo.hasDraft
    val syncSummary = if (syncInfo.totalAttachments > 0) {
        String.format(
            Locale.getDefault(),
            strings.chatWorkspaceSyncFormat,
            syncInfo.photoCount,
            syncInfo.docCount,
        )
    } else if (syncInfo.hasNotesOrSummary || syncInfo.hasDraft) {
        String.format(Locale.getDefault(), strings.chatWorkspaceSyncFormat, 0, 0)
    } else {
        strings.chatWorkspaceSyncEmpty
    }

    Surface(
        color = ZemeniBgHeader.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, if (hasSyncedContent) ZemeniCyanBorder else ZemeniBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("chat_workspace_sync_banner"),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Sync,
                contentDescription = null,
                tint = if (hasSyncedContent) ZemeniCyanLight else ZemeniTextMuted,
                modifier = Modifier.size(16.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = syncInfo.docketLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = ZemeniGoldLight,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (syncInfo.hasDraft) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ZemeniGoldSoft,
                            border = BorderStroke(1.dp, ZemeniGoldBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Gavel,
                                    contentDescription = null,
                                    tint = ZemeniGoldLight,
                                    modifier = Modifier.size(10.dp),
                                )
                                Text(
                                    text = strings.chatDraftSyncedBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZemeniGoldLight,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = syncSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasSyncedContent) ZemeniCyanLight else ZemeniTextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onBackToWorkspace)
                    .testTag("chat_back_to_workspace_btn"),
                shape = RoundedCornerShape(10.dp),
                color = ZemeniBgElevated,
                border = BorderStroke(1.dp, ZemeniGoldBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.chatBackToWorkspaceBtn,
                        tint = ZemeniGoldLight,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = strings.chatBackToWorkspaceBtn,
                        style = MaterialTheme.typography.labelSmall,
                        color = ZemeniGoldLight,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun InlineErrorBanner(
    message: String,
    dismissLabel: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("inline_error_banner"),
        shape = RoundedCornerShape(12.dp),
        color = ZemeniDanger.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, ZemeniDanger.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = Color(0xFFFCA5A5),
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = ZemeniTextMain,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dismiss_error_btn"),
            ) {
                Text(
                    text = dismissLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFCA5A5),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun EmptyChatPlaceholder(
    strings: ZemeniStrings,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .widthIn(max = 420.dp)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(ZemeniGold.copy(alpha = 0.24f), Color.Transparent)
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            ZemeniPrismBadge(size = 82.dp)
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = strings.emptyChatTitle,
            style = MaterialTheme.typography.titleMedium,
            color = ZemeniGoldLight,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = strings.emptyChatSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = ZemeniTextMuted,
        )
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    strings: ZemeniStrings,
    isSpeaking: Boolean,
    onSpeak: () -> Unit,
    onToSummary: () -> Unit,
    onToDraft: () -> Unit,
    onCopy: () -> Unit,
) {
    val isUser = message.roleEnum() == MessageRole.USER
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (isUser) 28.dp else 0.dp,
                end = if (isUser) 0.dp else 20.dp,
            ),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!isUser) {
            ZemeniPrismBadge(size = 30.dp)
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier.weight(1f, fill = false),
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        ) {
            Text(
                text = if (isUser) strings.chatUserLabel else strings.navChatMenu,
                style = MaterialTheme.typography.labelSmall,
                color = if (isUser) ZemeniCyanLight.copy(alpha = 0.85f) else ZemeniGoldLight.copy(alpha = 0.88f),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
            Surface(
                modifier = Modifier.widthIn(max = 580.dp),
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (isUser) 18.dp else 4.dp,
                    bottomEnd = if (isUser) 4.dp else 18.dp,
                ),
                color = if (isUser) ZemeniBgElevated else ZemeniBgSurface.copy(alpha = 0.96f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isUser) ZemeniCyanBorder else ZemeniGoldBorder,
                ),
                shadowElevation = if (isUser) 2.dp else 5.dp,
                tonalElevation = if (isUser) 2.dp else 4.dp,
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    if (message.attachmentCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ZemeniCyanSoft,
                            border = BorderStroke(1.dp, ZemeniCyanBorder),
                            modifier = Modifier.padding(bottom = 8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoCamera,
                                    contentDescription = strings.photoButton,
                                    tint = ZemeniCyanLight,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "${message.attachmentCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZemeniCyanLight,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ZemeniTextMain,
                    )

                    if (!isUser && message.text.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            BubbleActionChip(
                                icon = Icons.AutoMirrored.Filled.VolumeUp,
                                label = if (isSpeaking) strings.stopReadingButton else strings.readAloudButton,
                                onClick = onSpeak,
                            )
                            BubbleActionChip(
                                icon = Icons.Filled.Summarize,
                                label = strings.toSummaryButton,
                                onClick = onToSummary,
                            )
                            BubbleActionChip(
                                icon = Icons.Filled.Description,
                                label = strings.toDraftButton,
                                onClick = onToDraft,
                            )
                            BubbleActionChip(
                                icon = Icons.Filled.ContentCopy,
                                label = strings.copyButton,
                                onClick = onCopy,
                            )
                        }
                    }
                }
            }
        }

        if (isUser) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(ZemeniCyanSoft)
                    .border(1.dp, ZemeniCyanBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = strings.chatUserLabel,
                    tint = ZemeniCyanLight,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

@Composable
private fun StreamingBotBubble(
    text: String,
    statusLabel: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 20.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        ZemeniPrismBadge(size = 30.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            modifier = Modifier.widthIn(max = 580.dp),
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp),
            color = ZemeniBgSurface.copy(alpha = 0.96f),
            border = BorderStroke(1.2.dp, ZemeniGold),
            shadowElevation = 5.dp,
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = ZemeniGold,
                        strokeWidth = 2.dp,
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = ZemeniGoldLight,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ZemeniTextMain,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickPromptChip(
    text: String,
    containerColor: Color,
    borderColor: Color,
    textColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ComposerToolButton(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    borderColor: Color,
    backgroundColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BubbleActionChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = ZemeniBgElevated,
        border = BorderStroke(1.dp, ZemeniBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = ZemeniCyanLight,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ZemeniTextMain,
            )
        }
    }
}

@Composable
fun AttachmentThumbnailStrip(
    uris: List<Uri>,
    onRemove: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ZemeniBgSurface)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        uris.forEachIndexed { index, uri ->
            Box(modifier = Modifier.size(58.dp)) {
                AsyncImage(
                    model = uri,
                    contentDescription = "Attachment ${index + 1}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, ZemeniGold, RoundedCornerShape(10.dp)),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(ZemeniDanger)
                        .clickable { onRemove(index) },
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
