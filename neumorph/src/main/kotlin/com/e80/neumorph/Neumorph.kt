package com.e80.neumorph

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Dark neumorphic palette shared by the phone and TV apps. */
object NeuPalette {
    val Base = Color(0xFF1E2430)
    val LightShadow = Color(0x553A4560)
    val DarkShadow = Color(0xCC090B11)
    val Accent = Color(0xFF00E5FF)
    val AccentBlue = Color(0xFF2979FF)
    val Error = Color(0xFFFF5370)
    val TextPrimary = Color(0xFFE8F4FF)
    val TextDim = Color(0xFF8A96AD)
}

@Composable
fun NeuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = NeuPalette.Accent,
            onPrimary = NeuPalette.Base,
            secondary = NeuPalette.AccentBlue,
            background = NeuPalette.Base,
            onBackground = NeuPalette.TextPrimary,
            surface = NeuPalette.Base,
            onSurface = NeuPalette.TextPrimary,
            error = NeuPalette.Error
        ),
        content = content
    )
}

/**
 * Soft raised surface: a dark shadow bottom-right and a light shadow top-left.
 * "pressed" reduces the shadow offset and blur to suggest the surface sinking in.
 */
fun Modifier.neu(radius: Dp = 20.dp, pressed: Boolean = false): Modifier = this.drawBehind {
    val r = radius.toPx()
    val blur = (if (pressed) 6.dp else 16.dp).toPx()
    val offset = (if (pressed) 2.dp else 7.dp).toPx()
    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = NeuPalette.Base.toArgb()
        }
        paint.setShadowLayer(blur, offset, offset, NeuPalette.DarkShadow.toArgb())
        native.drawRoundRect(0f, 0f, size.width, size.height, r, r, paint)
        paint.setShadowLayer(blur, -offset, -offset, NeuPalette.LightShadow.toArgb())
        native.drawRoundRect(0f, 0f, size.width, size.height, r, r, paint)
    }
}

@Composable
fun NeuCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = modifier.padding(12.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .neu(radius = 24.dp)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

/**
 * Neumorphic button. Shows an accent ring when focused (D-pad on TV),
 * presses down visually, and can trigger haptic feedback.
 */
@Composable
fun NeuButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    haptic: Boolean = true,
    accent: Color = NeuPalette.Accent
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    var focused by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val scale by animateFloatAsState(targetValue = if (pressed) 0.96f else 1f, label = "press")
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .scale(scale)
            .neu(radius = 18.dp, pressed = pressed)
            .clip(shape)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null) {
                if (haptic) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .then(if (focused) Modifier.border(2.dp, accent, shape) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (enabled) accent else NeuPalette.TextDim,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

/** Connection indicator. Pulses while active; dim when inactive. */
@Composable
fun NeuStatusDot(connected: Boolean, color: Color = NeuPalette.Accent) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(900), repeatMode = RepeatMode.Reverse),
        label = "alpha"
    )
    Box(
        modifier = Modifier
            .size(12.dp)
            .background(color.copy(alpha = if (connected) alpha else 0.35f), CircleShape)
    )
}
