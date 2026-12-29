package tm.partsez.player

import android.Manifest
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore.Audio.Media
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var controller by mutableStateOf<MediaController?>(null)
    private var future: com.google.common.util.concurrent.ListenableFuture<MediaController>? = null

    private var resumed by mutableIntStateOf(0)

    override fun onResume() {
        super.onResume()
        resumed++
    }

    private var opened by mutableStateOf<android.net.Uri?>(null)

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        opened = intent.data
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(startStyle(Store(this).theme))
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        val audio = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
            else Manifest.permission.READ_EXTERNAL_STORAGE
        fun has() = checkSelfPermission(audio) == PackageManager.PERMISSION_GRANTED
        Look.amoled = Store(this).flag("amoled")
        Look.big = Store(this).flag("big")
        Look.style = Store(this).level("style")
        Look.lang = Store(this).level("lang")
        Look.theme = Store(this).theme
        val night = resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        Look.light = Look.theme == 1 || (Look.theme == 2 && !night)
        Look.favorites = Store(this).favorites
        if (savedInstanceState == null) opened = intent.data
        setContent {
            val light = Look.theme == 1 || (Look.theme == 2 && !androidx.compose.foundation.isSystemInDarkTheme())
            SideEffect { Look.light = light }
            var granted by remember { mutableStateOf(has()) }
            var songs by remember { mutableStateOf(emptyList<MediaItem>()) }
            var version by remember { mutableIntStateOf(0) }
            var loaded by remember { mutableStateOf(false) }
            val ask = rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
            ) { granted = has() }
            val perms = if (Build.VERSION.SDK_INT >= 33)
                arrayOf(audio, Manifest.permission.POST_NOTIFICATIONS) else arrayOf(audio)
            LaunchedEffect(Unit) { if (!granted) ask.launch(perms) }
            // Sazlamalardan gaýdyp gelende rugsady täzeden barlaýar
            LaunchedEffect(resumed) { granted = has() }
            LaunchedEffect(granted, version) {
                if (granted) {
                    songs = withContext(Dispatchers.IO) { loadSongs(this@MainActivity) }
                    Look.loading = false
                    loaded = true
                }
            }
            // Ilki öňki aýdym dikeldilýär, soň daşardan açylan faýl nobata goşulýar
            LaunchedEffect(controller, songs, opened, granted, loaded) {
                val c = controller ?: return@LaunchedEffect
                if (granted && !loaded) return@LaunchedEffect
                if (c.mediaItemCount == 0) {
                    val store = Store(this@MainActivity)
                    val byId = songs.associateBy { it.mediaId }
                    val saved = store.queue.mapNotNull { byId[it] }
                    val list = if (saved.any { it.mediaId == store.lastId }) saved
                        else sorted(visible(songs, store), store.sort)
                    val i = list.indexOfFirst { it.mediaId == store.lastId }
                    if (i >= 0) { c.setMediaItems(list, i, store.lastPos); c.prepare() }
                }
                val uri = opened ?: return@LaunchedEffect
                val item = songs.find { it.requestMetadata.mediaUri == uri }
                    ?: withContext(Dispatchers.IO) { openedItem(this@MainActivity, uri) }
                var at = (0 until c.mediaItemCount)
                    .firstOrNull { c.getMediaItemAt(it).mediaId == item.mediaId } ?: -1
                if (at < 0) {
                    at = if (c.mediaItemCount == 0) 0 else c.currentMediaItemIndex + 1
                    c.addMediaItem(at, item)
                }
                c.seekTo(at, 0); c.prepare(); c.play()
                opened = null
            }
            LaunchedEffect(Look.light, Look.theme) {
                val bar = if (Look.light) SystemBarStyle.light(0, 0) else SystemBarStyle.dark(0)
                this@MainActivity.enableEdgeToEdge(bar, bar)
                // Android 12+: indiki açylyşda hem şu tema ulanylýar
                if (Build.VERSION.SDK_INT >= 31) splashScreen.setSplashScreenTheme(startStyle(Look.theme))
            }
            val colors = if (Look.light) lightColorScheme(
                // Ak fonda açyk reňk görünmeýär, şonuň üçin garalýar
                primary = androidx.compose.ui.graphics.lerp(Look.accent, Color.Black, 0.45f),
                onSurfaceVariant = Color(0xFF55575E),
                onPrimary = Color.White,
                background = Color(0xFFF6F6F8), surface = Color.White,
                surfaceVariant = Color(0xFFE7E8EC), outline = Color(0xFFDADBE0),
                onBackground = Color(0xFF17181C), onSurface = Color(0xFF17181C)
            ) else darkColorScheme(
                primary = Look.accent, onPrimary = Color(0xFF15161A),
                onSurfaceVariant = Color(0xFFABACB2),
                background = if (Look.amoled) Color.Black else Color(0xFF121212),
                surface = if (Look.amoled) Color(0xFF0E0E0E) else Color(0xFF1C1C1C),
                surfaceVariant = Color(0xFF26272D), outline = Color(0xFF2E2E2E),
                onBackground = Color(0xFFEDEDED), onSurface = Color(0xFFEDEDED)
            )
            MaterialTheme(colorScheme = colors) { App(controller, songs, granted, { version++ }) { ask.launch(perms) } }
        }
    }

    private fun startStyle(theme: Int) = when (theme) {
        1 -> R.style.AppLight
        2 -> R.style.AppSystem
        else -> R.style.AppDark
    }

    override fun onStart() {
        super.onStart()
        val f = MediaController.Builder(this,
            SessionToken(this, ComponentName(this, PlayerService::class.java))).buildAsync()
        future = f
        f.addListener({ if (!f.isCancelled) controller = f.get() }, mainExecutor)
    }

    override fun onStop() {
        controller = null
        future?.let { MediaController.releaseFuture(it) }
        super.onStop()
    }
}

