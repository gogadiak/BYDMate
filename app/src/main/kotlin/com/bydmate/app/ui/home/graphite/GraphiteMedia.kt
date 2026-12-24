package com.bydmate.app.ui.home.graphite

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.bydmate.app.R
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrTint
import com.bydmate.app.ui.design.InsetBox
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.NowPlaying
import com.bydmate.app.ui.home.livePosition
import com.bydmate.app.ui.home.nextWholeSecondDelayMs
import kotlinx.coroutines.delay

@Composable
internal fun Cover(art: Bitmap?, side: Float, open: Modifier) {
    val p = LocalGr.current
    if (art != null) {
        val image = remember(art) { art.asImageBitmap() }
        Image(
            image, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(px(side)).then(open).clip(RoundedCornerShape(px(24)))
                .border(px(1), Color.White.copy(alpha = 0.08f), RoundedCornerShape(px(24))),
        )
    } else {
        InsetBox(24f, Modifier.size(px(side)).then(open)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                GrIcon(R.drawable.gr_ic_note, 72f, GrTint.MUSIC.copy(alpha = 0.6f))
            }
        }
    }
}

/**
 * The position to show, run from the anchor the source published ([livePosition]): once on every
 * new anchor, then once a second while playing. The anchor does not move
 * between polls, so there is nothing to smooth.
 */
@Composable
internal fun rememberShownPosition(music: NowPlaying): State<Long?> {
    val shown = remember { mutableStateOf(music.livePosition(SystemClock.elapsedRealtime())) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(music.positionMs, music.positionAtMs, music.isPlaying, music.durationMs, music.playbackSpeed, owner) {
        shown.value = music.livePosition(SystemClock.elapsedRealtime())
        if (!music.isPlaying || music.positionMs == null) return@LaunchedEffect
        // Runs only while the screen is started; it picks up the real time again on return.
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val pos = music.livePosition(SystemClock.elapsedRealtime())
                shown.value = pos
                // The label floors to whole seconds: wake on the next whole second of the SHOWN position.
                delay(nextWholeSecondDelayMs(pos, music.playbackSpeed))
            }
        }
    }
    return shown
}

@Composable
internal fun Progress(music: NowPlaying, onSeek: (Long) -> Unit) {
    val p = LocalGr.current
    val shown = rememberShownPosition(music)
    val dur = music.durationMs
    // While a finger drags the knob, the bar follows the finger, not the player.
    val drag = remember { mutableStateOf<Float?>(null) }
    val seek = if (music.hasTrack) Modifier.seekGestures(dur, drag, px(16), onSeek) else Modifier
    Box(
        Modifier.fillMaxWidth().height(px(20)).then(seek).graphicsLayer().drawBehind {
            val fraction = drag.value ?: mediaFraction(shown.value, dur)
            val h = px(6).toPx()
            val top = (size.height - h) / 2
            val r = CornerRadius(h / 2)
            drawRoundRect(Color.White.copy(alpha = 0.08f), Offset(0f, top), Size(size.width, h), r)
            val w = size.width * fraction
            if (w > 0f) {
                drawRoundRect(
                    Brush.horizontalGradient(listOf(p.progressStart, p.progressEnd), 0f, size.width),
                    Offset(0f, top), Size(w, h), r,
                )
            }
            val cx = (w).coerceIn(px(10).toPx(), size.width - px(10).toPx())
            drawCircle(Color.White.copy(alpha = 0.12f), px(15).toPx(), Offset(cx, size.height / 2))
            drawCircle(Color.White, px(10).toPx(), Offset(cx, size.height / 2))
        },
    )
}

/** 0..1 through the track; 0 when position or duration is unknown (the bar stays empty). */
internal fun mediaFraction(positionMs: Long?, durationMs: Long?): Float {
    if (positionMs == null || durationMs == null || durationMs <= 0) return 0f
    return (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
}
