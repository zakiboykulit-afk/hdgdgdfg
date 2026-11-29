package com.example.ui.components

import android.graphics.Rect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    label: String,
    iconBitmap: ImageBitmap?,
    showLabel: Boolean,
    onWallpaper: Boolean,
    iconSize: Dp = 50.dp,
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
    val showIconBackground = appBackgroundEnabled && iconBackground != null
    val tileShape = remember { RoundedCornerShape(14.dp) }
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
    val bgBrush = remember(iconBackground, clampedBgAlpha, showIconBackground) {
        if (showIconBackground && iconBackground != null) {
            iconBackground.toBrush(alpha = clampedBgAlpha)
        } else {
            null
        }
    }

    // Label stays OUTSIDE the background on the wallpaper / drawer surface
    val baseLabelStyle = MaterialTheme.typography.labelSmall
    val baseTitleStyle = MaterialTheme.typography.titleMedium
    val wallpaperLabelStyle = remember(baseLabelStyle, onWallpaper) {
        baseLabelStyle.copy(
            fontSize = 11.5.sp,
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
            .clip(if (isExpanded) activeBgShape else tileShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = { onClick(iconBoundsHolder.rect) },
                onLongClick = onLongClick
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .padding(horizontal = if (spanX > 1) 0.dp else 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = boxWidth, height = boxHeight)
                .then(
                    if (bgBrush != null) {
                        Modifier
                            .clip(activeBgShape)
                            .background(bgBrush, activeBgShape)
                    } else {
                        Modifier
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
                spanX >= 2 && spanY >= 2 -> (iconSize * 1.45f).coerceAtMost(minSide * 0.72f)
                else -> min(iconSize, minSide)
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
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = wallpaperLabelStyle,
                color = if (onWallpaper) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private class IconBoundsRef(var rect: Rect? = null)
