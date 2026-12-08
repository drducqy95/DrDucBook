package io.legado.app.ui.media.player.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.help.media.subtitle.SubtitleCue
import io.legado.app.help.media.subtitle.SubtitleDisplayMode
import io.legado.app.ui.media.player.MediaPlayerUiState
import io.legado.app.ui.media.player.MediaPlayerViewModel
import kotlin.math.roundToInt

/**
 * Floating Subtitle Overlay matching Vbook 1.1.5 experience:
 * - Floating semi-transparent rounded container directly positioned above burned-in video subtitles.
 * - Draggable along the Y-axis so users can easily adjust subtitle placement for any video aspect ratio.
 * - Bilingual / Vietnamese / Original display support with subtle drop-shadow for high legibility.
 */
@Composable
fun FloatingSubtitleOverlay(
    state: MediaPlayerUiState,
    controlsVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!state.showSubtitles) return
    if (state.activeSubtitleCues.isEmpty()) return
    if (state.selectedSubtitleId != null && state.selectedSubtitleId != MediaPlayerViewModel.CUSTOM_SUBTITLE_TRACK_ID) {
        return
    }

    val effectiveTimeMs = (state.positionMs - state.subtitleSyncOffsetMs).coerceAtLeast(0L)
    val currentCue = remember(state.activeSubtitleCues, effectiveTimeMs) {
        state.activeSubtitleCues.firstOrNull { cue ->
            effectiveTimeMs in cue.startTimeMs..cue.endTimeMs
        }
    }

    var verticalDragOffsetPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current

    val baseBottomPadding = if (controlsVisible) 165.dp else 44.dp
    val totalBottomPadding = (baseBottomPadding + state.subtitleBottomPaddingDp.dp).coerceAtLeast(12.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = totalBottomPadding, start = 16.dp, end = 16.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = currentCue != null,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            val cue = currentCue ?: return@AnimatedVisibility
            val primaryText = when (state.subtitleDisplayMode) {
                SubtitleDisplayMode.VIETNAMESE_ONLY -> cue.translatedText?.ifBlank { cue.originalText } ?: cue.originalText
                SubtitleDisplayMode.ORIGINAL_ONLY -> cue.originalText
                SubtitleDisplayMode.BILINGUAL -> cue.translatedText?.ifBlank { cue.originalText } ?: cue.originalText
            }.trim()

            val secondaryText = if (state.subtitleDisplayMode == SubtitleDisplayMode.BILINGUAL && !cue.translatedText.isNullOrBlank()) {
                cue.originalText.trim()
            } else {
                null
            }

            if (primaryText.isEmpty() && secondaryText.isNullOrEmpty()) return@AnimatedVisibility

            val backgroundColor = Color(state.subtitleBackgroundColor).copy(
                alpha = if (state.subtitleBackgroundOpacity <= 0f) 0.72f else state.subtitleBackgroundOpacity
            )
            val textColor = Color(state.subtitleTextColor)
            val textShadow = Shadow(
                color = Color.Black.copy(alpha = 0.85f),
                offset = Offset(2f, 2f),
                blurRadius = 4f,
            )

            Box(
                modifier = Modifier
                    .offset { IntOffset(0, verticalDragOffsetPx.roundToInt()) }
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { change, dragAmount ->
                            change.consume()
                            verticalDragOffsetPx += dragAmount
                        }
                    }
                    .clip(RoundedCornerShape(10.dp))
                    .background(backgroundColor)
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp),
                    )
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (primaryText.isNotEmpty()) {
                        Text(
                            text = primaryText,
                            style = TextStyle(
                                color = textColor,
                                fontSize = (15.5f * state.subtitleFontScale).sp,
                                fontWeight = when (state.subtitleFontWeight) {
                                    0 -> FontWeight.Normal
                                    2 -> FontWeight.Bold
                                    else -> FontWeight.Medium
                                },
                                textAlign = TextAlign.Center,
                                lineHeight = (21f * state.subtitleFontScale).sp,
                                shadow = textShadow,
                            ),
                        )
                    }

                    if (!secondaryText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = secondaryText,
                            style = TextStyle(
                                color = textColor.copy(alpha = 0.75f),
                                fontSize = (13f * state.subtitleFontScale).sp,
                                fontWeight = FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                lineHeight = (18f * state.subtitleFontScale).sp,
                                shadow = textShadow,
                            ),
                        )
                    }
                }
            }
        }
    }
}
