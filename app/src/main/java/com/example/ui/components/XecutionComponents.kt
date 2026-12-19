package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.model.RiskLevel
import com.example.ui.theme.ExecutionBlue
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceLayer1
import com.example.ui.theme.SurfaceLayer2
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TitaniumGray

@Composable
fun XecutionMark(
    modifier: Modifier = Modifier,
    slashColor: Color = ExecutionBlue,
    wingColor: Color = PureWhite
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Left-top chevron tapering to sharp bottom-left point
        val leftWing = Path().apply {
            moveTo(w * 0.14f, h * 0.10f)
            lineTo(w * 0.36f, h * 0.10f)
            lineTo(w * 0.51f, h * 0.32f)
            lineTo(w * 0.08f, h * 0.90f)
            lineTo(w * 0.34f, h * 0.44f)
            close()
        }
        drawPath(path = leftWing, color = wingColor)

        // Signature Execution Blue diagonal slash sweeping bottom-left to top-right
        val blueSlash = Path().apply {
            moveTo(w * 0.21f, h * 0.92f)
            lineTo(w * 0.72f, h * 0.10f)
            lineTo(w * 0.94f, h * 0.10f)
            lineTo(w * 0.43f, h * 0.92f)
            close()
        }
        drawPath(path = blueSlash, color = slashColor)

        // Bottom-right geometric chevron wedge
        val rightWing = Path().apply {
            moveTo(w * 0.58f, h * 0.70f)
            lineTo(w * 0.69f, h * 0.52f)
            lineTo(w * 0.94f, h * 0.92f)
            lineTo(w * 0.72f, h * 0.92f)
            close()
        }
        drawPath(path = rightWing, color = wingColor)
    }
}

@Composable
fun XecutionTagline(
    stages: List<String> = listOf("PLAN", "BUILD", "EXECUTE"),
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        stages.forEachIndexed { idx, stage ->
            Text(
                text = stage,
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 2.4.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = TitaniumGray
            )
            if (idx < stages.lastIndex) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
    }
}

@Composable
fun XecutionBrandLockup(
    modifier: Modifier = Modifier,
    markSize: Dp = 28.dp,
    showTagline: Boolean = false,
    showDivider: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        XecutionMark(
            modifier = Modifier.size(width = markSize * 1.15f, height = markSize),
            slashColor = accentColor
        )
        if (showDivider) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(markSize * 0.95f)
                    .background(TitaniumGray.copy(alpha = 0.45f))
            )
        }
        Column {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = PureWhite, fontWeight = FontWeight.Bold)) {
                        append("XECUTION")
                    }
                    withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)) {
                        append(".ORG")
                    }
                },
                style = MaterialTheme.typography.titleMedium.copy(
                    letterSpacing = 1.4.sp
                ),
                maxLines = 1
            )
            if (showTagline) {
                Spacer(Modifier.height(2.dp))
                XecutionTagline(accentColor = accentColor)
            }
        }
    }
}

