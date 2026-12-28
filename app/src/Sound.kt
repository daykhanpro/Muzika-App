package tm.partsez.player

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
import androidx.compose.ui.graphics.RectangleShape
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
    var equalizer: Equalizer? = null
    var bass: BassBoost? = null

    // Käbir telefonlar effektleri goldamaýar, şonuň üçin runCatching
    fun attach(session: Int, store: Store) {
        smooth = !store.flag("nofade")
        equalizer = runCatching { Equalizer(0, session).apply { enabled = true } }.getOrNull()
        bass = runCatching { BassBoost(0, session).apply { enabled = true } }.getOrNull()
        equalizer?.let { e ->
            for (i in 0 until e.numberOfBands)
                runCatching { e.setBandLevel(i.toShort(), store.level("eq$i").toShort()) }
        }
        runCatching { bass?.setStrength(store.level("bass").toShort()) }
    }

    fun release() {
        equalizer?.release(); bass?.release()
        equalizer = null; bass = null
        a = -1; b = -1; sleepAt = 0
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
            if (left <= 0) { Sound.sleepAt = 0; raw.pause() }
        }
        raw.volume = volume
        if (pausing && fade == 0f) { pausing = false; raw.pause() }
    }
}

@Composable
private fun SquareSlider(value: Float, onChange: (Float) -> Unit) {
    val color = MaterialTheme.colorScheme.primary
    val change by rememberUpdatedState(onChange)
    Canvas(Modifier.fillMaxWidth().height(28.dp)
        .pointerInput(Unit) { detectTapGestures { change((it.x / size.width).coerceIn(0f, 1f)) } }
        .pointerInput(Unit) {
            detectHorizontalDragGestures { c, _ -> change((c.position.x / size.width).coerceIn(0f, 1f)) }
        }) {
        val y = size.height / 2
        drawRect(Color(0xFF3A3A3A), topLeft = androidx.compose.ui.geometry.Offset(0f, y - 3f),
            size = Size(size.width, 6f))
        drawRect(color, topLeft = androidx.compose.ui.geometry.Offset(value * (size.width - 24f), 0f),
            size = Size(24f, size.height))
    }
}

@Composable
private fun Choice(text: String, on: Boolean, onClick: () -> Unit) {
    Text(text, Modifier.clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp),
        if (on) MaterialTheme.colorScheme.primary else Color.Gray)
}

@Composable
fun SoundDialog(p: Player, onClose: () -> Unit) {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var speed by remember { mutableFloatStateOf(p.playbackParameters.speed) }
    var sleep by remember { mutableIntStateOf(-1) }
    var smooth by remember { mutableStateOf(Sound.smooth) }
    var redraw by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onClose, shape = RectangleShape,
        title = { Text("Ses") },
        confirmButton = { TextButton(onClose) { Text("Ýap") } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Tizlik")
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach {
                        Choice("${it}x", speed == it) { speed = it; p.setPlaybackSpeed(it) }
                    }
                }
                Text(if (Sound.sleepAt > 0) "Uky taýmeri (işleýär)" else "Uky taýmeri")
                Row {
                    listOf(0, 15, 30, 60).forEach {
                        Choice(if (it == 0) "Öçük" else "$it min", sleep == it) {
                            sleep = it
                            Sound.sleepAt = if (it == 0) 0 else SystemClock.elapsedRealtime() + it * 60_000L
                        }
                    }
                }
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
                Choice(if (smooth) "■ Ýumşak geçiş" else "□ Ýumşak geçiş", smooth) {
                    smooth = !smooth; Sound.smooth = smooth; store.setFlag("nofade", !smooth)
                }
                Sound.equalizer?.let { e ->
                    redraw // süýşürgiç üýtgände täzeden çyzýar
                    val (min, max) = e.bandLevelRange.let { it[0].toInt() to it[1].toInt() }
                    for (i in 0 until e.numberOfBands) {
                        val band = i.toShort()
                        Text("${e.getCenterFreq(band) / 1000} Hz")
                        key(redraw) {}
                        SquareSlider((e.getBandLevel(band) - min).toFloat() / (max - min)) {
                            val level = (min + it * (max - min)).toInt()
                            e.setBandLevel(band, level.toShort()); store.setLevel("eq$i", level); redraw++
                        }
                    }
                } ?: Text("Bu telefonda ekwalaýzer ýok", color = Color.Gray)
                if (Sound.bass != null) {
                    var bass by remember { mutableFloatStateOf(store.level("bass") / 1000f) }
                    Text("Bas")
                    SquareSlider(bass) {
                        bass = it
                        Sound.bass?.setStrength((it * 1000).toInt().toShort())
                        store.setLevel("bass", (it * 1000).toInt())
                    }
                }
            }
        }
    )
}
