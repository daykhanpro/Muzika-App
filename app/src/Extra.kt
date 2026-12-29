package tm.partsez.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import android.content.Context
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
Näbelli|Неизвестно|Unknown
Yza|Назад|Back
Tema|Тема|Theme
Garaňky|Тёмная|Dark
Ýagty|Светлая|Light
Telefon bilen birmeňzeş|Как в системе|System default
Aýdym gutarýança|До конца песни|End of song
Jaň sazy goýuldy|Мелодия звонка установлена|Ringtone set
Rugsat berilmedi|Разрешение не выдано|Permission not granted
Jaň sazy goýlup bilinmedi|Не удалось установить мелодию|Could not set ringtone
Adyny üýtget|Переименовать|Rename
Pleýlisti poz|Удалить плейлист|Delete playlist
+ Täze pleýlist|+ Новый плейлист|+ New playlist
+ Täze|+ Новый|+ New
Pleýlistden aýyr|Убрать из плейлиста|Remove from playlist
Pleýliste|В плейлист|To playlist
Halanlara|В избранное|To favorites
Haýsy pleýliste?|В какой плейлист?|Which playlist?
Pleýlistiň ady|Название плейлиста|Playlist name
Ýok|Нет|No
aýdym pozulsynmy?|песен удалить?|songs: delete?
Arassala|Очистить|Clear
Menýu|Меню|Menu
Çal|Играть|Play
Duruz|Пауза|Pause
Öňki|Предыдущая|Previous
Indiki|Следующая|Next
Garyşyk açyk|Вперемешку: вкл|Shuffle on
Garyşyk öçük|Вперемешку: выкл|Shuffle off
Aýdymyň ýeri|Позиция|Seek position
Aýdymyň suraty|Обложка|Cover art
Nobatdan aýyr|Убрать из очереди|Remove from queue
Süýşürmek|Перетащить|Drag to reorder
Öçük|Выкл|Off
min|мин|min
Galan wagt|Осталось|Time left
A nokadyny belle|Отметить точку A|Set point A
B nokadyny belle|Отметить точку B|Set point B
A–B öçür|Сбросить A–B|Clear A–B
Ýumşak geçiş|Плавный переход|Smooth fade
Bas|Бас|Bass
Ekwalaýzer|Эквалайзер|Equalizer
Tekiz|Ровно|Flat
Rok|Рок|Rock
Pop|Поп|Pop
Wokal|Вокал|Vocal
Nola getir|Сбросить|Reset
Bu telefonda ekwalaýzer ýok|Эквалайзер не поддерживается|No equalizer on this phone
Heniz maglumat ýok|Пока нет данных|No data yet
Sözler faýly saýlanmady|Файл с текстом не выбран|No lyrics file chosen
Faýly okap bolmady|Не удалось прочитать файл|Could not read the file
""".trim().lines().map { it.split("|") }.associateBy { it[0] }

fun tr(text: String) = words[text]?.get(Look.lang) ?: text

// Aýdym, papka, pleýlist atlary terjime edilmeýär; diňe programmanyň "Näbelli" sözi terjime edilýär
fun named(name: String) = if (name == "Näbelli") tr(name) else name

@Composable
fun Text(
    text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified, fontWeight: FontWeight? = null,
    maxLines: Int = Int.MAX_VALUE, overflow: TextOverflow = TextOverflow.Clip,
    translate: Boolean = true
) = androidx.compose.material3.Text(
    if (translate) tr(text) else text, modifier, color = color, fontSize = fontSize,
    fontWeight = fontWeight, maxLines = maxLines, overflow = overflow
)

// Rugsat ýok bolsa sorap, gaýdyp gelende özi goýýar we netijesini habar berýär
@Composable
fun rememberRingtone(): (Uri) -> Unit {
    val context = LocalContext.current
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    fun say(text: String) =
        android.widget.Toast.makeText(context, tr(text), android.widget.Toast.LENGTH_SHORT).show()
    fun set(uri: Uri) = say(runCatching {
        RingtoneManager.setActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE, uri)
    }.fold({ "Jaň sazy goýuldy" }, { "Jaň sazy goýlup bilinmedi" }))
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        pending?.let { if (Settings.System.canWrite(context)) set(Uri.parse(it)) else say("Rugsat berilmedi") }
        pending = null
    }
    return { uri ->
        if (Settings.System.canWrite(context)) set(uri) else {
            pending = uri.toString()
            ask.launch(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}")))
        }
    }
}

@Composable
fun Screen(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        val light = Look.light
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.let {
                val bars = WindowCompat.getInsetsController(it, view)
                bars.isAppearanceLightStatusBars = light
                bars.isAppearanceLightNavigationBars = light
            }
        }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.safeDrawingPadding().padding(horizontal = 16.dp)) {
                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Ic(Ikon.collapse, "Yza", onClick = onClose)
                    Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                content()
            }
        }
    }
}

@Composable
fun SwitchLine(text: String, on: Boolean, translate: Boolean = true,
    enabled: Boolean = true, toggle: () -> Unit
) {
    Row(Modifier.fillMaxWidth().toggleable(on, enabled = enabled, role = Role.Switch) { toggle() }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), if (enabled) Color.Unspecified else muted().copy(alpha = 0.5f),
            translate = translate)
        Switch(on, null, enabled = enabled)
    }
}

@Composable
fun Choice(text: String, on: Boolean, onClick: () -> Unit) {
    FilterChip(on, onClick, { Text(text) }, Modifier.padding(end = 8.dp))
}

@Composable
fun Stats(store: Store, songs: List<MediaItem>, onClose: () -> Unit) {
    val top = remember(songs) {
        songs.map { it to store.level("n:${it.mediaId}") }.filter { it.second > 0 }
            .sortedByDescending { it.second }.take(20)
    }
    Screen("Statistika", onClose) {
        if (top.isEmpty()) Text("Heniz maglumat ýok", color = muted())
        LazyColumn {
            itemsIndexed(top) { i, (s, n) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                    Text("${i + 1}. ${s.mediaMetadata.title}", Modifier.weight(1f))
                    Text("$n", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

private val stamp = Regex("""\[(\d+):(\d+(?:\.\d+)?)]""")

private fun parse(text: String) = text.lines().flatMap { line ->
    val words = line.replace(stamp, "").trim()
    stamp.findAll(line).map {
        (it.groupValues[1].toLong() * 60_000 + (it.groupValues[2].toDouble() * 1000).toLong()) to words
    }.toList()
}.sortedBy { it.first }.ifEmpty {
    // Wagt belgisi ýok faýl: diňe tekst
    text.lines().filter { it.isNotBlank() && !it.startsWith("[") }.map { -1L to it }
}

@Composable
fun Lyrics(id: String, pos: Long, onSeek: (Long) -> Unit, onClose: () -> Unit) {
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
    val now = lines.indexOfLast { it.first in 0..pos }
    val state = rememberLazyListState()
    // Ulanyjy özi aýlasa, 4 sekunt garaşýar
    val dragged by state.interactionSource.collectIsDraggedAsState()
    var paused by remember { mutableStateOf(false) }
    LaunchedEffect(dragged) {
        if (dragged) paused = true else if (paused) { kotlinx.coroutines.delay(4000); paused = false }
    }
    LaunchedEffect(now, paused) { if (!paused && now >= 0) state.animateScrollToItem(maxOf(now - 2, 0)) }
    Screen("Sözler", onClose) {
        if (lines.isEmpty()) Column(Modifier.weight(1f).fillMaxWidth(),
            Arrangement.Center, Alignment.CenterHorizontally) {
            Icon(Ikon.lyrics, null, Modifier.size(64.dp), muted())
            Text(if (file == null) "Sözler faýly saýlanmady" else "Faýly okap bolmady",
                Modifier.padding(16.dp), muted())
        } else LazyColumn(Modifier.weight(1f).fillMaxWidth(), state) {
            itemsIndexed(lines) { i, line ->
                Text(line.second.ifEmpty { "♪" }, translate = false, modifier =
                    Modifier.fillMaxWidth()
                        .clickable(enabled = line.first >= 0) { paused = false; onSeek(line.first) }
                        .padding(vertical = 10.dp),
                    color = if (i == now) MaterialTheme.colorScheme.primary else muted(),
                    fontSize = if (i == now) 24.sp else 19.sp,
                    fontWeight = if (i == now) FontWeight.Bold else null)
            }
        }
        Button({ pick.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text("Faýl saýla")
        }
    }
}
