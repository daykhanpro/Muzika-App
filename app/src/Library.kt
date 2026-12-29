@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class)

package tm.partsez.player

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.media3.common.MediaItem
import androidx.media3.common.Player

private val tabs = listOf("Aýdymlar", "Albomlar", "Papkalar", "Halanlarym", "Täze", "Soňky diňlenen", "Pleýlistler")
private val sorts = listOf("Ady", "Aýdymçy", "Sene")

fun sorted(list: List<MediaItem>, mode: Int) = when (mode) {
    1 -> list.sortedBy { it.mediaMetadata.artist.toString().lowercase() }
    2 -> list.sortedByDescending { it.mediaMetadata.extras?.getLong("added") ?: 0 }
    else -> list.sortedBy { it.mediaMetadata.title.toString().lowercase() }
}

// Nobatda bir aýdym iki gezek bolmaz ýaly, öňkisini aýyryp goşýar
private fun enqueue(p: Player, s: MediaItem, next: Boolean) {
    if (p.currentMediaItem?.mediaId == s.mediaId) return
    for (i in p.mediaItemCount - 1 downTo 0)
        if (p.getMediaItemAt(i).mediaId == s.mediaId) p.removeMediaItem(i)
    val at = if (next && p.mediaItemCount > 0) p.currentMediaItemIndex + 1 else p.mediaItemCount
    p.addMediaItem(at, s)
    p.prepare()
}

