package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.CardBody
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.grPress
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying

/** Cover side of the compact player: the card's inner height less a little air. */
// Owner (2026-12-02): the card is 300 high, so the cover is 226.
private const val COMPACT_COVER = 226f

/**
 * The player at the bottom left (owner, 2026-12-01): smaller, no volume bar. The cover on the left;
 * the source, the title and the artist, the progress and the transport row on the right.
 */
@Composable
internal fun MediaCompactCard(musicState: State<NowPlaying>, controls: MusicControls, modifier: Modifier) {
    val music = musicState.value
    val open = Modifier.grPress(music.hasTrack) { controls.openSource() }
    CardBody(modifier, bottom = 24) {
        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Cover(music.art, COMPACT_COVER, open)
            Spacer(Modifier.width(px(30)))
            Column(Modifier.weight(1f).fillMaxHeight()) {
                // Owner (2026-12-02): the card is 300 high; the times stand in the header, so the
                // title and the artist keep their room above the bar.
                CardHeader(
                    R.drawable.gr_ic_note, music.sourceLabel ?: stringResource(R.string.home_gr_media_title),
                    modifier = open,
                ) {
                    if (music.hasTrack) ProgressTimes(music)
                }
                Track(music, Modifier.fillMaxWidth().weight(1f).padding(top = px(4)).then(open))
                Progress(music, controls::seekTo)
                Spacer(Modifier.height(px(6)))
                Controls(music, controls)
            }
        }
    }
}

/** The title over the artist, or «No music». */
@Composable
internal fun Track(music: NowPlaying, modifier: Modifier) {
    val p = LocalGr.current
    Column(modifier, verticalArrangement = Arrangement.Center) {
        if (!music.hasTrack) {
            FitText(stringResource(R.string.home_gr_no_music), grStyle(GrType.SMALL, GrType.W_SMALL, -0.5f, p.textSecondary, tnum = false), GrType.SMALL, 24f, Modifier, lineBox = true)
        } else {
            FitText(music.title.orEmpty(), grStyle(GrType.SMALL, GrType.W_SMALL, -0.5f, p.textPrimary, tnum = false), GrType.SMALL, 24f, Modifier, lineBox = true)
            if (!music.artist.isNullOrBlank()) {
                FitText(music.artist, grStyle(GrType.CHIP, GrType.W_CHIP, color = p.textSecondary, tnum = false), GrType.CHIP, 18f, Modifier.padding(top = px(2)), lineBox = true)
            }
        }
    }
}

/** «1:05 / 3:41» for a header: the compact player's times (owner, 2026-12-02). */
@Composable
internal fun ProgressTimes(music: NowPlaying) {
    val p = LocalGr.current
    val shown = rememberShownPosition(music)
    val elapsed by remember(shown) { derivedStateOf { grTrackTime(shown.value) } }
    Text(
        "$elapsed / ${grTrackTime(music.durationMs)}", maxLines = 1, softWrap = false,
        style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption),
    )
}
