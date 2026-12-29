package tm.partsez.player

import android.app.Activity
import android.app.RecoverableSecurityException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem

private fun uri(s: MediaItem): Uri = s.requestMetadata.mediaUri!!
private fun folder(s: MediaItem) = s.mediaMetadata.extras?.getString("folder").orEmpty()

fun visible(songs: List<MediaItem>, store: Store): List<MediaItem> {
    val hidden = store.hidden
    val short = store.hideShort
    return songs.filter {
        folder(it) !in hidden && !(short && (it.mediaMetadata.durationMs ?: 0) < 30_000)
    }
}

fun share(context: Context, songs: List<MediaItem>) {
    if (songs.isEmpty()) return
    val uris = ArrayList(songs.map { uri(it) })
    val clip = ClipData.newRawUri("", uris[0])
    uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
    val send = Intent(Intent.ACTION_SEND_MULTIPLE).setType("audio/mpeg")
        .putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = clip
    context.startActivity(Intent.createChooser(send, "Paýlaş"))
}

@Composable
fun rememberDeleter(onDone: (Set<String>) -> Unit): (List<MediaItem>) -> Unit {
    val resolver = LocalContext.current.contentResolver
    var pending by remember { mutableStateOf(emptyList<MediaItem>()) }
    var retry by remember { mutableIntStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        val ok = it.resultCode == Activity.RESULT_OK
        if (ok && Build.VERSION.SDK_INT >= 30) onDone(pending.map { s -> s.mediaId }.toSet())
        else if (ok) retry++ // Android 10: rugsatdan soň ýene synanyşýar
        else onDone(emptySet())
    }
    fun ask(sender: android.content.IntentSender) =
        launcher.launch(IntentSenderRequest.Builder(sender).build())
    fun legacy() {
        val gone = mutableSetOf<String>()
        for (s in pending) {
            try {
                resolver.delete(uri(s), null, null)
                gone += s.mediaId
            } catch (e: RecoverableSecurityException) {
                pending = pending.filter { it.mediaId !in gone }
                ask(e.userAction.actionIntent.intentSender)
                return
            }
        }
        onDone(gone)
    }
    LaunchedEffect(retry) { if (retry > 0) legacy() }
    var confirm by remember { mutableStateOf(false) }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false }, shape = RectangleShape,
        title = { Text("${pending.size} aýdym pozulsynmy?") },
        confirmButton = { TextButton({ confirm = false; legacy() }) { Text("Poz") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Ýok") } }
    )
    return { songs ->
        if (songs.isNotEmpty()) {
            pending = songs
            if (Build.VERSION.SDK_INT >= 30)
                ask(MediaStore.createDeleteRequest(resolver, songs.map { uri(it) }).intentSender)
            else confirm = true
        }
    }
}

@Composable
fun NameDialog(old: String, taken: List<String>, onClose: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(old) }
    val exists = name.trim() != old && name.trim() in taken
    AlertDialog(
        onDismissRequest = onClose, shape = RectangleShape,
        title = { Text("Pleýlistiň ady") },
        text = {
            TextField(name, { name = it }, singleLine = true, isError = exists,
                supportingText = { if (exists) Text("Bu at bilen pleýlist bar") })
        },
        confirmButton = {
            TextButton({ if (name.isNotBlank() && !exists) onSave(name.trim()) }) { Text("Ýatda sakla") }
        },
        dismissButton = { TextButton(onClose) { Text("Ýatyr") } }
    )
}

@Composable
fun PlaylistPicker(lists: List<String>, onClose: () -> Unit, onPick: (String) -> Unit) {
    var creating by remember { mutableStateOf(false) }
    if (creating) NameDialog("", lists, { creating = false }, onPick)
    else AlertDialog(
        onDismissRequest = onClose, shape = RectangleShape,
        title = { Text("Haýsy pleýliste?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                lists.forEach { n -> TextButton({ onPick(n) }) { Text(n) } }
            }
        },
        confirmButton = { TextButton({ creating = true }) { Text("+ Täze") } },
        dismissButton = { TextButton(onClose) { Text("Ýatyr") } }
    )
}

@Composable
fun Settings(store: Store, songs: List<MediaItem>, onChange: () -> Unit, onClose: () -> Unit) {
    var short by remember { mutableStateOf(store.hideShort) }
    var hidden by remember { mutableStateOf(store.hidden) }
    val folders = remember(songs) { songs.map { folder(it) }.distinct().sorted() }

    var stats by remember { mutableStateOf(false) }
    if (stats) Stats(store, songs) { stats = false }

    @Composable
    fun Line(text: String, on: Boolean, toggle: () -> Unit) {
        Row(Modifier.fillMaxWidth().clickable { toggle(); onChange() }.padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(text, Modifier.weight(1f))
            Text(if (on) "■" else "□")
        }
    }
    AlertDialog(
        onDismissRequest = onClose, shape = RectangleShape,
        title = { Text("Sazlamalar") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Line("Ýagty tema", Look.light) {
                    Look.light = !Look.light
                    store.setFlag("light", Look.light)
                }
                Line("AMOLED gara tema", Look.amoled) {
                    Look.amoled = !Look.amoled
                    store.setFlag("amoled", Look.amoled)
                }
                Row {
                    listOf("TM", "RU", "EN").forEachIndexed { i, name ->
                        TextButton({ Look.lang = i; store.setLevel("lang", i) }) {
                            Text(if (Look.lang == i) "■ $name" else name)
                        }
                    }
                }
                TextButton({ stats = true }) { Text("Statistika") }
                Line("Uly düwmeli režim", Look.big) {
                    Look.big = !Look.big
                    store.setFlag("big", Look.big)
                }
                Line("30 sekuntdan gysgalary gizle", short) { short = !short; store.hideShort = short }
                Text("Gizlenýän papkalar", color = MaterialTheme.colorScheme.primary)
                folders.forEach { f ->
                    Line(f, f in hidden) {
                        hidden = if (f in hidden) hidden - f else hidden + f
                        store.hidden = hidden
                    }
                }
            }
        },
        confirmButton = { TextButton(onClose) { Text("Ýap") } }
    )
}
