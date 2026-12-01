package com.lamayne.iptv.tv.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lamayne.iptv.tv.R

// Reorganising the favourites (button "Reorder" at the top of the list). OK picks an item up: it gets an
// accent frame and a soft glow INSIDE its own place (it does not lift over its neighbours), and two small
// arrows. The arrows then move it (the neighbours slide to make room), OK puts it down.
//
//  - in a list (channels): up / down move it, left or OK puts it down;
//  - in a grid (movies, series): the four arrows move it, OK puts it down.
@Composable
fun ReorderFrame(
    corner: Dp,
    reorder: Boolean,
    grabbed: Boolean,
    anyGrabbed: Boolean,
    grid: Boolean,
    onGrab: () -> Unit,
    onDrop: () -> Unit,
    onMove: (dx: Int, dy: Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    // The release of an OK that was used here (pick up / put down) must not also count as a click:
    // it would start the channel.
    val swallowUp = remember { BooleanArray(1) }
    val glow by animateFloatAsState(
        targetValue = if (grabbed) 1f else 0f,
        animationSpec = tween(180),
        label = "reorderGlow",
    )
    val stepBack by animateFloatAsState(
        targetValue = if (anyGrabbed && !grabbed) 0.6f else 1f,
        animationSpec = tween(200),
        label = "reorderStepBack",
    )

    Box(
        modifier = modifier
            .graphicsLayer { alpha = stepBack }
            .drawBehind {
                if (glow > 0f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(Accent.copy(alpha = 0.5f * glow), Accent.copy(alpha = 0.08f * glow)),
                        ),
                        cornerRadius = CornerRadius(corner.toPx()),
                    )
                }
            }
            .then(if (grabbed) Modifier.border(BorderStroke(3.dp, AccentBright), shape) else Modifier)
            .onPreviewKeyEvent { event ->
                val isOk = event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter

                when {
                    event.type == KeyEventType.KeyUp -> {
                        if (isOk && swallowUp[0]) {
                            swallowUp[0] = false
                            true
                        } else {
                            false
                        }
                    }

                    event.type != KeyEventType.KeyDown -> false

                    // a held OK must not pick up and put down again and again
                    isOk && event.nativeKeyEvent.repeatCount > 0 && (grabbed || reorder) -> {
                        swallowUp[0] = true
                        true
                    }

                    grabbed -> when (event.key) {
                        Key.DirectionUp -> {
                            onMove(0, -1)
                            true
                        }
                        Key.DirectionDown -> {
                            onMove(0, 1)
                            true
                        }
                        Key.DirectionLeft -> {
                            if (grid) onMove(-1, 0) else onDrop()
                            true
                        }
                        Key.DirectionRight -> {
                            if (grid) onMove(1, 0)
                            true
                        }
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                            swallowUp[0] = true
                            onDrop()
                            true
                        }
                        else -> false
                    }

                    reorder && isOk -> {
                        swallowUp[0] = true
                        onGrab()
                        true
                    }

                    else -> false
                }
            },
    ) {
        content()

        if (reorder && !grabbed) {
            // the handle: this item can be picked up
            Box(
                modifier = Modifier
                    .align(if (grid) Alignment.TopEnd else Alignment.CenterEnd)
                    .padding(if (grid) 6.dp else 16.dp),
            ) {
                Grip()
            }
        }

        if (grabbed) {
            Row(
                modifier = Modifier
                    .align(if (grid) Alignment.TopCenter else Alignment.CenterEnd)
                    .padding(if (grid) 6.dp else 14.dp)
                    .background(Color(0xE68B5CF6), RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (grid) ArrowGlyph(270f)

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    ArrowGlyph(0f)
                    ArrowGlyph(180f)
                }

                if (grid) ArrowGlyph(90f)
            }
        }
    }
}

// Six dots: the sign of something that can be dragged.
@Composable
private fun Grip() {
    Canvas(modifier = Modifier.size(width = 12.dp, height = 18.dp)) {
        val radius = size.width * 0.14f

        for (row in 0 until 3) {
            for (column in 0 until 2) {
                drawCircle(
                    Color(0xFFB8B8CC),
                    radius = radius,
                    center = Offset(
                        size.width * (0.25f + 0.5f * column),
                        size.height * (0.15f + 0.35f * row),
                    ),
                )
            }
        }
    }
}

// A small triangle pointing up (0°), down (180°), left (270°) or right (90°).
@Composable
private fun ArrowGlyph(degrees: Float) {
    Canvas(modifier = Modifier.size(10.dp)) {
        val path = Path().apply {
            moveTo(size.width / 2f, size.height * 0.15f)
            lineTo(size.width * 0.95f, size.height * 0.85f)
            lineTo(size.width * 0.05f, size.height * 0.85f)
            close()
        }

        rotate(degrees, pivot = center) {
            drawPath(path, Color.White)
        }
    }
}

// A round button of the list header: "Reorder", "Reverse".
@Composable
fun HeaderButton(text: String, active: Boolean, onClick: () -> Unit) {
    FocusCard(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        container = if (active) Accent else Color(0x22FFFFFF),
        focusedContainer = if (active) AccentBright else Color(0x44FFFFFF),
        borderColor = if (active) Color.White else Accent,
        focusedScale = 1.05f,
    ) {
        Text(
            text,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
        )
    }
}

// What to do now, under the title of the list. When an item is picked up: where it is.
@Composable
fun ReorderHint(grabbed: Boolean, position: Int, total: Int) {
    Row(
        modifier = Modifier
            .background(Color(0x228B5CF6), RoundedCornerShape(50))
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(if (grabbed) R.string.reorder_hint_grabbed else R.string.reorder_hint_idle),
            color = TextMain,
            fontSize = 13.sp,
        )

        if (grabbed) {
            Spacer(Modifier.width(12.dp))
            Text("$position / $total", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// The item that was moved stays on screen: the list scrolls just enough, not more.
suspend fun LazyListState.keepVisible(index: Int) {
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index }

    if (item == null) {
        animateScrollToItem((index - 1).coerceAtLeast(0))
        return
    }

    val margin = 24
    val top = item.offset - info.viewportStartOffset
    val bottom = item.offset + item.size - info.viewportEndOffset

    when {
        top < margin -> animateScrollBy((top - margin).toFloat())
        bottom > -margin -> animateScrollBy((bottom + margin).toFloat())
    }
}

suspend fun LazyGridState.keepVisible(index: Int) {
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index }

    if (item == null) {
        animateScrollToItem((index - columnCount()).coerceAtLeast(0))
        return
    }

    val margin = 24
    val top = item.offset.y - info.viewportStartOffset
    val bottom = item.offset.y + item.size.height - info.viewportEndOffset

    when {
        top < margin -> animateScrollBy((top - margin).toFloat())
        bottom > -margin -> animateScrollBy((bottom + margin).toFloat())
    }
}

// How many posters there are on a line of the grid.
fun LazyGridState.columnCount(): Int {
    val visible = layoutInfo.visibleItemsInfo
    val first = visible.firstOrNull() ?: return 1

    return visible.count { it.row == first.row }.coerceAtLeast(1)
}
