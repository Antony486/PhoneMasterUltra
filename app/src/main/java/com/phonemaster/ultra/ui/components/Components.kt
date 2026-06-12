package com.phonemaster.ultra.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme

// ─── Top App Bar ──────────────────────────────────────────────────────────────
@Composable
fun PmTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = PhoneMasterTheme.colors
    Surface(color = colors.surface, shadowElevation = 0.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, "Back", tint = colors.textPrimary)
                }
            } else {
                Spacer(Modifier.width(16.dp))
            }
            Text(
                title,
                style = PhoneMasterTheme.typography.titleLarge,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Row(content = actions)
        }
    }
}

// ─── Card ─────────────────────────────────────────────────────────────────────
@Composable
fun PmCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PhoneMasterTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = if (onClick != null)
            modifier.clip(shape).clickable(onClick = onClick)
        else modifier,
        shape = shape,
        color = colors.surface,
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

// ─── Feature Card (Home Grid) ─────────────────────────────────────────────────
@Composable
fun FeatureCard(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    onClick: () -> Unit,
    badge: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = PhoneMasterTheme.colors
    Box(modifier = modifier
        .clip(RoundedCornerShape(16.dp))
        .background(colors.surface)
        .clickable(onClick = onClick)
        .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, null, tint = iconTint, modifier = Modifier.size(24.dp))
                }
                if (badge != null) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd),
                        shape = CircleShape,
                        color = colors.accentRed,
                    ) {
                        Text(
                            badge,
                            color = Color.White,
                            style = PhoneMasterTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                label,
                style = PhoneMasterTheme.typography.labelMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}

// ─── Circular Progress ────────────────────────────────────────────────────────
@Composable
fun CircularProgress(
    progress: Float,
    size: Dp = 120.dp,
    strokeWidth: Dp = 10.dp,
    color: Color,
    trackColor: Color = color.copy(alpha = 0.15f),
    label: String = "",
    value: String = "",
    modifier: Modifier = Modifier,
) {
    val colors = PhoneMasterTheme.colors
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(800, easing = EaseOutCubic),
        label = "progress"
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val r = (this.size.minDimension - stroke) / 2
            val center = Offset(this.size.width / 2, this.size.height / 2)
            drawCircle(color = trackColor, radius = r, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = PhoneMasterTheme.typography.headlineSmall, color = colors.textPrimary, fontWeight = FontWeight.Bold)
            if (label.isNotEmpty())
                Text(label, style = PhoneMasterTheme.typography.labelSmall, color = colors.textSecondary)
        }
    }
}

// ─── PIN Entry ────────────────────────────────────────────────────────────────
@Composable
fun PinPad(
    pin: String,
    maxLength: Int = 6,
    onDigit: (String) -> Unit,
    onDelete: () -> Unit,
    onSubmit: () -> Unit,
) {
    val colors = PhoneMasterTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Dot indicators
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(maxLength) { i ->
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(
                            if (i < pin.length) colors.primary else colors.surfaceVariant
                        )
                )
            }
        }
        Spacer(Modifier.height(32.dp))
        // Number grid
        val keys = listOf("1","2","3","4","5","6","7","8","9","*","0","⌫")
        LazyGrid(keys = keys, pin = pin, maxLength = maxLength,
            onDigit = onDigit, onDelete = onDelete, onSubmit = onSubmit)
    }
}

@Composable
private fun LazyGrid(
    keys: List<String>,
    pin: String,
    maxLength: Int,
    onDigit: (String) -> Unit,
    onDelete: () -> Unit,
    onSubmit: () -> Unit,
) {
    val colors = PhoneMasterTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        keys.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { key ->
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant)
                            .clickable {
                                when (key) {
                                    "⌫" -> onDelete()
                                    "*" -> { /* no-op */ }
                                    else -> if (pin.length < maxLength) {
                                        val newPin = pin + key
                                        onDigit(newPin)
                                        if (newPin.length == maxLength) onSubmit()
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            key,
                            style = PhoneMasterTheme.typography.headlineSmall,
                            color = if (key == "*") Color.Transparent else colors.textPrimary,
                        )
                    }
                }
            }
        }
    }
}

// ─── Gradient Background ──────────────────────────────────────────────────────
@Composable
fun GradientBox(
    modifier: Modifier = Modifier,
    colors: List<Color>,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.background(
            brush = Brush.verticalGradient(colors)
        ),
        content = content,
    )
}

// ─── Section Header ───────────────────────────────────────────────────────────
@Composable
fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    val colors = PhoneMasterTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = PhoneMasterTheme.typography.titleMedium, color = colors.textPrimary)
        if (action != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(action, style = PhoneMasterTheme.typography.labelMedium, color = colors.primary)
            }
        }
    }
}

// ─── Loading Screen ───────────────────────────────────────────────────────────
@Composable
fun LoadingScreen(message: String = "Loading…") {
    val colors = PhoneMasterTheme.colors
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = colors.primary)
            Spacer(Modifier.height(16.dp))
            Text(message, color = colors.textSecondary, style = PhoneMasterTheme.typography.bodyMedium)
        }
    }
}

// ─── Empty State ──────────────────────────────────────────────────────────────
@Composable
fun EmptyState(icon: ImageVector, title: String, subtitle: String = "") {
    val colors = PhoneMasterTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = colors.textHint, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(16.dp))
        Text(title, style = PhoneMasterTheme.typography.titleMedium, color = colors.textSecondary, textAlign = TextAlign.Center)
        if (subtitle.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = PhoneMasterTheme.typography.bodySmall, color = colors.textHint, textAlign = TextAlign.Center)
        }
    }
}

// ─── Risk Badge ───────────────────────────────────────────────────────────────
@Composable
fun RiskBadge(level: com.phonemaster.ultra.core.domain.model.RiskLevel) {
    val colors = PhoneMasterTheme.colors
    val (bg, label) = when (level) {
        com.phonemaster.ultra.core.domain.model.RiskLevel.CRITICAL -> colors.accentRed to "Critical"
        com.phonemaster.ultra.core.domain.model.RiskLevel.HIGH     -> colors.accentOrange to "High"
        com.phonemaster.ultra.core.domain.model.RiskLevel.MEDIUM   -> colors.accentYellow to "Medium"
        com.phonemaster.ultra.core.domain.model.RiskLevel.LOW      -> colors.accent to "Low"
        com.phonemaster.ultra.core.domain.model.RiskLevel.SAFE     -> colors.accentGreen to "Safe"
    }
    Surface(shape = RoundedCornerShape(4.dp), color = bg.copy(alpha = 0.2f)) {
        Text(
            label,
            style = PhoneMasterTheme.typography.labelSmall,
            color = bg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}
