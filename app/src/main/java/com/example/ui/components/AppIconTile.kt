package com.example.ui.components

import android.graphics.Rect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.data.system.IconBackgroundStyle
import kotlin.math.roundToInt

val LocalIconLabelSizeSp = compositionLocalOf { 11.5f }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    label: String,
    iconBitmap: ImageBitmap?,
    showLabel: Boolean,
    onWallpaper: Boolean,
    iconSize: Dp = 50.dp,
    labelSizeSp: Float = LocalIconLabelSizeSp.current,
    iconShape: Shape? = null,
    iconShapePercent: Int? = null,
    iconBackground: IconBackgroundStyle? = null,
    appBackgroundEnabled: Boolean = false,
    appBackgroundOpacity: Float = 1.0f,
    spanX: Int = 1,
    spanY: Int = 1,
    cellWidth: Dp = 0.dp,
    cellHeight: Dp = 0.dp,
    testTag: String = "app_tile",
    onBoundsChanged: ((Rect) -> Unit)? = null,
    onClick: (Rect?) -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.91f else 1f,
        animationSpec = spring(stiffness = 850f, dampingRatio = 0.72f),
        label = "iconPressScale"
    )
    val iconBoundsHolder = remember { IconBoundsRef() }

    val isExpanded = spanX > 1 || spanY > 1
    val showIconBackground = (appBackgroundEnabled || isExpanded) && iconBackground != null
    val cornerPct = (iconShapePercent ?: iconBackground?.suggestedCornerPercent ?: 28).coerceIn(0, 50)
    val consistentCornerDp = iconSize * (cornerPct / 100f)
    val activeBgShape = remember(isExpanded, iconShape, consistentCornerDp) {
        if (!isExpanded && iconShape != null) {
            iconShape
        } else {
            RoundedCornerShape(consistentCornerDp)
        }
    }

    val boxWidth = if (spanX > 1) {
        if (cellWidth > 0.dp) (cellWidth * (spanX - 1)) + iconSize else iconSize * spanX
    } else {
        iconSize
    }
    val boxHeight = if (spanY > 1) {
        if (cellHeight > 0.dp) (cellHeight * (spanY - 1)) + iconSize else iconSize * spanY
    } else {
        iconSize
    }

    val clampedBgAlpha = appBackgroundOpacity.coerceIn(0.20f, 1.0f)
    val bgBrush = remember(iconBackground, clampedBgAlpha, appBackgroundEnabled, showIconBackground) {
        if (appBackgroundEnabled && showIconBackground && iconBackground != null) {
            iconBackground.toBrush(alpha = clampedBgAlpha)
        } else {
            null
        }
    }
    val expandedDominantColor = remember(iconBackground) {
        iconBackground?.let { Color(it.dominantArgb) }
    }
    val expandedVibrantColor = remember(iconBackground) {
        iconBackground?.let { Color(it.vibrantArgb) }
    }

    // Label stays OUTSIDE the background on the wallpaper / drawer surface
    val clampedLabelSizeSp = labelSizeSp.coerceIn(8f, 18f)
    val baseLabelStyle = MaterialTheme.typography.labelSmall
    val baseTitleStyle = MaterialTheme.typography.titleMedium
    val wallpaperLabelStyle = remember(baseLabelStyle, onWallpaper, clampedLabelSizeSp) {
        baseLabelStyle.copy(
            fontSize = clampedLabelSizeSp.sp,
            lineHeight = (clampedLabelSizeSp * 1.28f).sp,
            fontWeight = if (onWallpaper) FontWeight.Medium else FontWeight.Normal,
            shadow = if (onWallpaper) {
                Shadow(
                    color = Color.Black.copy(alpha = 0.78f),
                    offset = Offset(0f, 1.5f),
                    blurRadius = 4f
                )
            } else {
                null
            }
        )
    }

    Column(
        modifier = modifier
            .testTag(testTag)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false),
                onClick = { onClick(iconBoundsHolder.rect) },
                onLongClick = onLongClick
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .padding(
                start = if (spanX > 1) 0.dp else 4.dp,
                end = if (spanX > 1) 0.dp else 4.dp,
                top = 2.dp,
                bottom = if (showLabel) 6.dp else 4.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = boxWidth, height = boxHeight)
                .then(
                    if (showIconBackground || isExpanded) {
                        val isLightSurface = iconBackground?.isLightSurface == true
                        val fallbackTint = MaterialTheme.colorScheme.primary
                        val domColor = expandedDominantColor ?: fallbackTint
                        val vibColor = expandedVibrantColor ?: domColor
                        Modifier
                            .clip(activeBgShape)
                            .then(
                                if (bgBrush != null) Modifier.background(bgBrush, activeBgShape)
                                else Modifier
                            )
                            .then(
                                if (isExpanded) {
                                    Modifier
                                        .drawBehind {
                                            val center = Offset(size.width * 0.5f, size.height * 0.5f)
                                            val radius = maxOf(size.width, size.height) * 0.64f
                                            if (bgBrush == null) {
                                                drawRect(
                                                    brush = Brush.radialGradient(
                                                        colors = listOf(
                                                            domColor.copy(alpha = 0.34f),
                                                            domColor.copy(alpha = 0.16f),
                                                            domColor.copy(alpha = 0.08f)
                                                        ),
                                                        center = center,
                                                        radius = radius
                                                    )
                                                )
                                            }
                                            drawRect(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        vibColor.copy(alpha = 0.28f * clampedBgAlpha),
                                                        domColor.copy(alpha = 0.14f * clampedBgAlpha),
                                                        Color.Transparent
                                                    ),
                                                    center = center,
                                                    radius = radius
                                                )
                                            )
                                            drawRect(
                                                brush = Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.White.copy(alpha = if (isLightSurface) 0.22f else 0.14f),
                                                        Color.Transparent
                                                    )
                                                )
                                            )
                                        }
                                        .border(
                                            width = 0.75.dp,
                                            color = Color.White.copy(alpha = if (isLightSurface) 0.36f else 0.20f),
                                            shape = activeBgShape
                                        )
                                } else {
                                    Modifier
                                }
                            )
                    } else {
                        Modifier
                    }
                )
                .then(
                    when {
                        spanX > 1 && spanY == 1 -> Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        spanY > 1 && spanX == 1 -> Modifier.padding(horizontal = 5.dp, vertical = 8.dp)
                        isExpanded -> Modifier.padding(8.dp)
                        else -> Modifier
                    }
                )
                .onGloballyPositioned { coords ->
                    val b = coords.boundsInWindow()
                    val left = b.left.roundToInt()
                    val top = b.top.roundToInt()
                    val right = b.right.roundToInt()
                    val bottom = b.bottom.roundToInt()
                    val prev = iconBoundsHolder.rect
                    val isPressScaled = isPressed || scale < 0.985f
                    if (prev != null && isPressScaled) return@onGloballyPositioned
                    if (prev == null || prev.left != left || prev.top != top || prev.right != right || prev.bottom != bottom) {
                        val rect = Rect(left, top, right, bottom)
                        iconBoundsHolder.rect = rect
                        if (rect.width() > 0 && rect.height() > 0) {
                            onBoundsChanged?.invoke(rect)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val minSide = min(boxWidth, boxHeight)
            val innerIconSize = when {
                !isExpanded -> iconSize
                spanX >= 2 && spanY >= 2 -> (iconSize * 1.38f).coerceAtMost(minSide * 0.72f)
                spanX > 1 && spanY == 1 -> min(iconSize * 0.84f, minSide * 0.78f)
                else -> min(iconSize * 0.86f, minSide * 0.80f)
            }
            val innerShapeModifier = if (iconShape != null) Modifier.clip(iconShape) else Modifier

            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = label,
                    modifier = Modifier
                        .size(innerIconSize)
                        .then(innerShapeModifier),
                    contentScale = ContentScale.Fit
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(innerIconSize)
                        .clip(iconShape ?: activeBgShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label.firstOrNull()?.uppercase() ?: "?",
                        style = baseTitleStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(if (isExpanded) 4.dp else 3.dp))
            Text(
                text = label,
                style = wallpaperLabelStyle,
                color = if (onWallpaper) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 1.dp)
            )
        }
    }
}

private class IconBoundsRef(var rect: Rect? = null)
