package com.echo.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echo.app.core.icons.EchoIcons
import com.echo.app.core.theme.LocalReduceMotion
import com.echo.app.core.tokens.EchoColors
import com.echo.app.core.tokens.EchoShapes
import com.echo.app.core.tokens.EchoSpacing
import kotlin.math.abs

enum class EchoTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME("home", "Home", EchoIcons.Home),
    CHAT("chat", "Chat", EchoIcons.Chat),
    CATEGORIES("categories", "Categories", EchoIcons.Categories),
    COMPLETED("completed", "Completed", EchoIcons.Completed),
}

/**
 * Floating inset frosted-glass pill bar with a morphing spring capsule
 * that stretches and glides between the 4 top-level tabs.
 */
@Composable
fun GlassTabBar(
    selectedTab: EchoTab,
    onSelectTab: (EchoTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = EchoTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val reduceMotion = LocalReduceMotion.current
    val haptics = LocalHapticFeedback.current

    var previousIndex by remember { mutableIntStateOf(selectedIndex) }
    val stretchAnim = remember { Animatable(1f) }
    LaunchedEffect(selectedIndex) {
        val span = abs(selectedIndex - previousIndex)
        previousIndex = selectedIndex
        if (!reduceMotion && span > 0) {
            stretchAnim.snapTo(1f + (0.08f * span).coerceAtMost(0.18f))
            stretchAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
            )
        }
    }

    GlassCard(
        modifier = modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .height(64.dp),
        shape = EchoShapes.Pill,
        fillColor = EchoColors.SurfaceGlass,
        borderColor = EchoColors.BorderStrong,
        blurRadius = 28.dp,
        useLiveBlur = true,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(4.dp),
        ) {
            val tabWidth = maxWidth / tabs.size

            val capsuleOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = if (reduceMotion) Spring.StiffnessHigh else Spring.StiffnessMediumLow,
                ),
                label = "tabCapsuleOffset",
            )

            // Active morphing Liquid Glass capsule
            Box(
                modifier = Modifier
                    .offset(x = capsuleOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = stretchAnim.value
                    }
                    .clip(EchoShapes.Pill)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.24f),
                                Color.White.copy(alpha = 0.13f),
                                Color.White.copy(alpha = 0.08f),
                            ),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.36f),
                                Color.White.copy(alpha = 0.14f),
                                Color.White.copy(alpha = 0.06f),
                            ),
                        ),
                        shape = EchoShapes.Pill,
                    ),
            )

            Row(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) EchoColors.TextPrimary else EchoColors.TextSecondary,
                        label = "tabTint_${tab.name}",
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(EchoShapes.Pill)
                            .semantics { selected = isSelected }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    if (!isSelected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTab(tab)
                                    }
                                },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tablet adaptive frosted-glass NavigationRail.
 */
@Composable
fun GlassNavigationRail(
    selectedTab: EchoTab,
    onSelectTab: (EchoTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    GlassCard(
        modifier = modifier
            .width(88.dp)
            .padding(vertical = EchoSpacing.Md),
        shape = EchoShapes.Card,
        fillColor = EchoColors.SurfaceGlass,
        borderColor = EchoColors.BorderStrong,
        blurRadius = 26.dp,
        useLiveBlur = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = EchoSpacing.Md, horizontal = EchoSpacing.Xs),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
        ) {
            EchoTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val bg = if (isSelected) EchoColors.ActiveGlassCapsule else Color.Transparent
                val tint = if (isSelected) EchoColors.TextPrimary else EchoColors.TextSecondary

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .clip(EchoShapes.Chip)
                        .background(bg)
                        .then(
                            if (isSelected) Modifier.border(1.dp, EchoColors.BorderStrong, EchoShapes.Chip)
                            else Modifier,
                        )
                        .clickable(
                            role = Role.Tab,
                            onClick = {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab)
                                }
                            },
                        )
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                        color = tint,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
