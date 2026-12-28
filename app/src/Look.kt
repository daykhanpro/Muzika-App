package tm.partsez.player

import android.content.Context
import android.graphics.Bitmap
import android.util.Size
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val Lime = Color(0xFFC6FF00)

object Look {
    var accent by mutableStateOf(Lime)
    var amoled by mutableStateOf(false)
    var big by mutableStateOf(false)
    var lang by mutableIntStateOf(0)
}

suspend fun artwork(context: Context, item: MediaItem): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.loadThumbnail(item.requestMetadata.mediaUri!!, Size(600, 600), null)
    }.getOrNull()
}

// Iň "janly" pikselleriň ortaça reňki; ak-gara suratda limon reňki galýar
fun accentOf(b: Bitmap?): Color {
    if (b == null) return Lime
    var r = 0; var g = 0; var bl = 0; var n = 0
    val hsv = FloatArray(3)
    for (x in 0 until 24) for (y in 0 until 24) {
        val c = b.getPixel(x * b.width / 24, y * b.height / 24)
        android.graphics.Color.colorToHSV(c, hsv)
        if (hsv[1] > 0.35f && hsv[2] > 0.35f) {
            r += android.graphics.Color.red(c); g += android.graphics.Color.green(c)
            bl += android.graphics.Color.blue(c); n++
        }
    }
    if (n < 20) return Lime
    android.graphics.Color.RGBToHSV(r / n, g / n, bl / n, hsv)
    hsv[1] = hsv[1].coerceIn(0.4f, 0.8f)
    hsv[2] = 1f
    return Color(android.graphics.Color.HSVToColor(hsv))
}

@Composable
fun Cover(item: MediaItem, modifier: Modifier, onNext: () -> Unit, onPrevious: () -> Unit) {
    val context = LocalContext.current
    val art by produceState<Bitmap?>(null, item.mediaId) { value = null; value = artwork(context, item) }
    val accent = MaterialTheme.colorScheme.primary
    val box = modifier.background(MaterialTheme.colorScheme.surface).pointerInput(item.mediaId) {
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = { if (total < -120) onNext() else if (total > 120) onPrevious() }
        ) { _, x -> total += x }
    }
    val bitmap = art
    if (bitmap != null) Image(bitmap.asImageBitmap(), null, box, contentScale = ContentScale.Crop)
    else Canvas(box) {
        val random = kotlin.random.Random(item.mediaId.hashCode())
        val cell = size.width / 6
        for (x in 0 until 6) for (y in 0 until 6) {
            val color = accent.copy(alpha = random.nextFloat() * 0.8f)
            val at = Offset(x * cell, y * cell)
            if (random.nextBoolean())
                drawRect(color, at, androidx.compose.ui.geometry.Size(cell, cell))
            else drawLine(color, at, at + Offset(cell, cell), 6.dp.toPx())
        }
    }
}

@Composable
fun Bars(playing: Boolean, modifier: Modifier) {
    val color = MaterialTheme.colorScheme.primary
    val move = if (playing) rememberInfiniteTransition(label = "eq").animateFloat(
        0f, 6.283f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "eq"
    ).value else 0f
    Canvas(modifier.size(18.dp)) {
        for (i in 0 until 3) {
            val h = size.height * (0.6f + 0.4f * kotlin.math.sin(move + i * 2f))
            drawRect(color, Offset(i * size.width / 3, size.height - h),
                androidx.compose.ui.geometry.Size(size.width / 5, h))
        }
    }
}