// Daşardan açylan faýlyň adyny tegden, bolmasa faýl adyndan alýar
private fun openedItem(context: Context, uri: android.net.Uri): MediaItem {
    var title: String? = null
    var artist: String? = null
    val meta = android.media.MediaMetadataRetriever()
    try {
        meta.setDataSource(context, uri)
        title = meta.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_TITLE)
        artist = meta.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST)
    } catch (e: Exception) {
    } finally {
        runCatching { meta.release() }
    }
    if (title.isNullOrBlank()) title = runCatching {
        context.contentResolver.query(uri,
            arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { if (it.moveToFirst()) it.getString(0)?.substringBeforeLast('.') else null }
    }.getOrNull()
    return MediaItem.Builder().setMediaId(uri.toString())
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
        .setMediaMetadata(MediaMetadata.Builder()
            .setTitle(title?.takeIf { it.isNotBlank() } ?: "Näbelli")
            .setArtist(artist ?: "Näbelli").build())
        .build()
}

private fun loadSongs(context: Context): List<MediaItem> {
    val list = mutableListOf<MediaItem>()
    context.contentResolver.query(
        Media.EXTERNAL_CONTENT_URI, arrayOf(Media._ID, Media.TITLE, Media.ARTIST, Media.DURATION,
            Media.ALBUM, Media.RELATIVE_PATH, Media.DATE_ADDED),
        "${Media.MIME_TYPE} = ?", arrayOf("audio/mpeg"), "${Media.TITLE} COLLATE NOCASE"
    )?.use { c ->
        while (c.moveToNext()) {
            val uri = ContentUris.withAppendedId(Media.EXTERNAL_CONTENT_URI, c.getLong(0))
            list += MediaItem.Builder().setMediaId(c.getLong(0).toString()).setUri(uri)
                .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
                .setMediaMetadata(MediaMetadata.Builder().setTitle(c.getString(1))
                    .setArtist(c.getString(2)).setDurationMs(c.getLong(3))
                    .setAlbumTitle(c.getString(4) ?: "Näbelli")
                    .setExtras(Bundle().apply {
                        putString("folder", c.getString(5)?.trimEnd('/') ?: "Näbelli")
                        putLong("added", c.getLong(6))
                    }).build())
                .build()
        }
    }
    return list
}