@Composable
fun Library(
    player: Player?, songs: List<MediaItem>, granted: Boolean, current: MediaItem?,
    tick: Int, onAsk: () -> Unit, onChanged: () -> Unit, modifier: Modifier
) {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var query by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var group by rememberSaveable { mutableStateOf<String?>(null) }
    var sort by remember { mutableIntStateOf(store.sort) }
    var fav by Look::favorites
    var menu by remember { mutableStateOf<MediaItem?>(null) }
    val recent = remember(tick) { store.recent }
    val accent = MaterialTheme.colorScheme.primary
    var rev by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var picking by remember { mutableStateOf(emptyList<MediaItem>()) }
    var naming by remember { mutableStateOf<String?>(null) } // "" täze, ýogsa köne ady
    var settings by rememberSaveable { mutableStateOf(false) }
    val lib = remember(songs, rev) { visible(songs, store) }
    val playlists = remember(rev) { store.playlists.sorted() }
    val delete = rememberDeleter { gone ->
        player?.let { p ->
            for (i in p.mediaItemCount - 1 downTo 0)
                if (p.getMediaItemAt(i).mediaId in gone) p.removeMediaItem(i)
        }
        selected = emptySet()
        onChanged()
    }
    fun chosen() = lib.filter { it.mediaId in selected }
    fun say(text: String) =
        android.widget.Toast.makeText(context, tr(text), android.widget.Toast.LENGTH_SHORT).show()
    val scrolls = rememberSaveableStateHolder()
    val ringtone = rememberRingtone()
    val pager = rememberPagerState(initialPage = tab) { tabs.size }
    val scope = rememberCoroutineScope()
    var order by remember { mutableIntStateOf(0) } // pleýlist tertibi üýtgände
    var sortOpen by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<String?>(null) }

    val playing = player?.isPlaying == true
    val wide = LocalConfiguration.current.run { screenWidthDp > screenHeightDp }

    fun groupOf(s: MediaItem) =
        if (tab == 1) s.mediaMetadata.albumTitle.toString()
        else s.mediaMetadata.extras?.getString("folder").orEmpty()

    val found = remember(lib, query) {
        lib.filter {
            listOf(it.mediaMetadata.title, it.mediaMetadata.artist, it.mediaMetadata.albumTitle,
                it.mediaMetadata.extras?.getString("folder"))
                .any { field -> field?.toString()?.contains(query, true) == true }
        }
    }
    fun listFor(tab: Int, group: String?): List<MediaItem> = when (tab) {
        1, 2 -> sorted(found.filter { groupOf(it) == group }, sort)
        3 -> sorted(found.filter { it.mediaId in fav }, sort)
        4 -> sorted(found, 2).take(50)
        5 -> recent.mapNotNull { id -> found.find { it.mediaId == id } }
        6 -> store.playlist(group.orEmpty()).mapNotNull { id -> found.find { it.mediaId == id } }
        else -> sorted(found, sort)
    }
    val shown = remember(found, tab, group, sort, fav, recent, rev, order) { listFor(tab, group) }
    // Bölüm doly çalşandan soň saýlanan topar arassalanýar
    LaunchedEffect(pager.settledPage) {
        if (pager.settledPage != tab) { tab = pager.settledPage; group = null; selected = emptySet() }
    }
    // Pleýlistde bir aýdymy goňşusy bilen çalyşýar
    fun move(name: String, id: String, step: Int): Boolean {
        val ids = store.playlist(name).toMutableList()
        val seen = ids.filter { x -> found.any { it.mediaId == x } }
        val other = seen.getOrNull(seen.indexOf(id) + step) ?: return false
        val a = ids.indexOf(id); val b = ids.indexOf(other)
        ids[a] = other; ids[b] = id
        store.setPlaylist(name, ids); order++
        return true
    }
    if (group != null) BackHandler { group = null }
    if (selected.isNotEmpty()) BackHandler { selected = emptySet() }

    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (wide) 0.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Text(buildAnnotatedString {
                withStyle(SpanStyle(if (Look.light) Color(0xFF4527A0) else Color(0xFFC6FF00))) { append("Partsez ") }
                withStyle(SpanStyle(if (Look.light) Color(0xFFD84315) else Color(0xFF00E5FF))) { append("Mp3") }
            }, Modifier.weight(1f), fontSize = if (wide) 22.sp else 30.sp, fontWeight = FontWeight.Black)
            Ic(Ikon.settings, "Sazla") { settings = true }
            if (tab == 0 || tab == 3 || (tab in 1..2 && group != null)) Box {
                TextButton({ sortOpen = true }) {
                    Icon(Ikon.sort, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(sorts[sort])
                }
                DropdownMenu(sortOpen, { sortOpen = false }) {
                    sorts.forEachIndexed { i, name ->
                        DropdownMenuItem(
                            text = { Text(name, color = if (sort == i) accent else Color.Unspecified) },
                            onClick = { sort = i; store.sort = i; sortOpen = false }
                        )
                    }
                }
            }
        }
        BasicTextField(
            query, { query = it }, singleLine = true,
            textStyle = LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp),
            cursorBrush = SolidColor(accent),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 4.dp),
            decorationBox = { field ->
                Row(Modifier.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Ikon.search, null, Modifier.size(20.dp), muted())
                    Box(Modifier.weight(1f).padding(start = 10.dp)) {
                        if (query.isEmpty()) Text("Gözleg", color = muted())
                        field()
                    }
                    if (query.isNotEmpty()) Ic(Ikon.close, "Arassala") { query = "" }
                }
            }
        )
        ScrollableTabRow(
            selectedTabIndex = pager.currentPage, edgePadding = 8.dp,
            containerColor = Color.Transparent, divider = {}
        ) {
            tabs.forEachIndexed { i, name ->
                Tab(
                    selected = pager.currentPage == i,
                    onClick = {
                        if (i == tab) { group = null; selected = emptySet() }
                        scope.launch { pager.animateScrollToPage(i) }
                    },
                    selectedContentColor = accent, unselectedContentColor = muted(),
                    text = {
                        Text(name, fontSize = 14.sp,
                            fontWeight = if (pager.currentPage == i) FontWeight.Bold else FontWeight.Medium)
                    }
                )
            }
        }
        group?.let { name ->
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                TextButton({ group = null }) { Text("${tr("Yza")}: ${named(name)}", translate = false) }
                if (tab == 6) {
                    TextButton({ naming = name }) { Text("Adyny üýtget") }
                    TextButton({ removing = name }) { Text("Pleýlisti poz") }
                }
            }
        }
        if (tab == 6 && group == null) TextButton({ naming = "" }) { Text("+ Täze pleýlist") }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), userScrollEnabled = selected.isEmpty()) { page ->
        val own = if (page == tab) group else null
        val list = remember(found, page, own, sort, fav, recent, rev, order) { listFor(page, own) }
        val grouped = (page == 1 || page == 2 || page == 6) && own == null
        val groups = when {
            !grouped -> emptyList()
            page == 6 -> playlists.map { n ->
                val ids = store.playlist(n)
                n to found.filter { it.mediaId in ids }
            }
            else -> found.groupBy {
                if (page == 1) it.mediaMetadata.albumTitle.toString()
                else it.mediaMetadata.extras?.getString("folder").orEmpty()
            }.toList().sortedBy { it.first }
        }
        Box(Modifier.fillMaxSize()) {
            scrolls.SaveableStateProvider("$page/${own.orEmpty()}") {
            val listState = rememberLazyListState()
            val gridState = rememberLazyGridState()
            val empty = if (grouped) (if (page == 6) playlists.isEmpty() else found.isEmpty())
                else list.isEmpty()
            if (!granted) Hint("Aýdymlara rugsat gerek",
                "Telefondaky aýdymlary görkezmek üçin rugsat beriň") {
                Button(onAsk) { Text("Aýdymlara rugsat ber") }
                TextButton({
                    context.startActivity(android.content.Intent(
                        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse("package:${context.packageName}")))
                }) { Text("Telefonyň sazlamalaryny aç") }
            } else if (Look.loading) CircularProgressIndicator(Modifier.align(Alignment.Center))
            else if (empty) Hint("Aýdym ýok", when {
                query.isNotEmpty() -> "Başga söz bilen gözläň"
                page == 3 -> "Aýdymyň ⋮ menýusyndan halanlaryňa goşuň"
                page == 5 -> "Aýdym diňläň, ol şu ýerde görner"
                page == 6 && own == null -> "«+ Täze pleýlist» düwmesine basyň"
                page == 6 -> "Aýdymyň ⋮ menýusyndan pleýliste goşuň"
                else -> "Telefona MP3 goşuň ýa-da Sazlamalarda süzgüçleri barlaň"
            }) {}
            if (grouped && page == 1) LazyVerticalGrid(
                GridCells.Adaptive(150.dp), Modifier.fillMaxSize(), gridState,
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(groups, key = { it.first }) { (name, list) ->
                    Column(Modifier.clickable { group = name }) {
                        Thumb(list.first(), Modifier.fillMaxWidth().aspectRatio(1f), 400)
                        Text(named(name), Modifier.padding(top = 8.dp), translate = false, fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                        Text("${list.size}", color = muted(), fontSize = 13.sp)
                    }
                }
            } else LazyColumn(
                Modifier.fillMaxSize(), listState,
                contentPadding = PaddingValues(end = if (!grouped && list.size > 20) 20.dp else 0.dp)
            ) {
                if (grouped) items(groups.size) { index ->
                    val (name, list) = groups[index]
                    Row(Modifier.fillMaxWidth().clickable { group = name }.padding(16.dp)) {
                        Text(named(name), Modifier.weight(1f), translate = false)
                        Text("${list.size}", color = muted())
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                } else itemsIndexed(list, key = { _, s -> s.mediaId }) { i, s ->
                    Row(Modifier.fillMaxWidth().height(rowHeight())
                        .background(if (s.mediaId in selected) accent.copy(alpha = 0.2f) else Color.Transparent)
                        .combinedClickable(
                        enabled = player != null,
                        onClick = {
                            if (selected.isEmpty()) player?.run { setMediaItems(list, i, 0); prepare(); play() }
                            else selected = if (s.mediaId in selected) selected - s.mediaId
                                else selected + s.mediaId
                        },
                        onLongClick = { selected = selected + s.mediaId }
                    ), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(4.dp).fillMaxHeight()
                            .background(if (s.mediaId == current?.mediaId) accent else Color.Transparent))
                        Box(Modifier.padding(start = 12.dp).size(48.dp),
                            contentAlignment = Alignment.Center) {
                            Thumb(s, Modifier.fillMaxSize())
                            if (s.mediaId == current?.mediaId) Box(
                                Modifier.background(Color(0x99000000)).padding(6.dp)
                            ) { Bars(playing, Modifier, Look.accent) }
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Title(s, color = if (s.mediaId == current?.mediaId) accent
                                else Color.Unspecified)
                        }
                        Text(time(s.mediaMetadata.durationMs ?: 0),
                            Modifier.padding(start = 12.dp), muted())
                        if (page == 6 && own != null && query.isEmpty() && selected.isEmpty()) {
                            val step = with(LocalDensity.current) { rowHeight().toPx() }
                            val label = tr("Süýşürmek")
                            Text("≡", Modifier.semantics { contentDescription = label }
                                .pointerInput(s.mediaId, own) {
                                    var moved = 0f
                                    detectDragGestures(onDragStart = { moved = 0f }) { change, drag ->
                                        change.consume()
                                        moved += drag.y
                                        val dir = if (moved > step) 1 else if (moved < -step) -1 else 0
                                        if (dir != 0) {
                                            val first = listState.firstVisibleItemIndex
                                            val offset = listState.firstVisibleItemScrollOffset
                                            if (move(own, s.mediaId, dir)) {
                                                listState.requestScrollToItem(first, offset)
                                                moved -= dir * step
                                            }
                                        }
                                    }
                                }.padding(horizontal = 12.dp, vertical = 16.dp), muted())
                        }
                        if (selected.isEmpty()) Ic(Ikon.more, "Menýu", muted()) { menu = s }
                        else Checkbox(s.mediaId in selected, null, Modifier.padding(horizontal = 12.dp))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
            }
            if (!grouped && list.size > 20) FastScroll(listState, list.size) { i ->
                if ((page != 0 && page != 3) || sort == 2) "" else list.getOrNull(i)?.mediaMetadata
                    ?.let { if (sort == 1) it.artist else it.title }
                    ?.toString()?.take(1)?.uppercase().orEmpty()
            }
            }
        }
        }
        if (selected.isNotEmpty()) Row(Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface).horizontalScroll(rememberScrollState())) {
            TextButton({ selected = emptySet() }) {
                Icon(Ikon.close, tr("Ýatyr"))
                Text(" ${selected.size}")
            }
            TextButton({ selected = shown.map { it.mediaId }.toSet() }) { Text("Hemmesi") }
            Ic(Ikon.playlist_add, "Pleýliste") { picking = chosen() }
            Ic(Ikon.heart, "Halanlara") {
                fav = fav + selected; store.favorites = fav; selected = emptySet()
                say("Halanlara goşuldy")
            }
            Ic(Ikon.share, "Paýlaş") { share(context, chosen()) }
            Ic(Ikon.delete, "Poz") { delete(chosen()) }
            if (tab == 6) group?.let { name ->
                TextButton({
                    store.setPlaylist(name, store.playlist(name) - selected); selected = emptySet(); rev++
                }) { Text("Pleýlistden aýyr") }
            }
        }
    }

    if (picking.isNotEmpty()) PlaylistPicker(playlists, { picking = emptyList() }) { name ->
        store.setPlaylist(name, store.playlist(name) + picking.map { it.mediaId })
        picking = emptyList(); selected = emptySet(); rev++
        say("Pleýliste goşuldy")
    }
    naming?.let { old ->
        NameDialog(old, playlists, { naming = null }) { new ->
            if (new !in store.playlists) {
                store.setPlaylist(new, store.playlist(old))
                if (old.isNotEmpty()) { store.removePlaylist(old); group = new }
                rev++
            }
            naming = null
        }
    }
    if (settings) Settings(store, songs, { rev++ }) { settings = false }

    removing?.let { name ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Pleýlist pozulsynmy?") },
            text = { Text(name, translate = false) },
            confirmButton = {
                TextButton({
                    store.removePlaylist(name); removing = null; group = null; rev++
                    say("Pleýlist pozuldy")
                }) { Text("Poz") }
            },
            dismissButton = { TextButton({ removing = null }) { Text("Ýatyr") } }
        )
    }

    menu?.let { s ->
        ModalBottomSheet(
            onDismissRequest = { menu = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
                Column(Modifier.verticalScroll(rememberScrollState())
                    .padding(start = 12.dp, end = 12.dp, bottom = 24.dp)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Thumb(s, Modifier.size(52.dp))
                        Column(Modifier.weight(1f).padding(start = 12.dp)) { Title(s) }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    MenuItem(Ikon.next, "Indiki çal") {
                        player?.let {
                            if (it.currentMediaItem?.mediaId != s.mediaId) {
                                enqueue(it, s, true); say("Indiki bolup çalnar")
                            }
                        }
                        menu = null
                    }
                    MenuItem(Ikon.queue, "Nobata goş") {
                        player?.let {
                            if (it.currentMediaItem?.mediaId != s.mediaId) {
                                enqueue(it, s, false); say("Nobata goşuldy")
                            }
                        }
                        menu = null
                    }
                    MenuItem(if (s.mediaId in fav) Ikon.heart_filled else Ikon.heart,
                        if (s.mediaId in fav) "Halanlarymdan aýyr" else "Halanlaryma goş") {
                        fav = if (s.mediaId in fav) fav - s.mediaId else fav + s.mediaId
                        store.favorites = fav
                        say(if (s.mediaId in fav) "Halanlara goşuldy" else "Halanlardan aýryldy")
                        menu = null
                    }
                    MenuItem(Ikon.check, "Saýla") { selected = selected + s.mediaId; menu = null }
                    MenuItem(Ikon.playlist_add, "Pleýliste goş") { picking = listOf(s); menu = null }
                    MenuItem(Ikon.share, "Paýlaş") { share(context, listOf(s)); menu = null }
                    MenuItem(Ikon.ringtone, "Jaň sazy et") {
                        ringtone(s.requestMetadata.mediaUri!!); menu = null
                    }
                    MenuItem(Ikon.delete, "Telefondan poz") { delete(listOf(s)); menu = null }
                }
        }
    }
}

