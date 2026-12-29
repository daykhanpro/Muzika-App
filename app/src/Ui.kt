package tm.partsez.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import kotlinx.coroutines.delay

private val Dim = Color(0xFF8A8A8A)

fun time(ms: Long) = "%d:%02d".format(ms / 60000, ms / 1000 % 60)

@Composable
fun App(player: Player?, songs: List<MediaItem>, granted: Boolean, onChanged: () -> Unit, onAsk: () -> Unit) {
    var full by remember { mutableStateOf(false) }
    var queue by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    DisposableEffect(player) {
        val l = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) { tick++ }
        }
        player?.addListener(l)
        onDispose { player?.removeListener(l) }
    }
    LaunchedEffect(player) { while (true) { delay(500); tick++ } }
    val now = tick // every change redraws the screen
    val current = player?.currentMediaItem
    val pos = player?.currentPosition ?: 0L
    val dur = player?.duration?.takeIf { it > 0 } ?: 1L
    val part = (pos.toFloat() / dur).coerceIn(0f, 1f)
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(current?.mediaId) {
        Look.accent = accentOf(current?.let { artwork(context, it) })
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            key(now) {} // read here so play state updates while paused
            if (full && player != null && current != null) {
                BackHandler { full = false }
                Box {
                    FullPlayer(player, current, pos, dur, now, { queue = true }) { full = false }
                    if (queue) Queue(player, now) { queue = false }
                }
                return@Column
            }
            Library(player, songs, granted, current, now, onAsk, onChanged, Modifier.weight(1f))
            if (player != null && current != null) {
                LinearBar(part)
                Row(Modifier.background(MaterialTheme.colorScheme.surface).clickable { full = true }
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Title(current) }
                    Control(if (player.isPlaying) 1 else 0) { toggle(player) }
                    Spacer(Modifier.width(12.dp))
                    Control(3) { player.seekToNext() }
                }
            }
        }
    }
}

@Composable
fun Ic(icon: ImageVector, label: String, tint: Color = MaterialTheme.colorScheme.onSurface, onClick: () -> Unit) {
    IconButton(onClick) { Icon(icon, label, tint = tint) }
}

@Composable
fun Title(s: MediaItem, big: Boolean = false, color: Color = Color.Unspecified) {
    Text(s.mediaMetadata.title.toString(), color = color, maxLines = 1,
        overflow = TextOverflow.Ellipsis, fontSize = if (big) 24.sp else 16.sp,
        fontWeight = if (big) FontWeight.Bold else FontWeight.SemiBold)
    Text(s.mediaMetadata.artist.toString(), color = Dim, fontSize = if (big) 16.sp else 13.sp,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun LinearBar(part: Float) {
    Box(Modifier.fillMaxWidth().height(2.dp).background(MaterialTheme.colorScheme.outline)) {
        Box(Modifier.fillMaxWidth(part).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
    }
}

private fun toggle(p: Player) {
    if (p.isPlaying) p.pause() else {
        if (p.playbackState == Player.STATE_ENDED) p.seekTo(0)
        p.play()
    }
}

@Composable
private fun FullPlayer(p: Player, item: MediaItem, pos: Long, dur: Long, tick: Int, onQueue: () -> Unit, onClose: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    var sound by remember { mutableStateOf(false) }
    if (sound) SoundDialog(p) { sound = false }
    var lyrics by remember { mutableStateOf(false) }
    if (lyrics) Lyrics(item.mediaId, pos) { lyrics = false }
    val colors = MaterialTheme.colorScheme
    val track = colors.outline
    Column(Modifier.fillMaxSize()
        .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.35f), colors.background)))
        .verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Ic(Ikon.collapse, "Yza", onClick = onClose)
            Ic(Ikon.equalizer, "Ses") { sound = true }
            Ic(Ikon.lyrics, "Sözler") { lyrics = true }
            Ic(Ikon.queue, "Nobat", onClick = onQueue)
        }
        if (!Look.big) Cover(item, Modifier.fillMaxWidth().aspectRatio(1f),
            { p.seekToNextMediaItem() }, { p.seekToPreviousMediaItem() })
        Spacer(Modifier.height(20.dp))
        Title(item, big = true)
        val seed = item.mediaId.hashCode()
        Canvas(Modifier.fillMaxWidth().padding(top = 16.dp).height(48.dp).pointerInput(item.mediaId, dur) {
            detectTapGestures { p.seekTo((it.x / size.width * dur).toLong()) }
        }) {
            val step = size.width / 48
            for (i in 0 until 48) {
                val h = size.height * (0.25f + kotlin.random.Random(seed + i).nextFloat() * 0.75f)
                drawRect(if (i < pos * 48 / dur) accent else track,
                    Offset(i * step, (size.height - h) / 2), Size(step * 0.6f, h))
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text(time(pos), color = Dim); Text(time(dur), color = Dim)
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
            val big = if (Look.big) 112.dp else 64.dp
            Control(2, big) { p.seekToPrevious() }
            Control(if (p.isPlaying) 1 else 0, big) { toggle(p) }
            Control(3, big) { p.seekToNext() }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
            Ic(Ikon.shuffle, "Garyşyk", if (p.shuffleModeEnabled) accent else Dim) {
                p.shuffleModeEnabled = !p.shuffleModeEnabled
            }
            // repeatMode: 0 ýok, 1 birini, 2 hemmesini
            Ic(if (p.repeatMode == 1) Ikon.repeat_one else Ikon.repeat,
                "Gaýtalama", if (p.repeatMode == 0) Dim else accent) {
                p.repeatMode = (p.repeatMode + 1) % 3
            }
        }
    }
}

// 0 play, 1 pause, 2 previous, 3 next
@Composable
private fun Control(kind: Int, box: androidx.compose.ui.unit.Dp = 64.dp, onClick: () -> Unit) {
    val main = kind < 2
    val size = if (main) box else box * 0.8f
    val icon = listOf(Ikon.play, Ikon.pause,
        Ikon.previous, Ikon.next)[kind]
    Box(
        Modifier.size(size).shadow(8.dp, CircleShape)
            .background(if (main) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, listOf("Çal", "Duruz", "Öňki", "Indiki")[kind],
            Modifier.size(size * 0.5f), tint = if (main) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurface)
    }
}
