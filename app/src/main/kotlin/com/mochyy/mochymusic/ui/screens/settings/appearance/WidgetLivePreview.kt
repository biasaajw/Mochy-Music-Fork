// WidgetLivePreview.kt
// F7 — the settings preview is the widget itself: the same RemoteViews the launcher draws, fed with
// the song that is playing, with working buttons.

package com.mochyy.mochymusic.ui.screens.settings.appearance

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.widget.MochyWidgetManager
import com.mochyy.mochymusic.widget.MusicWidgetReceiver
import com.mochyy.mochymusic.widget.NowPlaying2x2WidgetReceiver
import com.mochyy.mochymusic.widget.NowPlaying4x1WidgetReceiver
import com.mochyy.mochymusic.widget.NowPlaying4x2WidgetReceiver
import com.mochyy.mochymusic.widget.TurntableWidgetReceiver
import com.mochyy.mochymusic.widget.WidgetLookConfig
import com.mochyy.mochymusic.widget.WidgetPreviewKind
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.delay

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface WidgetPreviewEntryPoint {
    fun widgetManager(): MochyWidgetManager
}

// the kinds the user has actually placed on the home screen
private fun placedKinds(context: Context): Set<WidgetPreviewKind> {
    val manager = AppWidgetManager.getInstance(context)
    fun placed(receiver: Class<*>) = manager.getAppWidgetIds(ComponentName(context, receiver)).isNotEmpty()
    return buildSet {
        if (placed(NowPlaying4x2WidgetReceiver::class.java)) add(WidgetPreviewKind.NP_4X2)
        if (placed(NowPlaying2x2WidgetReceiver::class.java)) add(WidgetPreviewKind.NP_2X2)
        if (placed(NowPlaying4x1WidgetReceiver::class.java)) add(WidgetPreviewKind.NP_4X1)
        if (placed(MusicWidgetReceiver::class.java)) add(WidgetPreviewKind.CLASSIC_LARGE)
        if (placed(TurntableWidgetReceiver::class.java)) add(WidgetPreviewKind.TURNTABLE)
    }
}

private fun labelOf(kind: WidgetPreviewKind): Int = when (kind) {
    WidgetPreviewKind.NP_4X2 -> R.string.w_kind_np_4x2
    WidgetPreviewKind.NP_2X2 -> R.string.w_kind_np_2x2
    WidgetPreviewKind.NP_4X1 -> R.string.w_kind_np_4x1
    WidgetPreviewKind.CLASSIC_LARGE -> R.string.w_kind_classic_large
    WidgetPreviewKind.CLASSIC_WIDE -> R.string.w_kind_classic_wide
    WidgetPreviewKind.CLASSIC_SQUARE -> R.string.w_kind_classic_square
    WidgetPreviewKind.TURNTABLE -> R.string.w_kind_turntable
}

@Composable
fun WidgetLivePreview(config: WidgetLookConfig) {
    val context = LocalContext.current.applicationContext
    val playerConnection = LocalPlayerConnection.current
    val widgets = remember {
        EntryPointAccessors.fromApplication(context, WidgetPreviewEntryPoint::class.java).widgetManager()
    }
    val placed = remember { placedKinds(context) }
    var kind by remember { mutableStateOf(placed.firstOrNull() ?: WidgetPreviewKind.NP_4X2) }
    var views by remember { mutableStateOf<Pair<WidgetPreviewKind, RemoteViews>?>(null) }
    val emptyTitle = stringResource(R.string.w_nothing_playing)

    // follows the player: a new song, play/pause or a passing second redraws the widget
    LaunchedEffect(kind, config, playerConnection) {
        var last: List<Any?>? = null
        while (true) {
            val player = playerConnection?.player
            val metadata = player?.mediaMetadata
            val title = metadata?.title?.toString() ?: emptyTitle
            val artist = metadata?.artist?.toString().orEmpty()
            val artwork = metadata?.artworkUri?.toString()
            val playing = player?.isPlaying == true
            val duration = player?.duration?.coerceAtLeast(0L) ?: 0L
            val position = player?.currentPosition ?: 0L
            val repeat = player?.repeatMode ?: 0
            val state = listOf(title, artist, artwork, playing, duration, position / 1000, repeat, widgets.lastLiked)
            if (state != last) {
                last = state
                views = kind to widgets.previewViews(kind, title, artist, artwork, playing, duration, position, repeat)
            }
            delay(400)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            WidgetPreviewKind.entries.forEach { item ->
                val name = stringResource(labelOf(item))
                FilterChip(
                    selected = kind == item,
                    onClick = { kind = item },
                    // a check marks the widgets already on the home screen
                    label = { Text(if (item in placed) "$name ✓" else name) },
                )
            }
        }

        val size = when (kind) {
            WidgetPreviewKind.NP_4X2, WidgetPreviewKind.CLASSIC_LARGE -> Modifier.fillMaxWidth().height(190.dp)
            WidgetPreviewKind.NP_4X1, WidgetPreviewKind.CLASSIC_WIDE -> Modifier.fillMaxWidth().height(90.dp)
            else -> Modifier.width(200.dp).height(200.dp)
        }
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            AndroidView(
                modifier = size,
                factory = { FrameLayout(it.applicationContext) },
                update = { frame ->
                    val (builtKind, remote) = views ?: return@AndroidView
                    val current: View? = frame.getChildAt(0)
                    if (current != null && frame.tag == builtKind) {
                        remote.reapply(frame.context, current)
                    } else {
                        frame.removeAllViews()
                        frame.addView(remote.apply(frame.context, frame))
                        frame.tag = builtKind
                    }
                },
            )
        }
    }
}
