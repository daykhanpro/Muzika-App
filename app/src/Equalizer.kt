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

private val eqPresets = listOf(
    "Adaty" to listOf(0, 0, 0, 0, 0), "Klassika" to listOf(4, 3, -1, 3, 3), "Tans" to listOf(5, 2, 1, 3, 1),
    "Folk" to listOf(3, 1, 0, 2, -1), "Metal" to listOf(4, 1, 5, 3, 0), "Hip-hop" to listOf(5, 3, 0, 1, 3),
    "Jaz" to listOf(4, 2, -2, 2, 4), "Pop" to listOf(-1, 2, 4, 2, -1), "Rok" to listOf(5, 2, -2, 2, 4)
)

@Composable
fun EqScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var on by remember { mutableStateOf(!store.flag("eqoff")) }
    var redraw by remember { mutableIntStateOf(0) }
    Screen("Ekwalaýzer", onClose) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            SwitchLine("Isletmek", on) { on = !on; store.setFlag("eqoff", !on); Sound.enable(on) }
            val e = Sound.equalizer
            if (e == null) Text("Bu telefonda ekwalayzer yok", color = muted())
            else {
                redraw
                val min = e.bandLevelRange[0].toInt()
                val max = e.bandLevelRange[1].toInt()
                val bands = 0 until e.numberOfBands.toInt()
                fun level(i: Int) = e.getBandLevel(i.toShort()).toInt()
                fun set(i: Int, v: Int) { e.setBandLevel(i.toShort(), v.toShort()); store.setLevel("eq$i", v); redraw++ }
                fun target(i: Int, g: List<Int>): Int {
                    val hz = e.getCenterFreq(i.toShort()) / 1000
                    val zone = when { hz < 150 -> 0; hz < 500 -> 1; hz < 2000 -> 2; hz < 6000 -> 3; else -> 4 }
                    return (g[zone] * 100).coerceIn(min, max)
                }
                eqPresets.chunked(3).forEach { row ->
                    Row(Modifier.padding(bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
                        row.forEach { (name, g) ->
                            val sel = bands.all { level(it) == target(it, g) }
                            Box(Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(14.dp))
                                .background(if (sel) Color(0xFF8E3BE8) else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { bands.forEach { set(it, target(it, g)) } }, Alignment.Center) {
                                Text(name, color = if (sel) Color.White else Color.Unspecified)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                    bands.forEach { i ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            val part = (level(i) - min).toFloat() / (max - min)
                            Canvas(Modifier.fillMaxWidth().height(200.dp).pointerInput(i) {
                                detectTapGestures { set(i, (max - it.y / size.height * (max - min)).toInt().coerceIn(min, max)) }
                            }.pointerInput(i) {
                                detectVerticalDragGestures { c, _ -> set(i, (max - c.position.y / size.height * (max - min)).toInt().coerceIn(min, max)) }
                            }) {
                                val x = size.width / 2
                                val y = size.height * (1 - part)
                                drawLine(Color.Gray, Offset(x, 0f), Offset(x, size.height), 10f, StrokeCap.Round)
                                drawLine(Color(0xFF6C00CC), Offset(x, y), Offset(x, size.height), 10f, StrokeCap.Round)
                                drawCircle(Color(0xFF6C00CC), 12.dp.toPx(), Offset(x, y))
                            }
                            Text("${e.getCenterFreq(i.toShort()) / 1000}Hz", color = muted(), fontSize = 11.sp)
                            Text("${level(i) / 100}", fontSize = 12.sp)
                        }
                    }
                }
            }
            Row {
                Knob("Bas", "bass", store, Modifier.weight(1f)) { Sound.bass?.setStrength(it) }
                Knob("Gurşap alyjy ses", "wide", store, Modifier.weight(1f)) { Sound.wide?.setStrength(it) }
            }
        }
    }
}

@Composable
private fun Knob(name: String, key: String, store: Store, modifier: Modifier, apply: (Short) -> Unit) {
    var v by remember { mutableFloatStateOf(store.level(key) / 1000f) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(120.dp).pointerInput(Unit) {
            detectDragGestures { change, drag ->
                change.consume()
                v = (v + (drag.x - drag.y) / 500f).coerceIn(0f, 1f)
                runCatching { apply((v * 1000).toInt().toShort()) }
                store.setLevel(key, (v * 1000).toInt())
            }
        }) {
            drawCircle(Color.Gray, size.width * 0.38f)
            val t = Math.toRadians(135.0 + 270.0 * v)
            val d = Offset(kotlin.math.cos(t).toFloat(), kotlin.math.sin(t).toFloat())
            drawLine(Color(0xFFB39DDB), center + d * (size.width * 0.2f), center + d * (size.width * 0.34f), 8f, StrokeCap.Round)
            drawArc(Color(0xFF7E57C2), 135f, 270f * v, false, style = androidx.compose.ui.graphics.drawscope.Stroke(8f))
        }
        Text(name, color = muted())
    }
}
