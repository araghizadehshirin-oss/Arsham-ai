package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.NebulaMagenta
import com.example.ui.theme.NebulaViolet
import com.example.ui.theme.SpaceGlass
import com.example.ui.theme.SpaceGlassBorder
import com.example.ui.theme.SpaceVoid
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class StarPoint(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val phase: Float,
    val speed: Float,
    val color: Color
)

@Composable
fun SpaceBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val stars = remember {
        val rng = Random(42)
        val palette = listOf(Color.White, CosmicCyan, Color(0xFFD5B8FF), Color(0xFFFFE59D))
        List(55) {
            StarPoint(
                xFraction = rng.nextFloat(),
                yFraction = rng.nextFloat(),
                radiusDp = 0.8f + rng.nextFloat() * 1.6f,
                phase = rng.nextFloat() * 2f * PI.toFloat(),
                speed = 0.7f + rng.nextFloat() * 1.5f,
                color = palette[rng.nextInt(palette.size)]
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "starfield")
    val tick by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "starTick"
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_space_bg)
    } else null

    Box(modifier = modifier.fillMaxSize().background(SpaceVoid)) {
        AsyncImage(
            model = R.drawable.img_space_bg,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Dark cosmic readability scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            SpaceVoid.copy(alpha = 0.55f),
                            SpaceVoid.copy(alpha = 0.42f),
                            SpaceVoid.copy(alpha = 0.78f)
                        )
                    )
                )
        )
        // Subtle twinkling starlight overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (star in stars) {
                val twinkle = 0.25f + 0.65f * ((sin(tick * star.speed + star.phase) + 1f) / 2f)
                drawCircle(
                    color = star.color.copy(alpha = twinkle),
                    radius = star.radiusDp.dp.toPx(),
                    center = Offset(size.width * star.xFraction, size.height * star.yFraction)
                )
            }
        }
        content()
    }
}

@Composable
fun CosmicOrb(
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = "هسته هوش مصنوعی آرشام"
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_cosmic_orb)
    } else null

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        CosmicCyan.copy(alpha = 0.35f),
                        NebulaViolet.copy(alpha = 0.22f),
                        Color.Transparent
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = R.drawable.img_cosmic_orb,
            contentDescription = contentDescription,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size * 0.9f)
                .aspectRatio(1f)
                .clip(CircleShape)
        )
    }
}

@Composable
fun CosmicGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    backgroundColor: Color = SpaceGlass,
    borderColor: Color = SpaceGlassBorder,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        content = content
    )
}

@Composable
fun CosmicGradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val gradient = if (enabled) {
        Brush.horizontalGradient(listOf(CosmicCyan, NebulaViolet, NebulaMagenta))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF283254), Color(0xFF2E2A4A)))
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = SpaceVoid,
            disabledContentColor = Color(0xFF8C9ABF)
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .heightIn(min = 52.dp)
                .background(gradient, shape = RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

fun formatTimestamp(timestamp: Timestamp?): String {
    if (timestamp == null) return "هم‌اکنون"
    return try {
        val sdf = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault())
        sdf.format(timestamp.toDate())
    } catch (_: Exception) {
        "نامشخص"
    }
}
