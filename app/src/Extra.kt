package tm.partsez.player

import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem

// Türkmen | rus | iňlis
private val words = """
Kitaphana|Библиотека|Library
Aýdymlar|Песни|Songs
Albomlar|Альбомы|Albums
Papkalar|Папки|Folders
Halanlarym|Избранное|Favorites
Täze|Новые|New
Soňky diňlenen|Недавние|Recent
Pleýlistler|Плейлисты|Playlists
Ady|Название|Title
Aýdymçy|Исполнитель|Artist
Sene|Дата|Date
Gözleg|Поиск|Search
Sazla|Настройки|Settings
Sazlamalar|Настройки|Settings
Yza|Назад|Back
Ýap|Закрыть|Close
Ses|Звук|Sound
Nobat|Очередь|Queue
Sözler|Текст|Lyrics
Garyşyk|Вперемешку|Shuffle
Gaýtalama ýok|Без повтора|No repeat
Birini gaýtala|Повтор одной|Repeat one
Hemmesini gaýtala|Повтор всех|Repeat all
Indiki çal|Играть следующей|Play next
Nobata goş|В очередь|Add to queue
Halanlaryma goş|В избранное|Add to favorites
Halanlarymdan aýyr|Убрать из избранного|Remove favorite
Saýla|Выбрать|Select
Pleýliste goş|В плейлист|Add to playlist
Paýlaş|Поделиться|Share
Telefondan poz|Удалить с телефона|Delete
Jaň sazy et|На звонок|Set as ringtone
Poz|Удалить|Delete
Ýatyr|Отмена|Cancel
Ýatda sakla|Сохранить|Save
Tizlik|Скорость|Speed
Uky taýmeri|Таймер сна|Sleep timer
Ýagty tema|Светлая тема|Light theme
Nobata goşuldy|Добавлено в очередь|Added to queue
Indiki bolup çalnar|Будет играть следующей|Will play next
Halanlara goşuldy|Добавлено в избранное|Added to favorites
Halanlardan aýryldy|Удалено из избранного|Removed from favorites
Pleýliste goşuldy|Добавлено в плейлист|Added to playlist
Pleýlist pozuldy|Плейлист удалён|Playlist deleted
Pleýlist pozulsynmy?|Удалить плейлист?|Delete playlist?
Bu at bilen pleýlist bar|Такой плейлист уже есть|This name already exists
Hemmesi|Все|All
Aýdymlara rugsat ber|Разрешить доступ|Allow access
Aýdymlara rugsat gerek|Нужен доступ к музыке|Music access needed
Telefondaky aýdymlary görkezmek üçin rugsat beriň|Разрешите доступ, чтобы видеть песни|Allow access to show your songs
Telefonyň sazlamalaryny aç|Открыть настройки телефона|Open phone settings
Başga söz bilen gözläň|Попробуйте другой запрос|Try another search
Aýdymyň ⋮ menýusyndan halanlaryňa goşuň|Добавьте через меню ⋮ песни|Add from the song's ⋮ menu
Aýdym diňläň, ol şu ýerde görner|Послушайте песню, и она появится здесь|Play a song and it will appear here
«+ Täze pleýlist» düwmesine basyň|Нажмите «+ Новый плейлист»|Tap “+ New playlist”
Aýdymyň ⋮ menýusyndan pleýliste goşuň|Добавьте в плейлист через меню ⋮|Add from the song's ⋮ menu
Telefona MP3 goşuň ýa-da Sazlamalarda süzgüçleri barlaň|Добавьте MP3 или проверьте фильтры|Add MP3 files or check filters
AMOLED gara tema|Чёрная тема AMOLED|AMOLED black
Uly düwmeli režim|Крупные кнопки|Big buttons
Statistika|Статистика|Statistics
30 sekuntdan gysgalary gizle|Скрыть короче 30 с|Hide under 30 s
Gizlenýän papkalar|Скрытые папки|Hidden folders
Aýdym ýok|Нет песен|No songs
Faýl saýla|Выбрать файл|Choose file
""".trim().lines().map { it.split("|") }.associateBy { it[0] }

fun tr(text: String) = words[text]?.get(Look.lang) ?: text

@Composable
fun Text(
    text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified, fontWeight: FontWeight? = null,
    maxLines: Int = Int.MAX_VALUE, overflow: TextOverflow = TextOverflow.Clip
) = androidx.compose.material3.Text(
    words[text]?.get(Look.lang) ?: text, modifier, color = color, fontSize = fontSize,
    fontWeight = fontWeight, maxLines = maxLines, overflow = overflow
)

fun setRingtone(context: Context, uri: Uri) {
    if (Settings.System.canWrite(context))
        RingtoneManager.setActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE, uri)
    else context.startActivity(
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
    )
}

@Composable
fun Stats(store: Store, songs: List<MediaItem>, onClose: () -> Unit) {
    val top = remember {
        songs.map { it to store.level("n:${it.mediaId}") }.filter { it.second > 0 }
            .sortedByDescending { it.second }.take(20)
    }
    AlertDialog(
        onDismissRequest = onClose, shape = RectangleShape,
        title = { Text("Statistika") },
        confirmButton = { TextButton(onClose) { Text("Ýap") } },
        text = {
            LazyColumn {
                itemsIndexed(top) { i, (s, n) ->
                    Text("${i + 1}. ${s.mediaMetadata.title} — $n", Modifier.padding(vertical = 6.dp))
                }
            }
        }
    )
}

private val stamp = Regex("""\[(\d+):(\d+(?:\.\d+)?)]""")

private fun parse(text: String) = text.lines().flatMap { line ->
    val words = line.replace(stamp, "").trim()
    stamp.findAll(line).map {
        (it.groupValues[1].toLong() * 60_000 + (it.groupValues[2].toDouble() * 1000).toLong()) to words
    }.toList()
}.sortedBy { it.first }

@Composable
fun Lyrics(id: String, pos: Long, onClose: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("lrc", Context.MODE_PRIVATE) }
    var file by remember(id) { mutableStateOf(prefs.getString(id, null)) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            prefs.edit().putString(id, uri.toString()).apply()
            file = uri.toString()
        }
    }
    val lines = remember(file) {
        runCatching {
            parse(context.contentResolver.openInputStream(Uri.parse(file))!!.bufferedReader().use { it.readText() })
        }.getOrDefault(emptyList())
    }
    val now = lines.indexOfLast { it.first <= pos }
    val state = rememberLazyListState()
    LaunchedEffect(now) { if (now > 2) state.animateScrollToItem(now - 2) }
    AlertDialog(
        onDismissRequest = onClose, shape = RectangleShape,
        title = { Text("Sözler") },
        confirmButton = { TextButton(onClose) { Text("Ýap") } },
        dismissButton = { TextButton({ pick.launch(arrayOf("*/*")) }) { Text("Faýl saýla") } },
        text = {
            LazyColumn(Modifier.height(320.dp), state) {
                itemsIndexed(lines) { i, line ->
                    Text(line.second, Modifier.padding(vertical = 6.dp),
                        if (i == now) MaterialTheme.colorScheme.primary else Color.Gray)
                }
            }
        }
    )
}
