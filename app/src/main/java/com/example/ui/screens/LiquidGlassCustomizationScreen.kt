package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalLiquidGlassBackdrop
import com.example.ui.components.rememberDeviceTiltState
import com.example.ui.components.rememberRecordedLiquidGlassBackdrop
import com.example.ui.customization.LiquidGlassConfig
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiquidGlassCustomizationScreen(
    config: LiquidGlassConfig,
    onUpdateConfig: (LiquidGlassConfig) -> Unit,
    onNavigateBack: () -> Unit
) {
    BackHandler { onNavigateBack() }
    val tiltState = rememberDeviceTiltState()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("liquid_glass_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Liquid Glass",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "HyperOS-inspired live refraction & frosted optics",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("liquid_glass_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back_cd)
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = { onUpdateConfig(LiquidGlassConfig.DEFAULT) },
                        modifier = Modifier.testTag("liquid_glass_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Live Preview Card with high-contrast curved backdrop + floating pill with □ ○ △
                LiquidGlassLivePreviewCard(
                    liquidGlass = config,
                    tiltProvider = { tiltState.value }
                )

                // Two-Tab Segmented Switcher: Easy vs Advanced
                val tabs = listOf(false to "Easy", true to "Advanced")
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("liquid_glass_mode_switcher")
                ) {
                    tabs.forEachIndexed { index, (isAdv, label) ->
                        SegmentedButton(
                            selected = config.isAdvancedMode == isAdv,
                            onClick = { onUpdateConfig(config.copy(isAdvancedMode = isAdv)) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = tabs.size
                            ),
                            modifier = Modifier.testTag(
                                if (isAdv) "liquid_glass_tab_advanced" else "liquid_glass_tab_easy"
                            )
                        ) {
                            Text(
                                text = label,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (!config.isAdvancedMode) {
                    // Easy Mode
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            LiquidGlassSliderContent(
                                title = "Transparency",
                                subtitle = "See-through glass clarity behind dock, folders & lock widgets",
                                value = config.easyTransparency,
                                sliderTestTag = "liquid_glass_easy_transparency",
                                onValueChange = { onUpdateConfig(config.copy(easyTransparency = it)) }
                            )

                            LiquidGlassSliderContent(
                                title = "Blur",
                                subtitle = "Frosted backdrop softness keeping text crisp at 60 FPS",
                                value = config.easyBlur,
                                sliderTestTag = "liquid_glass_easy_blur",
                                onValueChange = { onUpdateConfig(config.copy(easyBlur = it)) }
                            )

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Enable Depth",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Turn curved lens distortion & chromatic aberration on or off",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Switch(
                                        checked = config.enableDepth,
                                        onCheckedChange = { enabled ->
                                            onUpdateConfig(config.copy(enableDepth = enabled))
                                        },
                                        modifier = Modifier.testTag("liquid_glass_enable_depth_switch")
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Advanced Mode: 6 Granular Sliders in rounded cards with right-aligned live % readouts
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LiquidGlassAdvancedCard(
                            title = "Refraction",
                            subtitle = "Edge UV lens bending strength inside AGSL RuntimeShader",
                            value = config.refraction,
                            testTag = "liquid_glass_adv_refraction",
                            onValueChange = { onUpdateConfig(config.copy(refraction = it)) }
                        )
                        LiquidGlassAdvancedCard(
                            title = "Blur",
                            subtitle = "Frosted backdrop blur radius across glass containers",
                            value = config.blur,
                            testTag = "liquid_glass_adv_blur",
                            onValueChange = { onUpdateConfig(config.copy(blur = it)) }
                        )
                        LiquidGlassAdvancedCard(
                            title = "Highlight",
                            subtitle = "Specular rim-light border intensity and diagonal gloss",
                            value = config.highlight,
                            testTag = "liquid_glass_adv_highlight",
                            onValueChange = { onUpdateConfig(config.copy(highlight = it)) }
                        )
                        LiquidGlassAdvancedCard(
                            title = "Refraction Height",
                            subtitle = "How thick the curved refractive bevel reaches inward from edge",
                            value = config.refractionHeight,
                            testTag = "liquid_glass_adv_refraction_height",
                            onValueChange = { onUpdateConfig(config.copy(refractionHeight = it)) }
                        )
                        LiquidGlassAdvancedCard(
                            title = "Vibrancy",
                            subtitle = "Background color saturation boost behind the frosted glass",
                            value = config.vibrancy,
                            testTag = "liquid_glass_adv_vibrancy",
                            onValueChange = { onUpdateConfig(config.copy(vibrancy = it)) }
                        )
                        LiquidGlassAdvancedCard(
                            title = "Depth",
                            subtitle = "3D parallax inner shadow, RGB chromatic split & elevation contrast",
                            value = config.depth,
                            testTag = "liquid_glass_adv_depth",
                            onValueChange = { onUpdateConfig(config.copy(depth = it)) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun LiquidGlassLivePreviewCard(
    liquidGlass: LiquidGlassConfig,
    tiltProvider: () -> Offset
) {
    val resolved = liquidGlass.resolveEffective()
    val (backdropState, backdropModifier) = rememberRecordedLiquidGlassBackdrop(enabled = true)
    CompositionLocalProvider(LocalLiquidGlassBackdrop provides backdropState) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(28.dp))
            .testTag("liquid_glass_live_preview"),
        contentAlignment = Alignment.Center
    ) {
        // High-contrast curved ribbon background recorded for real live glass blur & refraction
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(backdropModifier)
        ) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0A0E17),
                        Color(0xFF14223B),
                        Color(0xFF080A10)
                    )
                )
            )
            // High-contrast flowing diagonal wave bands
            val upperWave = Path().apply {
                moveTo(-size.width * 0.1f, size.height * 0.72f)
                cubicTo(
                    size.width * 0.22f, size.height * 0.10f,
                    size.width * 0.56f, size.height * 0.96f,
                    size.width * 1.1f, size.height * 0.20f
                )
                lineTo(size.width * 1.1f, size.height * 0.52f)
                cubicTo(
                    size.width * 0.62f, size.height * 1.08f,
                    size.width * 0.25f, size.height * 0.36f,
                    -size.width * 0.1f, size.height * 0.98f
                )
                close()
            }
            drawPath(
                path = upperWave,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF00F0FF),
                        Color(0xFF5B6BFF),
                        Color(0xFFFF4DA6),
                        Color(0xFFFFB84D)
                    )
                )
            )

            // Crisp curved contrast ribbon on top so edge bending and blur are unmistakable
            val ribbonStroke = Path().apply {
                moveTo(0f, size.height * 0.26f)
                cubicTo(
                    size.width * 0.34f, size.height * 0.68f,
                    size.width * 0.68f, size.height * 0.08f,
                    size.width, size.height * 0.64f
                )
            }
            drawPath(
                path = ribbonStroke,
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF39FFCA), Color(0xFFFFFFFF), Color(0xFFFF6FE5))
                ),
                style = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round)
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF5E7E).copy(alpha = 0.88f), Color.Transparent),
                    center = Offset(size.width * 0.24f, size.height * 0.28f),
                    radius = size.minDimension * 0.36f
                ),
                radius = size.minDimension * 0.36f,
                center = Offset(size.width * 0.24f, size.height * 0.28f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF22D3EE).copy(alpha = 0.85f), Color.Transparent),
                    center = Offset(size.width * 0.78f, size.height * 0.74f),
                    radius = size.minDimension * 0.38f
                ),
                radius = size.minDimension * 0.38f,
                center = Offset(size.width * 0.78f, size.height * 0.74f)
            )
        }

        // Translucent Floating Liquid Glass Pill with Geometric Icons (□ ○ △)
        LiquidGlassSurface(
            liquidGlass = liquidGlass,
            shape = RoundedCornerShape(34.dp),
            baseTintColor = Color(0xFFF6F9FF),
            tiltProvider = tiltProvider,
            modifier = Modifier
                .width(236.dp)
                .height(84.dp)
                .testTag("liquid_glass_preview_pill")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // □ Square
                Canvas(modifier = Modifier.size(28.dp)) {
                    val pad = 3.dp.toPx()
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(pad, pad),
                        size = size.copy(width = size.width - pad * 2f, height = size.height - pad * 2f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()),
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                // ○ Circle
                Canvas(modifier = Modifier.size(28.dp)) {
                    drawCircle(
                        color = Color.White,
                        radius = size.minDimension * 0.40f,
                        style = Stroke(width = 2.6.dp.toPx())
                    )
                }
                // △ Triangle
                Canvas(modifier = Modifier.size(28.dp)) {
                    val tri = Path().apply {
                        moveTo(size.width * 0.5f, size.height * 0.14f)
                        lineTo(size.width * 0.88f, size.height * 0.84f)
                        lineTo(size.width * 0.12f, size.height * 0.84f)
                        close()
                    }
                    drawPath(
                        path = tri,
                        color = Color.White,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }

        // Live status badge
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.45f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
        ) {
            Text(
                text = if (resolved.depthEnabled) "Live Glass · Depth On" else "Lite Glass · 60 FPS",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
    }
}

@Composable
private fun LiquidGlassAdvancedCard(
    title: String,
    subtitle: String,
    value: Float,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            LiquidGlassSliderContent(
                title = title,
                subtitle = subtitle,
                value = value,
                sliderTestTag = testTag,
                onValueChange = onValueChange
            )
        }
    }
}

@Composable
private fun LiquidGlassSliderContent(
    title: String,
    subtitle: String,
    value: Float,
    sliderTestTag: String,
    onValueChange: (Float) -> Unit
) {
    val pct = (value.coerceIn(0f, 1f) * 100f).roundToInt()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = { raw ->
                val snapped = ((raw * 100f).roundToInt() / 100f).coerceIn(0f, 1f)
                onValueChange(snapped)
            },
            valueRange = 0f..1f,
            modifier = Modifier.testTag(sliderTestTag)
        )
    }
}
