package tm.partsez.player

import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.*
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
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


fun time(ms: Long) = "%d:%02d".format(ms / 60000, ms / 1000 % 60)

private fun length(p: Player) = p.duration.takeIf { it > 0 } ?: 1L

// Diňe çagyran pleýer täzeden çyzylýar, bütin ekran däl
@Composable
private fun position(p: Player, tick: Int): Long {
    var pos by remember(p) { mutableLongStateOf(p.currentPosition) }
    LaunchedEffect(p, tick) { while (true) { pos = p.currentPosition; delay(500) } }
    return pos
}

@Composable
fun App(player: Player?, songs: List<MediaItem>, granted: Boolean, onChanged: () -> Unit, onAsk: () -> Unit) {
    var full by rememberSaveable { mutableStateOf(false) }
    var queue by rememberSaveable { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    DisposableEffect(player) {
        val l = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) { tick++ }
        }
        player?.addListener(l)
        onDispose { player?.removeListener(l) }
    }
    val now = tick // every change redraws the screen
    val current = player?.currentMediaItem
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(current?.mediaId) {
        Look.accent = accentOf(current?.let { artwork(context, it) })
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(Modifier.fillMaxSize()) {
                Library(player, songs, granted, current, now, onAsk, onChanged, Modifier.weight(1f))
                if (player != null && current != null) MiniPlayer(player, current, now) { full = true }
            }
            AnimatedVisibility(
                full && player != null && current != null,
                enter = slideInVertically { it }, exit = slideOutVertically { it }
            ) {
                if (player != null && current != null) {
                    BackHandler { full = false }
                    Surface(color = MaterialTheme.colorScheme.background) {
                        FullPlayer(player, songs, current, now, { queue = true }) { full = false }
                        if (queue) Queue(player, now) { queue = false }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPlayer(player: Player, item: MediaItem, tick: Int, onOpen: () -> Unit) {
    val pos = position(player, tick)
    val part = (pos.toFloat() / length(player)).coerceIn(0f, 1f)
    Column(Modifier.padding(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
        Row(Modifier.clickable(onClick = onOpen).pointerInput(player) {
            // Çepe: indiki, saga: öňki
            var total = 0f
            detectHorizontalDragGestures(
                onDragStart = { total = 0f },
                onDragEnd = {
                    if (total < -120) player.seekToNext()
                    else if (total > 120) player.seekToPreviousMediaItem()
                }
            ) { _, x -> total += x }
        }.padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center) {
                Disc(item, player.isPlaying, Modifier.size(56.dp))
                CircularProgressIndicator({ part }, Modifier.size(56.dp), strokeWidth = 2.dp)
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Title(item) }
            Control(if (player.isPlaying) 1 else 0, 56.dp) { toggle(player) }
            Spacer(Modifier.width(10.dp))
            Control(3, 56.dp) { player.seekToNext() }
        }
    }
}

@Composable
fun Ic(icon: ImageVector, label: String, tint: Color = MaterialTheme.colorScheme.onSurface, onClick: () -> Unit) {
    IconButton(onClick) { Icon(icon, tr(label), tint = tint) }
}

@Composable
fun Title(s: MediaItem, big: Boolean = false, color: Color = Color.Unspecified) {
    Text(named(s.mediaMetadata.title.toString()), translate = false, color = color, maxLines = 1,
        overflow = TextOverflow.Ellipsis, fontSize = if (big) 24.sp else 16.sp,
        fontWeight = if (big) FontWeight.Bold else FontWeight.SemiBold)
    Text(named(s.mediaMetadata.artist.toString()), translate = false, color = muted(), fontSize = if (big) 16.sp else 13.sp,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
}

private fun toggle(p: Player) {
    if (p.isPlaying) p.pause() else {
        if (p.playbackState == Player.STATE_ENDED) p.seekTo(0)
        p.play()
    }
}

@Composable
private fun FullPlayer(p: Player, songs: List<MediaItem>, item: MediaItem, tick: Int, onQueue: () -> Unit, onClose: () -> Unit) {
    val pos = position(p, tick)
    val dur = length(p)
    val accent = MaterialTheme.colorScheme.primary
    var sound by remember { mutableStateOf(false) }
    if (sound) SoundDialog(p) { sound = false }
    var lyrics by remember { mutableStateOf(false) }
    var eq by remember { mutableStateOf(false) }
    if (eq) EqScreen { eq = false }
    var menu by remember { mutableStateOf(false) }
    var styles by remember { mutableStateOf(false) }
    if (lyrics) Lyrics(item.mediaId, pos, { p.seekTo(it) }) { lyrics = false }
    val colors = MaterialTheme.colorScheme
    val track = colors.outline
    val context = androidx.compose.ui.platform.LocalContext.current
    val store = remember { Store(context) }
    var drag by remember { mutableFloatStateOf(0f) }
    val close by rememberUpdatedState(onClose)
    val top: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Ic(Ikon.collapse, "Yza", onClick = onClose)
            Row {
                Ic(Ikon.theme, "Gornus") { styles = true }
                Ic(Ikon.equalizer, "Ekwalayzer") { eq = true }
                Ic(Ikon.more, "Menyu") { menu = true }
            }
        }
    }
    val badge: @Composable () -> Unit = { SleepBadge { sound = true } }
    val cover: @Composable (Modifier) -> Unit = { m ->
        Box(m.padding(8.dp), Alignment.Center) {
            when (Look.style) {
                1 -> Vinyl(item, p.isPlaying, Modifier.aspectRatio(1f))
                2 -> Cassette(item, p.isPlaying, Modifier.aspectRatio(1.2f))
                else -> Cover(item, Modifier.aspectRatio(1f),
                    { p.seekToNextMediaItem() }, { p.seekToPreviousMediaItem() })
            }
        }
    }
    val controls: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Title(item, big = true) }
            val liked = item.mediaId in Look.favorites
            Ic(if (liked) Ikon.heart_filled else Ikon.heart, if (liked) "Halanlarymdan aýyr" else "Halanlaryma goş",
                if (liked) accent else colors.onSurface) {
                Look.favorites =
                    if (liked) Look.favorites - item.mediaId else Look.favorites + item.mediaId
                store.favorites = Look.favorites
            }
        }
        val wave by produceState<List<Float>?>(null, item.mediaId) {
            value = null
            value = waveform(context, item)
        }
        var scrub by remember(item.mediaId) { mutableStateOf<Float?>(null) }
        val shown = scrub ?: (pos.toFloat() / dur).coerceIn(0f, 1f)
        val seekLabel = tr("Aýdymyň ýeri")
        Canvas(Modifier.fillMaxWidth().padding(top = 12.dp).height(48.dp)
            .semantics {
                contentDescription = seekLabel
                progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..1f)
                setProgress { p.seekTo((it * dur).toLong()); true }
            }
            .pointerInput(item.mediaId, dur) {
                detectTapGestures { p.seekTo((it.x / size.width * dur).toLong()) }
            }
            .pointerInput(item.mediaId, dur) {
                detectHorizontalDragGestures(
                    onDragStart = { scrub = (it.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = { scrub?.let { p.seekTo((it * dur).toLong()) }; scrub = null },
                    onDragCancel = { scrub = null }
                ) { change, _ -> scrub = (change.position.x / size.width).coerceIn(0f, 1f) }
            }) {
            val step = size.width / 48
            for (i in 0 until 48) {
                val level = wave?.getOrNull(i) ?: 0f
                val h = size.height * (0.12f + level * 0.88f)
                drawRect(if (i < shown * 48) accent else track,
                    Offset(i * step, (size.height - h) / 2), Size(step * 0.6f, h))
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text(time((shown * dur).toLong()), color = muted()); Text(time(dur), color = muted())
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
            val big = if (!Look.big) 72.dp else if (LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp) 88.dp else 112.dp
            Control(2, big) { p.seekToPrevious() }
            Control(if (p.isPlaying) 1 else 0, big) { toggle(p) }
            Control(3, big) { p.seekToNext() }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
            Ic(Ikon.shuffle, if (p.shuffleModeEnabled) "Garyşyk açyk" else "Garyşyk öçük", if (p.shuffleModeEnabled) accent else muted()) {
                p.shuffleModeEnabled = !p.shuffleModeEnabled
            }
            // repeatMode: 0 ýok, 1 birini, 2 hemmesini
            Ic(if (p.repeatMode == 1) Ikon.repeat_one else Ikon.repeat,
                listOf("Gaýtalama ýok", "Birini gaýtala", "Hemmesini gaýtala")[p.repeatMode], if (p.repeatMode == 0) muted() else accent) {
                p.repeatMode = (p.repeatMode + 1) % 3
            }
            Ic(Ikon.queue, "Nobat", onClick = onQueue)
        }
    }
    if (styles) Styles(item) { styles = false }
    if (menu) PlayerMenu(p, songs, item, { sound = true }, { lyrics = true }) { menu = false }
    BoxWithConstraints(Modifier.fillMaxSize()
        .offset { IntOffset(0, drag.toInt()) }
        .pointerInput(Unit) {
            // Aşak süýşürip ýapmak
            detectVerticalDragGestures(
                onDragEnd = { if (drag > 250) close() else drag = 0f },
                onDragCancel = { drag = 0f }
            ) { _, y -> drag = (drag + y).coerceAtLeast(0f) }
        }
        .background(colors.background)
        .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.35f), colors.background)))
        .padding(horizontal = 20.dp, vertical = 8.dp)) {
        if (maxWidth > maxHeight) Row(Modifier.fillMaxSize()) {
            cover(Modifier.weight(1f).fillMaxHeight())
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) { top(); badge(); controls() }
        } else Column(Modifier.fillMaxSize()) {
            top(); badge(); cover(Modifier.weight(1f).fillMaxWidth()); controls()
        }
    }
}

// Uky taýmeri işleýän bolsa pleýerde görünýär
@Composable
private fun SleepBadge(onClick: () -> Unit) {
    if (Sound.sleepAt <= 0 && !Sound.sleepEnd) return
    var now by remember { mutableLongStateOf(android.os.SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) { while (true) { now = android.os.SystemClock.elapsedRealtime(); delay(500) } }
    TextButton(onClick, Modifier.fillMaxWidth()) {
        Icon(Ikon.timer, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(if (Sound.sleepEnd) "Aýdym gutarýança" else time((Sound.sleepAt - now).coerceAtLeast(0)))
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
        Icon(icon, tr(listOf("Çal", "Duruz", "Öňki", "Indiki")[kind]),
            Modifier.size(size * 0.5f), tint = if (main) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurface)
    }
}
