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
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.CredentialCategory
import com.example.security.ClipboardCountdownState
import com.example.ui.theme.CyberDeepBlue
import com.example.ui.theme.CyberSkyBlue
import com.example.ui.theme.CyberSkyBlueSoft
import com.example.ui.theme.GlacierWhite
import com.example.ui.theme.GlassBorderWhite
import com.example.ui.theme.IceMistSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SecurityCritical
import com.example.ui.theme.SecuritySafe
import com.example.ui.theme.SecurityWarning

/**
 * Clean White (#F7FAFF) + Soft Light Blue (#EAF3FF) Canvas.
 * Keeps the entire app predominantly white with subtle sky-blue depth so frosted glass cards pop crisply.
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
                Brush.verticalGradient(
                    colors = listOf(
                        GlacierWhite,
                        Color(0xFFF3F8FF),
                        IceMistSurface
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle top-right electric sky ambient wash
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        cs.primary.copy(alpha = 0.11f),
                        CyberSkyBlueSoft.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.90f, size.height * 0.08f),
                    radius = size.width * 0.72f
                ),
                center = Offset(size.width * 0.90f, size.height * 0.08f),
                radius = size.width * 0.72f
            )
            // Soft mid-left light-blue glass refraction pool
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CyberSkyBlueSoft.copy(alpha = 0.13f),
                        IceMistSurface.copy(alpha = 0.25f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.10f, size.height * 0.56f),
                    radius = size.width * 0.74f
                ),
                center = Offset(size.width * 0.10f, size.height * 0.56f),
                radius = size.width * 0.74f
            )
        }
        content()
    }
}

/**
 * Blue-gradient CYBERVAULT shield emblem with minimalist lock icon inside.
 */
@Composable
fun CyberShieldLogo(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = (size.value * 0.22f).dp,
                shape = RoundedCornerShape(size * 0.28f),
                ambientColor = CyberSkyBlue.copy(alpha = 0.24f),
                spotColor = CyberDeepBlue.copy(alpha = 0.28f)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val shieldPath = Path().apply {
                moveTo(w * 0.50f, h * 0.04f)
                lineTo(w * 0.90f, h * 0.19f)
                lineTo(w * 0.90f, h * 0.52f)
                cubicTo(w * 0.90f, h * 0.77f, w * 0.72f, h * 0.91f, w * 0.50f, h * 0.97f)
                cubicTo(w * 0.28f, h * 0.91f, w * 0.10f, h * 0.77f, w * 0.10f, h * 0.52f)
                lineTo(w * 0.10f, h * 0.19f)
                close()
            }
            drawPath(
                path = shieldPath,
                brush = Brush.linearGradient(
                    colors = listOf(CyberSkyBlueSoft, CyberSkyBlue, CyberDeepBlue),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )
            drawPath(
                path = shieldPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.18f))
                ),
                style = Stroke(width = (w * 0.035f).coerceAtLeast(1.5f))
            )
        }
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = "CyberVault shield lock logo",
            tint = Color.White,
            modifier = Modifier.size(size * 0.44f)
        )
    }
}

