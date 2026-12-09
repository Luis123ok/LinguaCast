package io.github.luis123ok.linguacast.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.roundToInt

/** One stop of a guided tour: which control to circle and what to say about it. */
data class TutorialStep(val target: String, val title: String, val text: String)

/** Remembers where each highlighted control is on screen. */
@Stable
class TutorialState(val steps: List<TutorialStep>, visibleInitially: Boolean) {
    internal val targets = mutableStateMapOf<String, Rect>()
    var visible by mutableStateOf(visibleInitially)
        private set
    var index by mutableIntStateOf(0)
        private set

    fun start() {
        index = 0
        visible = true
    }

    internal fun next(): Boolean {
        if (index < steps.lastIndex) {
            index++
            return true
        }
        visible = false
        return false
    }

    internal fun close() {
        visible = false
    }
}

@Composable
fun rememberTutorialState(steps: List<TutorialStep>, showAtStart: Boolean): TutorialState = remember { TutorialState(steps, showAtStart) }

/** Marks a control so the tutorial can draw a circle around it. */
fun Modifier.tutorialTarget(state: TutorialState, key: String): Modifier = onGloballyPositioned { state.targets[key] = it.boundsInRoot() }

/**
 * Coach marks drawn over the real screen: the screen is dimmed, the current control is circled
 * and a card next to it explains what it does. Place it last inside a full-screen Box.
 */
@Composable
fun TutorialOverlay(state: TutorialState, onFinished: () -> Unit) {
    if (!state.visible) return
    val step = state.steps.getOrNull(state.index) ?: return
    var origin by remember { mutableStateOf(Offset.Zero) }
    val ringColor = MaterialTheme.colorScheme.secondary
    val density = LocalDensity.current

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot() }
            // Swallows taps so the screen below can't be used while the tour is open.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
    ) {
        val target = state.targets[step.target]?.translate(-origin)
        val padding = with(density) { 10.dp.toPx() }
        val radius = target?.let { max(it.width, it.height) / 2f + padding }

        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            drawRect(Color(0xC8000000))
            if (target != null && radius != null) {
                drawCircle(Color.Transparent, radius, target.center, blendMode = BlendMode.Clear)
                drawCircle(ringColor, radius, target.center, style = Stroke(width = 4.dp.toPx()))
            }
        }

        // The card goes below the circle when the control is in the top half, above it otherwise.
        val heightPx = with(density) { maxHeight.toPx() }
        val cardOffsetY = when {
            target == null || radius == null -> (heightPx / 3f).roundToInt()
            target.center.y < heightPx / 2f -> (target.center.y + radius + padding).roundToInt()
            else -> null
        }
        val cardModifier = if (cardOffsetY != null) {
            Modifier.align(Alignment.TopCenter).offset { IntOffset(0, cardOffsetY) }
        } else {
            val fromBottom = (heightPx - (target!!.center.y - radius!! - padding)).roundToInt()
            Modifier.align(Alignment.BottomCenter).offset { IntOffset(0, -fromBottom) }
        }

        Card(cardModifier.padding(horizontal = 20.dp).widthIn(max = 420.dp).fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "${state.index + 1}/${state.steps.size} · ${step.title}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(step.text, style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = {
                        state.close()
                        onFinished()
                    }) { Text("Skip") }
                    Button(onClick = { if (!state.next()) onFinished() }) {
                        Text(if (state.index == state.steps.lastIndex) "Got it" else "Next")
                    }
                }
            }
        }
    }
}