@Composable
fun DiagonalBrandBanner(
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = ObsidianBg,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                // Subtle Mediakit diagonal Execution Blue corner bars (top-left & bottom-right)
                val topLeftBar = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w * 0.14f, 0f)
                    lineTo(0f, h * 0.42f)
                    close()
                }
                drawPath(topLeftBar, color = accentColor.copy(alpha = 0.22f))

                val bottomRightBar = Path().apply {
                    moveTo(w, h)
                    lineTo(w * 0.78f, h)
                    lineTo(w, h * 0.32f)
                    close()
                }
                drawPath(bottomRightBar, color = accentColor.copy(alpha = 0.26f))

                val accentStripe = Path().apply {
                    moveTo(w * 0.71f, h)
                    lineTo(w * 0.75f, h)
                    lineTo(w, h * 0.20f)
                    lineTo(w, h * 0.08f)
                    close()
                }
                drawPath(accentStripe, color = accentColor.copy(alpha = 0.55f))
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
fun NeonCard(
    modifier: Modifier = Modifier,
    borderColor: Color = SurfaceBorder,
    backgroundColor: Color = SurfaceLayer1,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else modifier
    Card(
        modifier = cardModifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun PulseDot(
    color: Color,
    modifier: Modifier = Modifier,
    isActive: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha = if (isActive) {
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        )
    } else {
        null
    }
    Box(
        modifier = modifier
            .size(10.dp)
            .graphicsLayer {
                alpha = pulseAlpha?.value ?: 0.55f
            }
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun AsyncResourceImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholderColor: Color = SurfaceLayer1
) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = resId) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                BitmapFactory.decodeResource(context.resources, resId)?.asImageBitmap()
            }.getOrNull()
        }
    }
    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(placeholderColor))
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    showDot: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showDot) {
                PulseDot(color = color, modifier = Modifier.size(6.dp))
            }
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
fun RiskBadge(risk: RiskLevel, modifier: Modifier = Modifier) {
    val color = when (risk) {
        RiskLevel.LOW -> NeonEmerald
        RiskLevel.MEDIUM -> NeonAmber
        RiskLevel.HIGH -> NeonCrimson
    }
    StatusPill(label = risk.label, color = color, modifier = modifier)
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    sublabel: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    NeonCard(
        modifier = modifier,
        borderColor = accent.copy(alpha = 0.28f),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = sublabel,
            style = MaterialTheme.typography.bodySmall,
            color = accent.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String = "search_input"
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(placeholder, color = TextMuted) },
        leadingIcon = {
            Icon(Icons.Outlined.Search, contentDescription = "Search", tint = TextSecondary)
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Outlined.Close, contentDescription = "Clear search", tint = TextSecondary)
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SurfaceLayer2,
            unfocusedContainerColor = SurfaceLayer1,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = SurfaceBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
fun EmergencyStopBanner(
    isStopped: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isStopped) return
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = NeonCrimson.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = "Emergency stop active",
                tint = NeonCrimson,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "EMERGENCY STOP ENGAGED",
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonCrimson
                )
                Text(
                    text = "All automated executions are paused.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Button(
                onClick = { onToggle(false) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonEmerald,
                    contentColor = Color(0xFF060910)
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("resume_all_button")
            ) {
                Text("Resume", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun TelemetryLineChart(
    points: List<Float>,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val safePoints = if (points.size >= 2) points else listOf(0.4f, 0.5f, 0.65f, 0.58f, 0.8f, 0.72f, 0.9f)
    Canvas(modifier = modifier.fillMaxWidth().height(110.dp)) {
        val w = size.width
        val h = size.height
        val padTop = 10f
        val padBottom = 14f
        val usableH = (h - padTop - padBottom).coerceAtLeast(10f)
        val stepX = w / (safePoints.size - 1).coerceAtLeast(1)

        // Subtle horizontal grid lines
        for (i in 0..3) {
            val y = padTop + (usableH * i / 3f)
            drawLine(
                color = SurfaceBorder.copy(alpha = 0.7f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.5f
            )
        }

        val linePath = Path()
        val fillPath = Path()
        safePoints.forEachIndexed { idx, value ->
            val clamped = value.coerceIn(0f, 1f)
            val x = idx * stepX
            val y = padTop + usableH * (1f - clamped)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h - padBottom)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(w, h - padBottom)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(accent.copy(alpha = 0.34f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = accent,
            style = Stroke(width = 4.5f, cap = StrokeCap.Round)
        )

        safePoints.forEachIndexed { idx, value ->
            val clamped = value.coerceIn(0f, 1f)
            val x = idx * stepX
            val y = padTop + usableH * (1f - clamped)
            drawCircle(color = accent, radius = 5.5f, center = Offset(x, y))
            drawCircle(color = SurfaceLayer1, radius = 2.6f, center = Offset(x, y))
        }
    }
}

@Composable
fun DonutRingChart(
    segments: List<Pair<String, Float>>,
    colors: List<Color>,
    centerLabel: String,
    centerValue: String,
    modifier: Modifier = Modifier
) {
    val total = segments.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(1f)
    Box(modifier = modifier.size(124.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(124.dp)) {
            val stroke = 20f
            val inset = stroke / 2f + 4f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            var startAngle = -90f
            if (segments.all { it.second <= 0f }) {
                drawArc(
                    color = SurfaceBorder,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            } else {
                segments.forEachIndexed { idx, (_, value) ->
                    if (value > 0f) {
                        val sweep = (value / total) * 360f
                        drawArc(
                            color = colors.getOrElse(idx) { NeonViolet },
                            startAngle = startAngle,
                            sweepAngle = (sweep - 3f).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        startAngle += sweep
                    }
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerValue,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = centerLabel.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun XecutionEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAction,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(actionLabel)
            }
        }
    }
}

fun parseAccentColor(hex: String, fallback: Color): Color =
    try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
