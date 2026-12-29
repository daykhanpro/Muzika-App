package tm.partsez.player

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player

@Composable
fun Queue(p: Player, tick: Int, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val height = rowHeight()
    val row = with(LocalDensity.current) { height.toPx() }
    val list = List(p.mediaItemCount) { p.getMediaItemAt(it) }
    val state = rememberLazyListState(p.currentMediaItemIndex.coerceAtLeast(0))
    var dragged by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(Color(0x99000000))) {
        Box(Modifier.fillMaxWidth().weight(0.25f).clickable(onClick = onClose))
        Column(Modifier.fillMaxWidth().weight(0.75f).background(MaterialTheme.colorScheme.surface)) {
            Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${tr("Nobat")} (${list.size})", Modifier.weight(1f))
                Ic(Ikon.close, "Ýap", onClick = onClose)
            }
            LazyColumn(state = state) {
                items(list, key = { it.mediaId }) { s ->
                    Row(Modifier.fillMaxWidth().height(height).background(
                        if (dragged == s.mediaId) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        else if (s.mediaId == p.currentMediaItem?.mediaId)
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        else Color.Transparent).clickable {
                        val i = indexOf(p, s.mediaId)
                        if (i >= 0) { p.seekTo(i, 0); p.play() }
                    }.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        val active = s.mediaId == p.currentMediaItem?.mediaId
                        Box(Modifier.size(18.dp)) { if (active) Bars(p.isPlaying, Modifier) }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Title(s, color = if (active) MaterialTheme.colorScheme.primary else Color.Unspecified)
                        }
                        val dragLabel = tr("Süýşürmek")
                        Text("≡", Modifier.pointerInput(s.mediaId) {
                            var moved = 0f
                            detectDragGestures(
                                onDragStart = { moved = 0f; dragged = s.mediaId },
                                onDragEnd = { dragged = null },
                                onDragCancel = { dragged = null }
                            ) { change, drag ->
                                change.consume()
                                moved += drag.y
                                val step = if (moved > row) 1 else if (moved < -row) -1 else 0
                                val i = indexOf(p, s.mediaId)
                                if (step != 0 && i >= 0 && i + step in 0 until p.mediaItemCount) {
                                    val first = state.firstVisibleItemIndex
                                    if (i == first || i + step == first)
                                        state.requestScrollToItem(first, state.firstVisibleItemScrollOffset)
                                    p.moveMediaItem(i, i + step)
                                    moved -= step * row
                                }
                            }
                        }.semantics { contentDescription = dragLabel }.padding(horizontal = 12.dp, vertical = 20.dp), muted())
                        Ic(Ikon.close, "Nobatdan aýyr", muted()) {
                            val i = indexOf(p, s.mediaId)
                            if (i >= 0) p.removeMediaItem(i)
                        }
                    }
                }
            }
        }
    }
}

private fun indexOf(p: Player, id: String) =
    (0 until p.mediaItemCount).firstOrNull { p.getMediaItemAt(it).mediaId == id } ?: -1
