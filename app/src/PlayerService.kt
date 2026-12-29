package tm.partsez.player

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.media3.common.*
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

class PlayerService : MediaSessionService() {
    private var session: MediaSession? = null
    private var ticker: Handler? = null

    override fun onCreate() {
        super.onCreate()
        val attrs = AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(attrs, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        val store = Store(this)
        fun remember() {
            player.currentMediaItem?.let { store.save(it.mediaId, player.currentPosition) }
        }
        // Tizlik, garyşyk we gaýtalama sazlamalaryny dikeltmek
        player.shuffleModeEnabled = store.flag("shuffle")
        player.repeatMode = store.level("repeat")
        store.level("speed").let { if (it > 0) player.setPlaybackSpeed(it / 100f) }
        player.addListener(object : Player.Listener {
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                store.setFlag("shuffle", shuffleModeEnabled)
            }
            override fun onRepeatModeChanged(repeatMode: Int) { store.setLevel("repeat", repeatMode) }
            override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                store.setLevel("speed", (playbackParameters.speed * 100).toInt())
            }
            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED)
                    store.queue = List(player.mediaItemCount) { player.getMediaItemAt(it).mediaId }
            }
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) Sound.sleepEnd = false
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) Sound.sleepEnd = false
            }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                Sound.a = -1; Sound.b = -1
                remember()
                if (player.playWhenReady) mediaItem?.let { store.played(it.mediaId) }
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                remember()
                if (isPlaying) player.currentMediaItem?.let { store.played(it.mediaId) }
            }
        })
        val handler = Handler(Looper.getMainLooper())
        ticker = handler
        handler.post(object : Runnable {
            override fun run() {
                if (player.isPlaying) remember()
                handler.postDelayed(this, 5000)
            }
        })
        val audioId = (getSystemService(AUDIO_SERVICE) as android.media.AudioManager)
            .generateAudioSessionId()
        player.audioSessionId = audioId
        Sound.attach(audioId, store)
        val wrapped = FadePlayer(player)
        handler.post(object : Runnable {
            override fun run() {
                player.pauseAtEndOfMediaItems = Sound.sleepEnd
                wrapped.step()
                handler.postDelayed(this, if (player.isPlaying) 50 else 300)
            }
        })
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        session = MediaSession.Builder(this, wrapped).setSessionActivity(open)
            .setCallback(object : MediaSession.Callback {
                // Nauşnik: 1 basyş - pauza, 2 - indiki, 3 - öňki
                private var clicks = 0
                private val handler = Handler(Looper.getMainLooper())
                private val act = Runnable {
                    when (clicks) {
                        1 -> if (wrapped.playWhenReady) wrapped.pause() else wrapped.play()
                        2 -> wrapped.seekToNext()
                        else -> wrapped.seekToPrevious()
                    }
                    clicks = 0
                }

                override fun onMediaButtonEvent(
                    session: MediaSession, controllerInfo: MediaSession.ControllerInfo, intent: Intent
                ): Boolean {
                    @Suppress("DEPRECATION")
                    val key = intent.getParcelableExtra<android.view.KeyEvent>(Intent.EXTRA_KEY_EVENT)
                        ?: return false
                    if (key.keyCode != android.view.KeyEvent.KEYCODE_HEADSETHOOK) return false
                    if (key.action == android.view.KeyEvent.ACTION_DOWN && key.repeatCount == 0) {
                        clicks++
                        handler.removeCallbacks(act)
                        handler.postDelayed(act, 450)
                    }
                    return true
                }

                override fun onAddMediaItems(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    mediaItems: MutableList<MediaItem>
                ): ListenableFuture<MutableList<MediaItem>> = Futures.immediateFuture(
                    mediaItems.map { it.buildUpon().setUri(it.requestMetadata.mediaUri).build() }
                        .toMutableList()
                )
            }).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session

    override fun onDestroy() {
        ticker?.removeCallbacksAndMessages(null)
        Sound.release()
        session?.run { player.release(); release() }
        session = null
        super.onDestroy()
    }
}