/**
 * Premium Frosted White Glassmorphism Card:
 * - Translucent white glass surface rgba(255,255,255,0.65–0.78)
 * - Thin white glass border rgba(255,255,255,0.85) + subtle blue refraction
 * - Soft blue-tinted shadow rgba(40,100,180,0.10)
 * - Top specular glass sheen
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentBorder: Boolean = false,
    borderColor: Color? = null,
    contentPadding: Dp = 18.dp,
    cornerRadius: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(cornerRadius)

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            GlassBorderWhite,
            borderColor ?: if (accentBorder) cs.primary.copy(alpha = 0.34f) else Color(0xFFBBDDFD).copy(alpha = 0.70f),
            GlassBorderWhite
        ),
        start = Offset.Zero,
        end = Offset(640f, 640f)
    )

    val glassSurfaceFill = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.78f),
            Color(0xFFF3F9FF).copy(alpha = 0.65f),
            Color.White.copy(alpha = 0.72f)
        )
    )

    Surface(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = Color(0xFF2864B4).copy(alpha = 0.12f),
                spotColor = Color(0xFF2864B4).copy(alpha = 0.14f)
            )
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.25.dp, borderBrush)
    ) {
        Column(
            modifier = Modifier
                .background(glassSurfaceFill)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.46f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.25f
                        ),
                        size = Size(size.width, size.height * 0.25f)
                    )
                }
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun glassTextFieldColors(): TextFieldColors {
    val cs = MaterialTheme.colorScheme
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.White.copy(alpha = 0.86f),
        unfocusedContainerColor = Color.White.copy(alpha = 0.68f),
        focusedBorderColor = cs.primary,
        unfocusedBorderColor = Color(0xFFCCE0FA),
        focusedLabelColor = cs.primary,
        unfocusedLabelColor = cs.onSurfaceVariant,
        cursorColor = cs.primary
    )
}

@Composable
fun AnimatedSecurityScoreRing(
    score: Int,
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
    strokeWidth: Dp = 10.dp
) {
    val animatedSweep by animateFloatAsState(
        targetValue = (score.coerceIn(0, 100) / 100f) * 360f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "score_ring_sweep"
    )

    val cs = MaterialTheme.colorScheme
    val accentColor = when {
        score >= 85 -> cs.primary
        score >= 60 -> SecurityWarning
        else -> SecurityCritical
    }
    val statusLabel = when {
        score >= 90 -> "Excellent"
        score >= 75 -> "Strong"
        score >= 55 -> "Fair"
        else -> "At Risk"
    }
    val trackColor = cs.primary.copy(alpha = 0.12f)

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.74f),
        border = BorderStroke(1.2.dp, GlassBorderWhite)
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
                    color = accentColor.copy(alpha = 0.16f),
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx + 5f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        0f to CyberSkyBlueSoft,
                        0.5f to accentColor,
                        1f to CyberDeepBlue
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
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$score",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onBackground
                        )
                    )
                    Text(
                        text = "/100",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            color = cs.onSurfaceVariant
                        ),
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }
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
    size: Dp = 44.dp,
    customCategory: String = ""
) {
    val isCustom = customCategory.isNotBlank()
    val tint = if (isCustom) CyberSkyBlue else categoryAccentColor(category)
    Surface(
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, GlassBorderWhite)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (isCustom) Icons.Filled.Label else categoryIcon(category),
                contentDescription = customCategory.ifBlank { category.displayName },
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
    CredentialCategory.WEBSITE -> Color(0xFF1677FF)
    CredentialCategory.EMAIL -> Color(0xFF0284C7)
    CredentialCategory.SOCIAL -> Color(0xFF4F46E5)
    CredentialCategory.BANKING -> Color(0xFF0756C9)
    CredentialCategory.WIFI -> Color(0xFF0EA5E9)
    CredentialCategory.SSH -> Color(0xFF1D4ED8)
    CredentialCategory.VPN -> Color(0xFF0369A1)
    CredentialCategory.API_KEY -> Color(0xFF6366F1)
    CredentialCategory.DATABASE -> Color(0xFF0284C7)
    CredentialCategory.SERVER -> Color(0xFF2563EB)
    CredentialCategory.SECURE_NOTE -> Color(0xFFF5A623)
    CredentialCategory.CARD -> Color(0xFF1677FF)
    CredentialCategory.IDENTITY -> Color(0xFF0EA5E9)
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
        color = color.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                color = color,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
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
                .background(IceMistSurface)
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
                .shadow(6.dp, RoundedCornerShape(18.dp), ambientColor = CyberSkyBlue.copy(alpha = 0.14f))
                .testTag("clipboard_autoclear_banner"),
            shape = RoundedCornerShape(18.dp),
            color = Color.White.copy(alpha = 0.90f),
            border = BorderStroke(1.2.dp, CyberSkyBlue.copy(alpha = 0.30f))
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
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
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
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CyberShieldLogo(size = 38.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = "CYBERVAULT",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = cs.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun MeetPatelCreditFooter(
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.20f))
        ) {
            Text(
                text = "R&D by Meet Patel",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.4.sp
                ),
                color = cs.primary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
    }
}
