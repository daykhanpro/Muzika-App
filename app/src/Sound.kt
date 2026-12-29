package tm.partsez.player

import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.delay
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.os.SystemClock
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player

object Sound {
    var a by mutableLongStateOf(-1L)
    var b by mutableLongStateOf(-1L)
    var sleepAt by mutableLongStateOf(0L)
    var smooth = true
    var sleepEnd by mutableStateOf(false)
    var sleepMin by mutableIntStateOf(0)
    var equalizer: Equalizer? = null
    var bass: BassBoost? = null
    var wide: android.media.audiofx.Virtualizer? = null

    // Käbir telefonlar effektleri goldamaýar, şonuň üçin runCatching
    fun attach(session: Int, store: Store) {
        smooth = !store.flag("nofade")
        equalizer = runCatching { Equalizer(0, session).apply { enabled = true } }.getOrNull()
        bass = runCatching { BassBoost(0, session).apply { enabled = true } }.getOrNull()
        wide = runCatching { android.media.audiofx.Virtualizer(0, session) }.getOrNull()
        runCatching { wide?.setStrength(store.level("wide").toShort()) }
        enable(!store.flag("eqoff"))
        equalizer?.let { e ->
            for (i in 0 until e.numberOfBands)
                runCatching { e.setBandLevel(i.toShort(), store.level("eq$i").toShort()) }
        }
        runCatching { bass?.setStrength(store.level("bass").toShort()) }
    }

    fun enable(on: Boolean) {
        runCatching { equalizer?.enabled = on }
        runCatching { bass?.enabled = on }
        runCatching { wide?.enabled = on }
    }

    fun release() {
        wide?.release(); wide = null
        equalizer?.release(); bass?.release()
        equalizer = null; bass = null
        a = -1; b = -1; sleepAt = 0; sleepMin = 0; sleepEnd = false
    }
}

// Pauza we dowam etmek ses kem-kemden üýtgär ýaly
class FadePlayer(private val raw: Player) : ForwardingPlayer(raw) {
    private var pausing = false
    private var fade = 1f

    override fun play() {
        pausing = false
        if (!raw.playWhenReady && Sound.smooth) fade = 0f
        super.play()
    }
    override fun pause() {
        if (raw.isPlaying && Sound.smooth) pausing = true else super.pause()
    }
    override fun setPlayWhenReady(playWhenReady: Boolean) = if (playWhenReady) play() else pause()

    fun step() {
        if (!raw.isPlaying) {
            if (pausing) { pausing = false; raw.pause() }
            return
        }
        val pos = raw.currentPosition
        if (Sound.a >= 0 && Sound.b > Sound.a && pos >= Sound.b) raw.seekTo(Sound.a)
        fade = (fade + if (pausing) -0.17f else 0.17f).coerceIn(0f, 1f)
        var volume = fade
        if (Sound.smooth) {
            if (raw.duration > 0) volume *= (minOf(pos, raw.duration - pos) / 800f).coerceIn(0.1f, 1f)
        }
        if (Sound.sleepAt > 0) {
            val left = Sound.sleepAt - SystemClock.elapsedRealtime()
            volume *= (left / 10_000f).coerceIn(0f, 1f)
            if (left <= 0) { Sound.sleepAt = 0; Sound.sleepMin = 0; raw.pause() }
        }
        raw.volume = volume
        if (pausing && fade == 0f) { pausing = false; raw.pause() }
    }
}

@Composable
private fun SquareSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    val color = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outline
    val change by rememberUpdatedState(onChange)
    Canvas(Modifier.fillMaxWidth().height(28.dp)
        .semantics {
            contentDescription = label
            progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f)
            setProgress { change(it.coerceIn(0f, 1f)); true }
        }
        .pointerInput(Unit) { detectTapGestures { change((it.x / size.width).coerceIn(0f, 1f)) } }
        .pointerInput(Unit) {
            detectHorizontalDragGestures { c, _ -> change((c.position.x / size.width).coerceIn(0f, 1f)) }
        }) {
        val y = size.height / 2
        drawRect(track, topLeft = androidx.compose.ui.geometry.Offset(0f, y - 3f),
            size = Size(size.width, 6f))
        drawRect(color, topLeft = androidx.compose.ui.geometry.Offset(value * (size.width - 24f), 0f),
            size = Size(24f, size.height))
    }
}

// Hz boýunça 5 zolak: pes, pes-orta, orta, ýokary-orta, ýokary (dB)
private val presets = listOf(
    "Tekiz" to listOf(0, 0, 0, 0, 0), "Bas" to listOf(6, 4, 0, 0, 0),
    "Rok" to listOf(5, 2, -2, 2, 4), "Pop" to listOf(-1, 2, 4, 2, -1), "Wokal" to listOf(-3, 0, 4, 3, 0)
)

@Composable
fun SoundDialog(p: Player, onClose: () -> Unit) {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var speed by remember { mutableFloatStateOf(p.playbackParameters.speed) }
    var smooth by remember { mutableStateOf(Sound.smooth) }
    var redraw by remember { mutableIntStateOf(0) }
    var bass by remember { mutableFloatStateOf(store.level("bass") / 1000f) }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) { while (true) { now = SystemClock.elapsedRealtime(); delay(500) } }

    fun setBass(v: Float) {
        bass = v
        runCatching { Sound.bass?.setStrength((v * 1000).toInt().toShort()) }
        store.setLevel("bass", (v * 1000).toInt())
    }

    Screen("Ses", onClose) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("Tizlik")
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach {
                    Choice("${it}x", speed == it) { speed = it; p.setPlaybackSpeed(it) }
                }
            }
            Text("Uky taýmeri")
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                listOf(0, 15, 30, 60).forEach {
                    Choice(if (it == 0) "Öçük" else "$it ${tr("min")}", Sound.sleepMin == it && !Sound.sleepEnd) {
                        Sound.sleepEnd = false
                        Sound.sleepMin = it
                        now = SystemClock.elapsedRealtime()
                        Sound.sleepAt = if (it == 0) 0 else now + it * 60_000L
                    }
                }
            }
            Choice("Aýdym gutarýança", Sound.sleepEnd) {
                Sound.sleepEnd = !Sound.sleepEnd; Sound.sleepAt = 0; Sound.sleepMin = 0
            }
            if (Sound.sleepAt > 0) Text("${tr("Galan wagt")}: ${time((Sound.sleepAt - now).coerceAtLeast(0))}",
                color = MaterialTheme.colorScheme.primary)
            val ab = when {
                Sound.a < 0 -> "A nokadyny belle"
                Sound.b < 0 -> "B nokadyny belle"
                else -> "A–B öçür"
            }
            Choice(ab, Sound.a >= 0) {
                val pos = p.currentPosition
                when {
                    Sound.a < 0 -> Sound.a = pos
                    Sound.b < 0 && pos > Sound.a + 1000 -> Sound.b = pos
                    else -> { Sound.a = -1; Sound.b = -1 }
                }
            }
            SwitchLine("Ýumşak geçiş", smooth) {
                smooth = !smooth; Sound.smooth = smooth; store.setFlag("nofade", !smooth)
            }
        }
    }
}