@Composable
private fun MenuItem(icon: ImageVector, text: String, onClick: () -> Unit) {
    TextButton(onClick, Modifier.fillMaxWidth()) {
        Icon(icon, null, Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(text, Modifier.weight(1f))
    }
}

// Çalt süýşüriji we harp görkezijisi
@Composable
private fun BoxScope.FastScroll(state: LazyListState, count: Int, letter: (Int) -> String) {
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    var height by remember { mutableIntStateOf(1) }
    var target by remember { mutableIntStateOf(0) }
    val colors = MaterialTheme.colorScheme
    val shownRows = state.layoutInfo.visibleItemsInfo.size
    val index = if (dragging) target else state.firstVisibleItemIndex
    val part = (index.toFloat() / (count - shownRows).coerceAtLeast(1)).coerceIn(0f, 1f)
    fun jump(y: Float) {
        target = (y / height * (count - 1)).toInt().coerceIn(0, count - 1)
        scope.launch { state.scrollToItem(target) }
    }
    Box(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(20.dp)
        .onSizeChanged { height = it.height }
        .pointerInput(count) {
            detectVerticalDragGestures(
                onDragStart = { dragging = true; jump(it.y) },
                onDragEnd = { dragging = false },
                onDragCancel = { dragging = false }
            ) { change, _ -> jump(change.position.y) }
        }) {
        Box(Modifier.align(Alignment.TopCenter)
            .offset { IntOffset(0, (part * (height - 48.dp.toPx())).toInt()) }
            .size(5.dp, 48.dp).background(colors.primary, CircleShape))
    }
    val text = if (dragging) letter(target) else ""
    if (text.isNotEmpty()) Box(
        Modifier.align(Alignment.Center).size(72.dp).background(colors.primary, CircleShape),
        contentAlignment = Alignment.Center
    ) { Text(text, color = colors.onPrimary, fontSize = 32.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun BoxScope.Hint(title: String, text: String, actions: @Composable () -> Unit) {
    Column(Modifier.align(Alignment.Center).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Ikon.music, null, Modifier.size(56.dp), muted())
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(text, color = muted(), fontSize = 14.sp)
        actions()
    }
}
