package com.unios.launcher.service

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveMediaState(
    val isActive: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "Not Playing",
    val artist: String = "Tap to open music",
    val albumArt: Bitmap? = null,
    val durationMs: Long = 1L,
    val positionMs: Long = 0L
)

class UniMediaListenerService : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null

    private val sessionListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindController(controllers?.firstOrNull())
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushUpdate()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushUpdate()
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val component = ComponentName(this, UniMediaListenerService::class.java)
        sessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        try {
            sessionManager?.addOnActiveSessionsChangedListener(sessionListener, component)
            bindController(sessionManager?.getActiveSessions(component)?.firstOrNull())
        } catch (_: SecurityException) {
            // Permission not granted yet
        }
    }

    override fun onListenerDisconnected() {
        activeController?.unregisterCallback(controllerCallback)
        sessionManager?.removeOnActiveSessionsChangedListener(sessionListener)
        super.onListenerDisconnected()
    }

    private fun bindController(controller: MediaController?) {
        activeController?.unregisterCallback(controllerCallback)
        activeController = controller
        activeController?.registerCallback(controllerCallback)
        pushUpdate()
    }

    private fun pushUpdate() {
        val controller = activeController
        if (controller == null) {
            _mediaState.value = ActiveMediaState(isActive = false)
            return
        }
        val meta = controller.metadata
        val playback = controller.playbackState
        val isPlaying = playback?.state == PlaybackState.STATE_PLAYING

        _mediaState.value = ActiveMediaState(
            isActive = meta != null || isPlaying,
            isPlaying = isPlaying,
            title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Playing Media",
            artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "",
            albumArt = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART),
            durationMs = (meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 1L).coerceAtLeast(1L),
            positionMs = playback?.position ?: 0L
        )
    }

    companion object {
        private val _mediaState = MutableStateFlow(ActiveMediaState())
        val mediaState = _mediaState.asStateFlow()

        fun isNotificationAccessEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            return enabled.contains(context.packageName)
        }

        fun togglePlayPause() {
            val controller = instance?.activeController ?: return
            val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            if (isPlaying) controller.transportControls.pause() else controller.transportControls.play()
        }

        fun skipNext() {
            instance?.activeController?.transportControls?.skipToNext()
        }

        fun skipPrevious() {
            instance?.activeController?.transportControls?.skipToPrevious()
        }

        private var instance: UniMediaListenerService? = null
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }
}
