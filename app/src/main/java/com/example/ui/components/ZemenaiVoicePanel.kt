package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.ZemeniStrings
import com.example.ui.screens.zemeniFieldColors
import com.example.ui.theme.ZemeniBgCard
import com.example.ui.theme.ZemeniBgElevated
import com.example.ui.theme.ZemeniBgSurface
import com.example.ui.theme.ZemeniBorder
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
import com.example.voice.ZemenaiVoiceState
import com.example.voice.ZemenaiVoiceStatus
import java.util.Locale

@Composable
fun ZemenaiVoiceMiniBar(
    strings: ZemeniStrings,
    voiceState: ZemenaiVoiceState,
    onExpand: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val queue = voiceState.queue
    val statusText = localizedVoiceStatus(strings, voiceState.status)
    val chunkBadge = if (queue.totalChunks > 0) {
        val displayIndex = (queue.currentIndex + 1).coerceAtLeast(if (queue.currentIndex >= 0) 1 else 0)
        String.format(Locale.US, strings.voiceChunkProgressFormat, displayIndex, queue.totalChunks)
    } else {
        ""
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onExpand)
            .testTag("voice_mini_bar"),
        shape = RoundedCornerShape(14.dp),
        color = ZemeniBgCard,
        border = BorderStroke(1.dp, ZemeniGoldBorder),
        tonalElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = ZemeniGoldSoft,
                border = BorderStroke(1.dp, ZemeniGoldBorder),
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (voiceState.status == ZemenaiVoiceStatus.LOADING) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = ZemeniGoldLight,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = strings.voiceReaderTitle,
                            tint = ZemeniGoldLight,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = voiceState.sourceTitle.ifBlank { strings.voiceReaderTitle },
                    style = MaterialTheme.typography.labelLarge,
                    color = ZemeniGoldLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val activeVoiceLabel = if (voiceState.usingDeviceTts) "TTS" else voiceState.voiceName
                Text(
                    text = buildString {
                        append("$activeVoiceLabel • $statusText")
                        if (chunkBadge.isNotEmpty()) append(" • $chunkBadge")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = ZemeniCyanLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onPrev,
                enabled = queue.currentIndex > 0,
                modifier = Modifier.size(40.dp).testTag("voice_mini_prev_btn"),
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipPrevious,
                    contentDescription = strings.voicePrevBtn,
                    tint = if (queue.currentIndex > 0) ZemeniTextMain else ZemeniTextMuted.copy(alpha = 0.4f),
                )
            }

            if (voiceState.status == ZemenaiVoiceStatus.PLAYING) {
                IconButton(
                    onClick = onPause,
                    modifier = Modifier.size(40.dp).testTag("voice_mini_pause_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = strings.voicePauseBtn,
                        tint = ZemeniGoldLight,
                    )
                }
            } else {
                IconButton(
                    onClick = onResume,
                    enabled = queue.chunks.isNotEmpty() && voiceState.status != ZemenaiVoiceStatus.LOADING,
                    modifier = Modifier.size(40.dp).testTag("voice_mini_resume_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = strings.voiceResumeBtn,
                        tint = ZemeniGoldLight,
                    )
                }
            }

            IconButton(
                onClick = onNext,
                enabled = queue.chunks.isNotEmpty() && queue.currentIndex < queue.totalChunks - 1,
                modifier = Modifier.size(40.dp).testTag("voice_mini_next_btn"),
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = strings.voiceNextBtn,
                    tint = if (queue.chunks.isNotEmpty() && queue.currentIndex < queue.totalChunks - 1) {
                        ZemeniTextMain
                    } else {
                        ZemeniTextMuted.copy(alpha = 0.4f)
                    },
                )
            }

            IconButton(
                onClick = onStop,
                modifier = Modifier.size(40.dp).testTag("voice_mini_stop_btn"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Stop,
                    contentDescription = strings.voiceStopBtn,
                    tint = ZemeniDanger,
                )
            }

            IconButton(
                onClick = onExpand,
                modifier = Modifier.size(40.dp).testTag("voice_mini_expand_btn"),
            ) {
                Icon(
                    imageVector = Icons.Filled.ExpandLess,
                    contentDescription = strings.voiceExpandReaderDesc,
                    tint = ZemeniCyanLight,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ZemenaiVoiceReaderSheet(
    strings: ZemeniStrings,
    voiceState: ZemenaiVoiceState,
    geminiApiKey: String = "",
    onGeminiApiKeyChange: (String) -> Unit = {},
    onDismissCollapse: () -> Unit,
    onCloseAndStop: () -> Unit,
    onReplayFromStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
    onJumpToChunk: (Int) -> Unit,
    onOpenApiKeySettings: () -> Unit = {},
) {
    val queue = voiceState.queue
    val listState = rememberLazyListState()
    var showApiKey by remember { mutableStateOf(false) }
    val statusText = localizedVoiceStatus(strings, voiceState.status)
    val activeIdx = queue.currentIndex
    val progressLabel = String.format(
        Locale.US,
        strings.voiceChunkProgressFormat,
        if (activeIdx >= 0) activeIdx + 1 else 0,
        queue.totalChunks,
    )

    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0 && activeIdx < queue.chunks.size) {
            listState.animateScrollToItem(activeIdx)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissCollapse,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ZemeniBgSurface,
        contentColor = ZemeniTextMain,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("voice_reader_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ZemeniGoldSoft,
                    border = BorderStroke(1.dp, ZemeniGoldBorder),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (voiceState.status == ZemenaiVoiceStatus.LOADING) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = ZemeniGoldLight,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = strings.voiceReaderTitle,
                                tint = ZemeniGoldLight,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.voiceReaderTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = ZemeniGoldLight,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (voiceState.sourceTitle.isNotBlank()) {
                        Text(
                            text = voiceState.sourceTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZemeniTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "${strings.voiceNameLabel} ${voiceState.voiceName} • ${strings.voiceStatusLabel} $statusText • $progressLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZemeniCyanLight,
                        maxLines = 2,
                    )
                }

                IconButton(
                    onClick = onCloseAndStop,
                    modifier = Modifier.size(48.dp).testTag("voice_sheet_close_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = strings.closeButton,
                        tint = ZemeniTextMuted,
                    )
                }
            }

            // Inline optional Gemini API Key input (persisted locally in DataStore)
            OutlinedTextField(
                value = geminiApiKey,
                onValueChange = onGeminiApiKeyChange,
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
                                onClick = { onGeminiApiKeyChange("") },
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
                modifier = Modifier.fillMaxWidth().testTag("voice_api_key_input"),
            )

            // Transport controls row
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onReplayFromStart,
                    enabled = queue.chunks.isNotEmpty() && voiceState.status != ZemenaiVoiceStatus.LOADING,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ZemeniGold,
                        contentColor = ZemeniOnGold,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("voice_play_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = strings.voicePlayBtn,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (activeIdx >= 0) strings.voiceReplayBtn else strings.voicePlayBtn,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (voiceState.status == ZemenaiVoiceStatus.PLAYING) {
                    VoiceControlOutlinedButton(
                        icon = Icons.Filled.Pause,
                        label = strings.voicePauseBtn,
                        enabled = true,
                        isCyan = true,
                        onClick = onPause,
                        modifier = Modifier.testTag("voice_pause_btn"),
                    )
                } else {
                    VoiceControlOutlinedButton(
                        icon = Icons.Filled.PlayArrow,
                        label = strings.voiceResumeBtn,
                        enabled = queue.chunks.isNotEmpty() && voiceState.status != ZemenaiVoiceStatus.LOADING,
                        isCyan = true,
                        onClick = onResume,
                        modifier = Modifier.testTag("voice_resume_btn"),
                    )
                }

                VoiceControlOutlinedButton(
                    icon = Icons.Filled.SkipPrevious,
                    label = strings.voicePrevBtn,
                    enabled = activeIdx > 0,
                    onClick = onPrev,
                    modifier = Modifier.testTag("voice_prev_btn"),
                )

                VoiceControlOutlinedButton(
                    icon = Icons.Filled.SkipNext,
                    label = strings.voiceNextBtn,
                    enabled = queue.chunks.isNotEmpty() && activeIdx < queue.totalChunks - 1,
                    onClick = onNext,
                    modifier = Modifier.testTag("voice_next_btn"),
                )

                VoiceControlOutlinedButton(
                    icon = Icons.Filled.Stop,
                    label = strings.voiceStopBtn,
                    enabled = voiceState.isActiveAudio || activeIdx >= 0,
                    isDanger = true,
                    onClick = onStop,
                    modifier = Modifier.testTag("voice_stop_btn"),
                )
            }

            // Fallback notice banner when cloud Charon falls back to Android TextToSpeech
            if (!voiceState.fallbackNotice.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ZemeniGoldSoft,
                    border = BorderStroke(1.dp, ZemeniGoldBorder),
                    modifier = Modifier.fillMaxWidth().testTag("voice_fallback_banner"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = voiceState.fallbackNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZemeniGoldLight,
                        )
                        TextButton(
                            onClick = onOpenApiKeySettings,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("voice_open_api_key_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = strings.voiceEnterApiKeyBtn,
                                tint = ZemeniCyanLight,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = strings.voiceEnterApiKeyBtn,
                                style = MaterialTheme.typography.labelSmall,
                                color = ZemeniCyanLight,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // Error notice banner if TTS failed
            if (voiceState.status == ZemenaiVoiceStatus.ERROR && !voiceState.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ZemeniDanger.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ZemeniDanger),
                    modifier = Modifier.fillMaxWidth().testTag("voice_error_banner"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = voiceState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZemeniTextMain,
                        )
                        TextButton(
                            onClick = onOpenApiKeySettings,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("voice_error_open_api_key_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = strings.voiceEnterApiKeyBtn,
                                tint = ZemeniGoldLight,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = strings.voiceEnterApiKeyBtn,
                                style = MaterialTheme.typography.labelSmall,
                                color = ZemeniGoldLight,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = ZemeniBorder, thickness = 1.dp)

            if (queue.chunks.isNotEmpty()) {
                Text(
                    text = strings.voiceChunksTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = ZemeniGoldLight,
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 300.dp)
                        .testTag("voice_chunks_list"),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(queue.chunks) { index, chunkText ->
                        val isCurrent = index == activeIdx
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onJumpToChunk(index) }
                                .testTag("voice_chunk_item_$index"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrent) ZemeniGoldSoft else ZemeniBgCard,
                            border = BorderStroke(
                                width = if (isCurrent) 1.5.dp else 1.dp,
                                color = if (isCurrent) ZemeniGoldBorder else ZemeniBorder,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "${index + 1}.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isCurrent) ZemeniGoldLight else ZemeniCyanLight,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = chunkText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isCurrent) ZemeniTextMain else ZemeniTextMuted,
                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun VoiceControlOutlinedButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCyan: Boolean = false,
    isDanger: Boolean = false,
) {
    val container = when {
        isDanger -> ZemeniDanger.copy(alpha = 0.14f)
        isCyan -> ZemeniCyanSoft
        else -> ZemeniBgElevated
    }
    val border = when {
        !enabled -> ZemeniBorder.copy(alpha = 0.5f)
        isDanger -> ZemeniDanger.copy(alpha = 0.7f)
        isCyan -> ZemeniCyanBorder
        else -> ZemeniBorder
    }
    val content = when {
        !enabled -> ZemeniTextMuted.copy(alpha = 0.5f)
        isDanger -> ZemeniDanger
        isCyan -> ZemeniCyanLight
        else -> ZemeniTextMain
    }

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = container,
            contentColor = content,
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(17.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
        )
    }
}

private fun localizedVoiceStatus(
    strings: ZemeniStrings,
    status: ZemenaiVoiceStatus,
): String = when (status) {
    ZemenaiVoiceStatus.IDLE -> strings.voiceStatusIdle
    ZemenaiVoiceStatus.LOADING -> strings.voiceStatusLoading
    ZemenaiVoiceStatus.PLAYING -> strings.voiceStatusPlaying
    ZemenaiVoiceStatus.PAUSED -> strings.voiceStatusPaused
    ZemenaiVoiceStatus.STOPPED -> strings.voiceStatusStopped
    ZemenaiVoiceStatus.ERROR -> strings.voiceStatusError
}
