package tm.partsez.player

import androidx.compose.ui.semantics.*
import android.content.Context
import android.graphics.Bitmap
import android.util.Size
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val Lime = Color(0xFFC6FF00)

// Ikinji derejeli ýazgy: iki temada hem aňsat okalýar
@Composable
fun muted() = MaterialTheme.colorScheme.onSurfaceVariant

object Look {
    var accent by mutableStateOf(Lime)
    var amoled by mutableStateOf(false)
    var style by mutableIntStateOf(0)
    var big by mutableStateOf(false)
    var lang by mutableIntStateOf(0)
    var light by mutableStateOf(false)
    var theme by mutableIntStateOf(0)
    var loading by mutableStateOf(true)
    var favorites by mutableStateOf(emptySet<String>())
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
    // first: ýükleme gutardymy, second: surat
    val art by produceState(false to null as Bitmap?, item.mediaId) {
        value = false to null
        value = true to artwork(context, item)
    }
    val accent = MaterialTheme.colorScheme.primary
    // Cover barmaga eýerip süýşýär
    val shift = remember(item.mediaId) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val label = tr("Aýdymyň suraty")
    val box = modifier.semantics { contentDescription = label }.pointerInput(item.mediaId) {
        detectHorizontalDragGestures(
            onDragEnd = {
                scope.launch {
                    val width = size.width.toFloat()
                    val value = shift.value
                    if (kotlin.math.abs(value) > width / 4) {
                        shift.animateTo(if (value < 0) -width else width, tween(150))
                        if (value < 0) onNext() else onPrevious()
                        kotlinx.coroutines.delay(150)
                    }
                    shift.animateTo(0f)
                }
            },
            onDragCancel = { scope.launch { shift.animateTo(0f) } }
        ) { _, x -> scope.launch { shift.snapTo(shift.value + x) } }
    }.graphicsLayer {
        translationX = shift.value
        rotationZ = shift.value / size.width * 5f
        alpha = 1f - (kotlin.math.abs(shift.value) / size.width * 0.6f).coerceAtMost(0.6f)
    }.clip(RoundedCornerShape(20.dp))
    val (done, bitmap) = art
    if (bitmap != null) Image(bitmap.asImageBitmap(), null, box, contentScale = ContentScale.Crop)
    else if (done) Placeholder(box)
    else Box(box.background(MaterialTheme.colorScheme.surfaceVariant))
}

// Cover ýok bolsa: ýumşak gradient we nota
@Composable
fun Placeholder(modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier.background(Brush.linearGradient(
            listOf(colors.primary.copy(alpha = 0.55f), colors.surfaceVariant))),
        contentAlignment = Alignment.Center
    ) { Icon(Ikon.music, null, Modifier.fillMaxSize(0.4f), colors.onSurface) }
}

private val thumbs = object : android.util.LruCache<String, Bitmap>(16 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap) = value.byteCount
}

@Composable
fun Thumb(item: MediaItem, modifier: Modifier, px: Int = 160) {
    val context = LocalContext.current
    val key = "${item.mediaId}@$px"
    val art by produceState(thumbs.get(key).let { (it != null) to it }, key) {
        val cached = thumbs.get(key)
        value = (cached != null) to cached
        value = true to (cached ?: withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.loadThumbnail(
                    item.requestMetadata.mediaUri!!, Size(px, px), null)
            }.getOrNull()
        }?.also { thumbs.put(key, it) })
    }
    val shape = modifier.clip(RoundedCornerShape(12.dp))
    val (done, bitmap) = art
    if (bitmap != null) Image(bitmap.asImageBitmap(), null, shape, contentScale = ContentScale.Crop)
    else if (done) Placeholder(shape)
    else Box(shape.background(MaterialTheme.colorScheme.surfaceVariant))
}

@Composable
fun rowHeight() = 64.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)

@Composable
fun Bars(playing: Boolean, modifier: Modifier, color: Color = MaterialTheme.colorScheme.primary) {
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
