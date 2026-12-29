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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.media3.common.MediaItem
import androidx.media3.common.Player

@Composable
private fun spin(playing: Boolean): Float {
    val angle = remember { Animatable(0f) }
    LaunchedEffect(playing) {
        if (playing) while (true) {
            angle.animateTo(angle.value + 360f, tween(6000, easing = LinearEasing))
        }
    }
    return angle.value
}

@Composable
fun Disc(item: MediaItem, playing: Boolean, modifier: Modifier) {
    val angle = spin(playing)
    BoxWithConstraints(modifier.graphicsLayer { rotationZ = angle }.background(Color(0xFF151515), CircleShape), Alignment.Center) {
        Thumb(item, Modifier.size(maxWidth * 0.6f).clip(CircleShape), 400)
    }
}

@Composable
fun Vinyl(item: MediaItem, playing: Boolean, modifier: Modifier) {
    Box(modifier) {
        Disc(item, playing, Modifier.fillMaxSize().padding(8.dp))
        Canvas(Modifier.fillMaxSize()) {
            val a = Offset(size.width * 0.93f, size.height * 0.08f)
            drawCircle(Color.White, size.width * 0.035f, a)
            drawLine(Color.White, a, Offset(size.width * if (playing) 0.78f else 0.95f, size.height * 0.46f), 8f, StrokeCap.Round)
        }
    }
}

@Composable
fun Cassette(item: MediaItem, playing: Boolean, modifier: Modifier) {
    val angle = spin(playing)
    Box(modifier.clip(RoundedCornerShape(24.dp)).background(Color(0xFF55555A)).padding(20.dp)) {
        Thumb(item, Modifier.fillMaxSize(), 600)
        Canvas(Modifier.fillMaxSize()) {
            for (x in listOf(0.22f, 0.78f)) {
                val c = Offset(size.width * x, size.height * 0.55f)
                val r = size.width * 0.11f
                drawCircle(Color(0xDD222222), r, c)
                for (k in 0 until 6) {
                    val t = Math.toRadians(angle * 2.0 + k * 60)
                    drawLine(Color.White, c, c + Offset(kotlin.math.cos(t).toFloat(), kotlin.math.sin(t).toFloat()) * (r * 0.7f), 6f)
                }
            }
        }
    }
}

@Composable
fun Styles(item: MediaItem, onClose: () -> Unit) {
    val context = LocalContext.current
    val store = remember { Store(context) }
    Screen("Pleyerin gornusi", onClose) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("Adaty", "Plastinka", "Kasseta").forEachIndexed { i, name ->
                Column(Modifier.weight(1f).clickable { Look.style = i; store.setLevel("style", i); onClose() },
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    val m = Modifier.fillMaxWidth().aspectRatio(1f)
                    when (i) {
                        1 -> Vinyl(item, false, m)
                        2 -> Cassette(item, false, m)
                        else -> Thumb(item, m, 400)
                    }
                    Text(name, color = if (Look.style == i) MaterialTheme.colorScheme.primary else Color.Unspecified)
                }
            }
        }
    }
}
