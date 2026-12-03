package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.CredentialCategory
import com.example.security.ClipboardCountdownState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SecurityCritical
import com.example.ui.theme.SecuritySafe
import com.example.ui.theme.SecurityWarning

/**
 * Rich iPhone Liquid Glass atmospheric white & sky-blue canvas.
 * Layered translucent light-blue orbs let every frosted glass card visibly refract soft color beneath it.
 */
@Composable
fun CyberGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFE3F2FF),
                        Color(0xFFF6FAFF),
                        Color(0xFFE8F4FF),
                        Color(0xFFF9FCFF)
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Luminous top-right sky blue liquid orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        cs.primary.copy(alpha = 0.24f),
                        Color(0xFF7DD3FC).copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.10f),
                    radius = size.width * 0.78f
                ),
                center = Offset(size.width * 0.88f, size.height * 0.10f),
                radius = size.width * 0.78f
            )
            // Soft cyan-ice center-left refraction orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF60C5FF).copy(alpha = 0.22f),
                        Color(0xFFBAE6FD).copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.10f, size.height * 0.44f),
                    radius = size.width * 0.72f
                ),
                center = Offset(size.width * 0.10f, size.height * 0.44f),
                radius = size.width * 0.72f
            )
            // Gentle lower-right sapphire mist orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        cs.primary.copy(alpha = 0.18f),
                        Color(0xFF93C5FD).copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.82f, size.height * 0.84f),
                    radius = size.width * 0.70f
                ),
                center = Offset(size.width * 0.82f, size.height * 0.84f),
                radius = size.width * 0.70f
            )
            // Subtle glossy diagonal glass refraction ribbon
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.55f),
                        Color.Transparent
                    )
                ),
                start = Offset(0f, size.height * 0.28f),
                end = Offset(size.width, size.height * 0.12f),
                strokeWidth = 2.dp.toPx()
            )
        }
        content()
    }
}

/**
 * Enhanced iPhone Liquid Glass card:
 * - Translucent frosted white glass letting ambient sky-blue orbs glow softly through
 * - Specular top-edge glossy sheen + crisp white-to-ice-blue refractive border
 * - Soft diffused sky-blue elevation shadow
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentBorder: Boolean = false,
    borderColor: Color? = null,
    contentPadding: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.98f),
            borderColor ?: if (accentBorder) cs.primary.copy(alpha = 0.36f) else Color(0xFFBBDDFD).copy(alpha = 0.72f),
            Color.White.copy(alpha = 0.75f)
        ),
        start = Offset.Zero,
        end = Offset(600f, 600f)
    )

    val glassSurfaceFill = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.78f),
            Color(0xFFF2F8FF).copy(alpha = 0.62f),
            Color.White.copy(alpha = 0.70f)
        )
    )

    Surface(
        modifier = modifier
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = cs.primary.copy(alpha = 0.14f),
                spotColor = cs.primary.copy(alpha = 0.18f)
            )
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.35.dp, borderBrush)
    ) {
        Column(
            modifier = Modifier
                .background(glassSurfaceFill)
                .drawWithContent {
                    drawContent()
                    // Delicate top glass specular sheen
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.45f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.24f
                        ),
                        size = Size(size.width, size.height * 0.24f)
                    )
                }
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Frosted glass TextField colors for seamless iPhone-like translucent inputs.
 */
@Composable
fun glassTextFieldColors(): TextFieldColors {
    val cs = MaterialTheme.colorScheme
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.White.copy(alpha = 0.80f),
        unfocusedContainerColor = Color.White.copy(alpha = 0.62f),
        focusedBorderColor = cs.primary.copy(alpha = 0.75f),
        unfocusedBorderColor = Color.White.copy(alpha = 0.92f),
        focusedLabelColor = cs.primary,
        unfocusedLabelColor = cs.onSurfaceVariant,
        cursorColor = cs.primary
    )
}

