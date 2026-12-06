package com.example.scannertranslator.ui.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.scannertranslator.R

private const val SCRIM_ALPHA = 0.55f
private const val CUTOUT_PADDING_DP = 8
private const val TOOLTIP_GAP_DP = 12

@Composable
fun SpotlightOverlay(
    rect: Rect,
    step: TourStep,
    stepIndex: Int,
    stepCount: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        val density = LocalDensity.current
        val cutoutPadding = with(density) { CUTOUT_PADDING_DP.dp.toPx() }
        val cutout = Rect(
            left = rect.left - cutoutPadding,
            top = rect.top - cutoutPadding,
            right = rect.right + cutoutPadding,
            bottom = rect.bottom + cutoutPadding
        )
        val scrim = Color.Black.copy(alpha = SCRIM_ALPHA)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val top = cutout.top.coerceAtLeast(0f)
            val bottom = cutout.bottom.coerceAtMost(size.height)
            val left = cutout.left.coerceAtLeast(0f)
            val right = cutout.right.coerceAtMost(size.width)
            val height = (bottom - top).coerceAtLeast(0f)

            drawRect(scrim, Offset.Zero, Size(size.width, top))
            drawRect(scrim, Offset(0f, bottom), Size(size.width, (size.height - bottom).coerceAtLeast(0f)))
            drawRect(scrim, Offset(0f, top), Size(left, height))
            drawRect(scrim, Offset(right, top), Size((size.width - right).coerceAtLeast(0f), height))
        }

        val isBottomTarget = cutout.center.y > constraints.maxHeight / 2f
        val alignment = if (isBottomTarget) Alignment.BottomCenter else Alignment.TopCenter
        val cutoutTopDp = with(density) { cutout.top.toDp() }
        val cutoutBottomDp = with(density) { cutout.bottom.toDp() }
        val verticalPadding = if (isBottomTarget) {
            (maxHeight - cutoutTopDp + TOOLTIP_GAP_DP.dp).coerceAtLeast(16.dp)
        } else {
            (cutoutBottomDp + TOOLTIP_GAP_DP.dp).coerceAtLeast(16.dp)
        }

        Surface(
            modifier = Modifier
                .align(alignment)
                .padding(horizontal = 24.dp)
                .padding(
                    top = if (isBottomTarget) 0.dp else verticalPadding,
                    bottom = if (isBottomTarget) verticalPadding else 0.dp
                )
                .fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = step.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${stepIndex + 1} из $stepCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onSkip) {
                        Text(stringResource(R.string.camera_tour_skip))
                    }
                    Spacer(Modifier.width(4.dp))
                    Button(onClick = onNext) {
                        Text(
                            stringResource(
                                if (stepIndex == stepCount - 1) {
                                    R.string.camera_tour_done
                                } else {
                                    R.string.camera_tour_next
                                }
                            )
                        )
                    }
                }
            }
        }
    }
}
