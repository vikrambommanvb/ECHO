package com.echo.app.features.capture

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.echo.app.core.icons.EchoIcons
import com.echo.app.core.tokens.EchoColors
import com.echo.app.core.tokens.EchoShapes
import com.echo.app.core.tokens.EchoSpacing
import com.echo.app.core.utils.DateTimeUtils
import com.echo.app.ui.components.GlassErrorBanner
import com.echo.app.ui.components.GlassModalDragHandle
import com.echo.app.ui.components.PillButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceRecorderSheet(
    audioManager: VoiceAudioManager,
    onSave: (audioPath: String, durationMs: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val state by audioManager.recordingState.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    DisposableEffect(Unit) {
        audioManager.startRecording()
        onDispose {
            if (audioManager.recordingState.value.isRecording) {
                audioManager.discardRecording()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            audioManager.discardRecording()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = EchoColors.Surface,
        contentColor = EchoColors.TextPrimary,
        shape = EchoShapes.Sheet,
        dragHandle = { GlassModalDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = EchoSpacing.Lg, vertical = EchoSpacing.Md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = EchoIcons.AudioWave,
                    contentDescription = null,
                    tint = EchoColors.TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "VOICE MEMORY · ON-DEVICE AAC",
                    style = MaterialTheme.typography.labelSmall,
                    color = EchoColors.TextSecondary,
                )
            }

            Spacer(modifier = Modifier.height(EchoSpacing.Md))

            Text(
                text = DateTimeUtils.formatDuration(state.elapsedMs),
                style = MaterialTheme.typography.displayMedium,
                color = EchoColors.TextPrimary,
            )

            Spacer(modifier = Modifier.height(EchoSpacing.Md))

            if (state.error != null) {
                GlassErrorBanner(
                    message = state.error ?: "Unable to record audio",
                    onRetry = { audioManager.startRecording() },
                )
            } else {
                WaveformVisualizer(
                    amplitudes = state.amplitudes,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp),
                )
            }

            Spacer(modifier = Modifier.height(EchoSpacing.Sm))

            Text(
                text = "Stored privately as audio only. Never transcribed or uploaded.",
                style = MaterialTheme.typography.bodyMedium,
                color = EchoColors.TextTertiary,
            )

            Spacer(modifier = Modifier.height(EchoSpacing.Lg))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
            ) {
                PillButton(
                    label = "Discard",
                    onClick = {
                        audioManager.discardRecording()
                        onDismiss()
                    },
                    prominent = false,
                    modifier = Modifier.weight(1f),
                )
                PillButton(
                    label = "Save",
                    onClick = {
                        val saved = audioManager.finishRecording()
                        if (saved != null) {
                            onSave(saved.first, saved.second)
                        } else {
                            onDismiss()
                        }
                    },
                    prominent = true,
                    enabled = state.isRecording && state.error == null,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(EchoSpacing.Md))
        }
    }
}

@Composable
private fun WaveformVisualizer(
    amplitudes: List<Float>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val bars = 40
        val barWidth = (size.width / (bars * 1.65f)).coerceAtLeast(3f)
        val gap = (size.width - bars * barWidth) / (bars - 1).coerceAtLeast(1)
        val midY = size.height / 2f

        for (i in 0 until bars) {
            val sampleIdx = amplitudes.size - bars + i
            val amp = if (sampleIdx in amplitudes.indices) amplitudes[sampleIdx] else 0.08f
            val barH = (size.height * 0.85f * amp).coerceAtLeast(6f)
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = EchoColors.TextPrimary.copy(alpha = 0.35f + amp * 0.6f),
                topLeft = Offset(x, midY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}
