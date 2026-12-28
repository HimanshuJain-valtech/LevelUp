package com.levelup2027.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.levelup2027.domain.Category
import kotlin.random.Random

private class Piece(val x: Float, val delay: Float, val drift: Float, val turns: Float, val color: Color)

/** About a second and a half of falling paper. A Canvas takes no touches. */
@Composable
fun ConfettiOverlay(modifier: Modifier = Modifier, onDone: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val pieces = remember {
        val colors = Category.entries.map { CategoryColors.of(it).fill } + RewardYellow
        List(90) {
            Piece(
                x = Random.nextFloat(),
                delay = Random.nextFloat() * 0.35f,
                drift = Random.nextFloat() - 0.5f,
                turns = 1f + Random.nextFloat() * 3f,
                color = colors[it % colors.size],
            )
        }
    }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = 1500, easing = LinearEasing))
        onDone()
    }
    Canvas(modifier = modifier) {
        val time = progress.value
        if (time >= 1f) return@Canvas
        val piece = Size(8.dp.toPx(), 12.dp.toPx())
        pieces.forEach {
            val fall = (time - it.delay) / (1f - it.delay)
            if (fall > 0f) {
                val at = Offset(size.width * (it.x + it.drift * fall * 0.25f), size.height * fall * 1.05f)
                val center = Offset(at.x + piece.width / 2f, at.y + piece.height / 2f)
                rotate(degrees = fall * it.turns * 360f, pivot = center) {
                    drawRect(it.color, topLeft = at, size = piece)
                }
            }
        }
    }
}
