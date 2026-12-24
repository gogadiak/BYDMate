package com.bydmate.app.ui.home.graphite

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import com.bydmate.app.R
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.highlight
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying

@Composable
internal fun Controls(music: NowPlaying, controls: MusicControls) {
    val p = LocalGr.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = px(6)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        val shuffle = music.shuffleAction
        val shuffleOpt = rememberOptimistic(music.shuffleOn, Triple(music.title, music.artist, music.album))
        val likeOpt = rememberOptimistic(music.liked, Triple(music.title, music.artist, music.album))
        val shuffleOn = shuffleOpt.value == true
        val liked = likeOpt.value == true
        CtrlButton(R.drawable.gr_ic_shuffle, 34f, if (shuffleOn) p.highlight else p.textTertiary, shuffle != null) {
            shuffle?.let {
                controls.custom(it)
                shuffleOpt.expect(shuffleOpt.value?.not())
            }
        }
        CtrlButton(R.drawable.gr_ic_prev, 44f, p.textPrimary, true) { controls.previous() }
        val playSource = remember { MutableInteractionSource() }
        Box(
            Modifier.size(px(96)).pressScale(playSource, true).clip(CircleShape)
                .background(Brush.verticalGradient(listOf(p.playTop, p.playBottom)))
                .clickable(interactionSource = playSource, indication = null) { controls.playPause() },
            contentAlignment = Alignment.Center,
        ) {
            // Play ⇄ pause: a 200 ms cross-fade, the icons turning and growing into place.
            AnimatedContent(
                targetState = music.isPlaying,
                transitionSpec = {
                    (fadeIn(tween(ICON_MS)) + scaleIn(tween(ICON_MS), initialScale = 0.8f)) togetherWith
                        (fadeOut(tween(ICON_MS)) + scaleOut(tween(ICON_MS), targetScale = 0.8f))
                },
                label = "playPause",
            ) { playing ->
                val turn by transition.animateFloat({ tween(ICON_MS) }, label = "turn") { state ->
                    when (state) {
                        EnterExitState.PreEnter -> -45f
                        EnterExitState.Visible -> 0f
                        EnterExitState.PostExit -> 45f
                    }
                }
                Box(Modifier.graphicsLayer { rotationZ = turn }) {
                    GrIcon(if (playing) R.drawable.gr_ic_pause else R.drawable.gr_ic_play, 50f, p.bg)
                }
            }
        }
        CtrlButton(R.drawable.gr_ic_next, 44f, p.textPrimary, true) { controls.next() }
        CtrlButton(
            if (liked) R.drawable.gr_ic_heart_filled else R.drawable.gr_ic_heart, 34f,
            if (liked) p.highlight else p.textTertiary, music.likeAction != null,
        ) {
            if (music.likeAction != null) {
                controls.like()
                likeOpt.expect(likeOpt.value?.not())
            }
        }
    }
}

private const val ICON_MS = 200

/** Shrinks to 0.92 while [source] is pressed and springs back; nothing when not [enabled]. */
@Composable
internal fun Modifier.pressScale(source: MutableInteractionSource, enabled: Boolean): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (enabled && pressed) 0.92f else 1f, spring(dampingRatio = 0.5f), label = "press")
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
private fun CtrlButton(icon: Int, size: Float, tint: Color, enabled: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier.size(px(88)).pressScale(source, enabled).clip(CircleShape).alpha(if (enabled) 1f else 0.4f)
            .then(
                if (enabled) Modifier.clickable(interactionSource = source, indication = null, onClick = onClick)
                else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) { GrIcon(icon, size, tint) }
}
