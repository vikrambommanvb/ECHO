package com.echo.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.echo.app.core.icons.EchoIcons
import com.echo.app.core.tokens.EchoColors
import com.echo.app.core.tokens.EchoShapes
import com.echo.app.core.tokens.EchoSpacing

@Composable
fun AiCaptureBar(
    text: String,
    onTextChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onPlusClick: () -> Unit,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier,
    askModeActive: Boolean = false,
    placeholder: String = "Type here you want...",
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = EchoShapes.Pill,
        fillColor = EchoColors.SurfaceGlassStrong,
        borderColor = if (askModeActive) EchoColors.SpecularRimTop else EchoColors.BorderStrong,
        blurRadius = 28.dp,
        useLiveBlur = true,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(
                icon = EchoIcons.Plus,
                contentDescription = "Add memory or photo",
                onClick = onPlusClick,
                size = 42.dp,
                fillColor = EchoColors.SurfaceGlass,
                showBorder = true,
            )

            Spacer(modifier = Modifier.width(EchoSpacing.Sm))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (text.isEmpty()) {
                    Text(
                        text = if (askModeActive) "Ask your memories..." else placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = EchoColors.TextTertiary,
                    )
                }
                BasicTextField(
                    value = text,
                    onValueChange = onTextChange,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = EchoColors.TextPrimary,
                    ),
                    cursorBrush = SolidColor(EchoColors.TextPrimary),
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (text.isNotBlank()) onSubmit()
                    }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.width(EchoSpacing.Xs))

            AnimatedVisibility(
                visible = text.isNotBlank(),
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                GlassIconButton(
                    icon = EchoIcons.Send,
                    contentDescription = if (askModeActive || text.trimEnd().endsWith("?")) {
                        "Ask Echo"
                    } else {
                        "Save memory"
                    },
                    onClick = onSubmit,
                    iconTint = EchoColors.PillLightText,
                    fillColor = EchoColors.PillLight,
                    showBorder = false,
                    size = 42.dp,
                )
            }

            if (text.isBlank()) {
                GlassIconButton(
                    icon = EchoIcons.Mic,
                    contentDescription = "Record voice note",
                    onClick = onMicClick,
                    size = 42.dp,
                    fillColor = EchoColors.SurfaceGlass,
                    showBorder = true,
                )
            }
        }
    }
}