@Composable
fun AnimatedSecurityScoreRing(
    score: Int,
    modifier: Modifier = Modifier,
    size: Dp = 134.dp,
    strokeWidth: Dp = 10.dp
) {
    val animatedSweep by animateFloatAsState(
        targetValue = (score.coerceIn(0, 100) / 100f) * 360f,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "score_ring_sweep"
    )

    val cs = MaterialTheme.colorScheme
    val accentColor = when {
        score >= 80 -> cs.primary
        score >= 55 -> SecurityWarning
        else -> SecurityCritical
    }
    val statusLabel = when {
        score >= 85 -> "Protected"
        score >= 70 -> "Strong"
        score >= 50 -> "Review"
        else -> "Weak"
    }
    val trackColor = cs.primary.copy(alpha = 0.14f)

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.66f),
        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.95f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(size)) {
                val strokePx = strokeWidth.toPx()
                val inset = strokePx / 2f + 8f
                val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
                val topLeft = Offset(inset, inset)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor.copy(alpha = 0.18f),
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx + 6f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        0f to accentColor.copy(alpha = 0.65f),
                        0.5f to accentColor,
                        1f to accentColor
                    ),
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$score",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 32.sp,
                        color = cs.onBackground
                    )
                )
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
    }
}

@Composable
fun CategoryBadge(
    category: CredentialCategory,
    size: Dp = 44.dp
) {
    val tint = categoryAccentColor(category)
    Surface(
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.92f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = category.displayName,
                tint = tint,
                modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}

fun categoryIcon(category: CredentialCategory): ImageVector = when (category) {
    CredentialCategory.WEBSITE -> Icons.Filled.Language
    CredentialCategory.EMAIL -> Icons.Filled.Email
    CredentialCategory.SOCIAL -> Icons.Filled.People
    CredentialCategory.BANKING -> Icons.Filled.AccountBalance
    CredentialCategory.WIFI -> Icons.Filled.Wifi
    CredentialCategory.SSH -> Icons.Filled.Terminal
    CredentialCategory.VPN -> Icons.Filled.VpnLock
    CredentialCategory.API_KEY -> Icons.Filled.Key
    CredentialCategory.DATABASE -> Icons.Filled.Storage
    CredentialCategory.SERVER -> Icons.Filled.Dns
    CredentialCategory.SECURE_NOTE -> Icons.Filled.Description
    CredentialCategory.CARD -> Icons.Filled.CreditCard
    CredentialCategory.IDENTITY -> Icons.Filled.Badge
}

fun categoryAccentColor(category: CredentialCategory): Color = when (category) {
    CredentialCategory.WEBSITE -> Color(0xFF0A84FF)
    CredentialCategory.EMAIL -> Color(0xFF0284C7)
    CredentialCategory.SOCIAL -> Color(0xFF4F46E5)
    CredentialCategory.BANKING -> Color(0xFF0D9F6E)
    CredentialCategory.WIFI -> Color(0xFF0891B2)
    CredentialCategory.SSH -> Color(0xFF2563EB)
    CredentialCategory.VPN -> Color(0xFF0369A1)
    CredentialCategory.API_KEY -> Color(0xFF6366F1)
    CredentialCategory.DATABASE -> Color(0xFF0EA5E9)
    CredentialCategory.SERVER -> Color(0xFF1D4ED8)
    CredentialCategory.SECURE_NOTE -> Color(0xFFD97706)
    CredentialCategory.CARD -> Color(0xFF3B82F6)
    CredentialCategory.IDENTITY -> Color(0xFF0284C7)
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.28f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                color = color,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.3.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun StrengthProgressBar(
    score: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    val barColor = when {
        score >= 80 -> SecuritySafe
        score >= 55 -> SecurityWarning
        else -> SecurityCritical
    }
    val fraction by animateFloatAsState(
        targetValue = (score.coerceIn(0, 100) / 100f),
        animationSpec = tween(350),
        label = "strength_bar"
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = barColor
            )
            Text(
                text = "$score%",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.75f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}

@Composable
fun ClipboardAutoClearBanner(
    state: ClipboardCountdownState,
    onClearNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = state.active,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .shadow(6.dp, RoundedCornerShape(18.dp), ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                .testTag("clipboard_autoclear_banner"),
            shape = RoundedCornerShape(18.dp),
            color = Color.White.copy(alpha = 0.84f),
            border = BorderStroke(1.2.dp, Color.White)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${state.label} copied",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Auto-clearing in ${state.remainingSeconds}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onClearNow,
                    modifier = Modifier.testTag("clipboard_wipe_now_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Clear clipboard immediately",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun CyberLogoHeader(
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .size(38.dp)
                .shadow(6.dp, RoundedCornerShape(12.dp), ambientColor = cs.primary.copy(alpha = 0.22f)),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFEAF4FF),
            border = BorderStroke(1.3.dp, Color.White)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_cybervault_ice_emblem_1796280699437),
                contentDescription = "CyberVault shield logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "CyberVault",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            ),
            color = cs.onBackground
        )
    }
}
