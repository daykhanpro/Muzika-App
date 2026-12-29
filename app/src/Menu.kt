package tm.partsez.player

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.media3.common.MediaItem
import androidx.media3.common.Player

@Composable
fun Cards(go: (Int) -> Unit) {
    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(10.dp)) {
        listOf(Triple(3, "Halanlarym", Ikon.heart_filled), Triple(6, "Pleýlistler", Ikon.queue),
            Triple(5, "Sonky", Ikon.timer)).forEach { (page, name, icon) ->
            Column(Modifier.weight(1f).height(72.dp).clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF16242D), Color(0xFF477A91))))
                .clickable { go(page) }.padding(10.dp), Arrangement.SpaceBetween) {
                Icon(icon, null, Modifier.size(22.dp), Color.White)
                Text(name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
            }
        }
    }
}

@Composable
fun Pills(page: Int, go: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp)) {
        listOf(0 to "Aýdymlar", 7 to "Aydymcylar", 1 to "Albomlar", 2 to "Papkalar", 4 to "Täze").forEach { (i, name) ->
            val on = page == i
            Box(Modifier.clip(RoundedCornerShape(14.dp))
                .background(if (on) MaterialTheme.colorScheme.onBackground else Color.Transparent)
                .clickable { go(i) }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(name, color = if (on) MaterialTheme.colorScheme.background else muted(), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ShuffleRow(modifier: Modifier, onClick: () -> Unit) {
    Row(modifier.clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).background(MaterialTheme.colorScheme.onBackground, CircleShape), Alignment.Center) {
            Icon(Ikon.play, null, tint = MaterialTheme.colorScheme.background)
        }
        Text("Garysyk tertipde", Modifier.padding(start = 10.dp), fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun FolderRow(name: String, count: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Ikon.folder, null, Modifier.size(52.dp), Color(0xFF9563E8))
        Column(Modifier.padding(start = 14.dp)) {
            Text(named(name.trimEnd('/').substringAfterLast('/')), translate = false, fontSize = 17.sp)
            Text("$count aydym | $name", translate = false, color = muted(), fontSize = 13.sp, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerMenu(p: Player, songs: List<MediaItem>, item: MediaItem, onSound: () -> Unit, onLyrics: () -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val store = remember { Store(context) }
    val ringtone = rememberRingtone()
    var picking by remember { mutableStateOf(false) }
    var group by remember { mutableStateOf<Pair<String, List<MediaItem>>?>(null) }
    ModalBottomSheet(onClose) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            @Composable
            fun line(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, action: () -> Unit) {
                Row(Modifier.fillMaxWidth().clickable(onClick = action).padding(horizontal = 24.dp, vertical = 14.dp)) {
                    Icon(icon, null, Modifier.size(24.dp))
                    Text(text, Modifier.padding(start = 20.dp), fontWeight = FontWeight.SemiBold)
                }
            }
            line(Ikon.playlist_add, "Pleýliste goş") { picking = true }
            line(Ikon.timer, "Uky taymeri") { onSound(); onClose() }
            line(Ikon.next, "Calys tizligi") { onSound(); onClose() }
            line(Ikon.ringtone, "Jaň sazy et") { ringtone(item.requestMetadata.mediaUri!!) }
            line(Ikon.album, "Albom") {
                val name = item.mediaMetadata.albumTitle.toString()
                group = name to songs.filter { it.mediaMetadata.albumTitle.toString() == name }
            }
            line(Ikon.music, "Aydymcy") {
                val name = item.mediaMetadata.artist.toString()
                group = name to songs.filter { it.mediaMetadata.artist.toString() == name }
            }
            line(Ikon.lyrics, "Sözler") { onLyrics(); onClose() }
            line(Ikon.share, "Paýlaş") { share(context, listOf(item)) }
            line(Ikon.close, "Nobatdan ayyr") { p.removeMediaItem(p.currentMediaItemIndex); onClose() }
        }
    }
    if (picking) PlaylistPicker(store.playlists.sorted(), { picking = false }) { name ->
        store.setPlaylist(name, store.playlist(name) + item.mediaId); picking = false; onClose()
    }
    group?.let { (name, list) ->
        Screen(named(name), { group = null }) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                list.forEachIndexed { i, s ->
                    Column(Modifier.fillMaxWidth().clickable {
                        p.setMediaItems(list, i, 0); p.prepare(); p.play(); onClose()
                    }.padding(vertical = 10.dp)) { Title(s) }
                }
            }
        }
    }
}
