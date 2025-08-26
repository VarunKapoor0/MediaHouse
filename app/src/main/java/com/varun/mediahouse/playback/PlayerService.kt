package com.varun.mediahouse.playback

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession

@UnstableApi
class PlayerService : MediaLibraryService() {

    private lateinit var player: ExoPlayer
    private var librarySession: MediaLibrarySession? = null

    override fun onCreate() {
        super.onCreate()

        player = ExoPlayer.Builder(this).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
            playWhenReady = false
        }

        librarySession = MediaLibrarySession.Builder(this, player, object : MediaLibrarySession.Callback {}).build()

        val notifProvider = DefaultMediaNotificationProvider(this)
        setMediaNotificationProvider(notifProvider)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return librarySession
    }

    override fun onDestroy() {
        librarySession?.release()
        player.release()
        super.onDestroy()
    }
}
