package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying
import com.bydmate.app.ui.home.common.px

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
    val p = LocalGr.current
    val open = Modifier.openSource(music.hasTrack) { controls.openSource() }
    CardBody(modifier, bottom = 24) {
        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Cover(music.art, COMPACT_COVER, open)
            Spacer(Modifier.width(px(30)))
            Column(Modifier.weight(1f).fillMaxHeight()) {
                CardHeader(
                    R.drawable.gr_ic_note, music.sourceLabel ?: stringResource(R.string.home_gr_media_title),
                    modifier = open,
                )
                Column(Modifier.fillMaxWidth().weight(1f).padding(top = px(6)).then(open)) {
                    if (!music.hasTrack) {
                        FitText(stringResource(R.string.home_gr_no_music), grStyle(36f, 560, -0.5f, p.textSecondary, tnum = false), 36f, 26f, Modifier, lineBox = true)
                    } else {
                        FitText(music.title.orEmpty(), grStyle(36f, 560, -0.5f, p.textPrimary, tnum = false), 36f, 26f, Modifier, lineBox = true)
                        if (!music.artist.isNullOrBlank()) {
                            FitText(music.artist, grStyle(24f, 400, color = p.textSecondary, tnum = false), 24f, 18f,
                                Modifier.padding(top = px(4)), lineBox = true)
                        }
                    }
                }
                Progress(music)
                Spacer(Modifier.height(px(4)))
                Controls(music, controls, compact = true)
            }
        }
    }
}
