package com.michaellearns.obsidianwall.wall

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.Locale

/**
 * What the notification listener last saw. It lives in the app's own process, so the
 * wallpaper service, the editor and the listener all read the same values.
 * Nothing is stored on disk and nothing leaves the phone (the app has no internet permission).
 */
object Watch {
    /** True while the phone has bound our notification listener (access is ON). */
    @Volatile var connected: Boolean = false

    /** The app that posted the newest notification, or null. */
    @Volatile var foregroundPkg: String? = null

    /** True while any media app reports that it is playing. */
    @Volatile var musicPlaying: Boolean = false

    /** The app that is playing music, or null. */
    @Volatile var musicPkg: String? = null

    /** Music info from the player that is playing, or else the one that is paused. */
    @Volatile var musicTitle: String = ""
    @Volatile var musicArtist: String = ""
    @Volatile var musicAlbum: String = ""
    @Volatile var musicState: String = "NONE"
    @Volatile var musicPosSec: Int = 0
    @Volatile var musicLenSec: Int = 0

    /** The player we last saw. Used by the music touch actions (play/pause, next, previous, stop). */
    @Volatile var controller: MediaController? = null

    fun clear() {
        connected = false
        foregroundPkg = null
        musicPlaying = false
        musicPkg = null
        musicTitle = ""
        musicArtist = ""
        musicAlbum = ""
        musicState = "NONE"
        musicPosSec = 0
        musicLenSec = 0
        controller = null
    }

    /**
     * Sends one music command to the current player. Needs notification access.
     * Returns true when a command was sent.
     */
    fun control(command: String): Boolean {
        val c = controller ?: return false
        return try {
            val t = c.transportControls
            when (command.trim().uppercase(Locale.US)) {
                "TOGGLE" -> if (musicPlaying) t.pause() else t.play()
                "PLAY" -> t.play()
                "PAUSE" -> t.pause()
                "NEXT" -> t.skipToNext()
                "PREVIOUS", "PREV" -> t.skipToPrevious()
                "STOP" -> t.stop()
                else -> return false
            }
            true
        } catch (e: Exception) {
            false
        }
    }
}

/** One-time setup: tells whether the user turned on notification access for this app. */
object NotifAccess {
    fun component(context: Context): ComponentName =
        ComponentName(context.applicationContext, WallNotifyListener::class.java)

    /**
     * True when the phone lists our listener in the notification access settings.
     * Reads a system setting; needs no permission.
     */
    fun isGranted(context: Context): Boolean {
        return try {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val me = component(context)
            flat.split(':').any { part ->
                val c = ComponentName.unflattenFromString(part.trim())
                c != null && c.packageName == me.packageName && c.className == me.className
            }
        } catch (e: Exception) {
            false
        }
    }

    /** Opens the phone's own Notification access page. */
    fun settingsIntent(): Intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
}

/**
 * The notification listener service. It needs no Android permission; the user turns it on
 * once in Settings > Notification access (the app shows a button for that page).
 *
 * It is used for these things only:
 * 1. "App open": the package of the newest notification. A music app posts its player
 *    notification when it plays, so this tells us the app is in use.
 * 2. "Music playing" and music info: if any media session in the phone says it is playing,
 *    and the title, artist, album, state and position of the current player.
 * 3. Music controls: play/pause, next, previous and stop from a layer tap.
 *
 * It does not read or store the text of notifications. This is not an Accessibility service.
 */
class WallNotifyListener : NotificationListenerService() {
    private val handler = Handler(Looper.getMainLooper())
    private val poll = object : Runnable {
        override fun run() {
            refreshMusic()
            handler.postDelayed(this, POLL_MS)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        Watch.connected = true
        refreshForeground()
        refreshMusic()
        handler.removeCallbacks(poll)
        handler.postDelayed(poll, POLL_MS)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        handler.removeCallbacks(poll)
        Watch.clear()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName != packageName) Watch.foregroundPkg = sbn.packageName
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshForeground()
        refreshMusic()
    }

    override fun onDestroy() {
        handler.removeCallbacks(poll)
        super.onDestroy()
    }

    /** The newest active notification wins. Our own notifications do not count. */
    private fun refreshForeground() {
        try {
            val list = activeNotifications ?: return
            var bestPkg: String? = null
            var bestTime = Long.MIN_VALUE
            for (s in list) {
                if (s.packageName == packageName) continue
                if (s.postTime > bestTime) {
                    bestTime = s.postTime
                    bestPkg = s.packageName
                }
            }
            Watch.foregroundPkg = bestPkg
        } catch (e: Exception) {
            // Keep the last value. A bound listener that just went away throws here.
        }
    }

    /**
     * Reads the media sessions. A playing session wins; if none is playing, a paused or
     * stopped one is used so the music words and the play button still work.
     * Polled every 2 seconds while connected.
     */
    private fun refreshMusic() {
        var playing = false
        var playingPkg: String? = null
        var chosen: MediaController? = null
        try {
            val msm = getSystemService(MediaSessionManager::class.java)
            val sessions = msm.getActiveSessions(ComponentName(this, WallNotifyListener::class.java))
            var fallback: MediaController? = null
            for (c in sessions) {
                val st = c.playbackState?.state
                if (st == PlaybackState.STATE_PLAYING) {
                    chosen = c
                    playing = true
                    playingPkg = c.packageName
                    break
                }
                val usable = st == PlaybackState.STATE_PAUSED ||
                    st == PlaybackState.STATE_BUFFERING ||
                    st == PlaybackState.STATE_STOPPED
                if (fallback == null && usable) fallback = c
            }
            if (chosen == null && fallback != null) chosen = fallback
        } catch (e: Exception) {
            // No access or the session list is not ready: treat as no player.
            chosen = null
        }
        Watch.musicPlaying = playing
        Watch.musicPkg = playingPkg
        Watch.controller = chosen
        val c = chosen
        if (c == null) {
            Watch.musicTitle = ""
            Watch.musicArtist = ""
            Watch.musicAlbum = ""
            Watch.musicState = "NONE"
            Watch.musicPosSec = 0
            Watch.musicLenSec = 0
            return
        }
        try {
            val md: MediaMetadata? = c.metadata
            Watch.musicTitle = md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: ""
            Watch.musicArtist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: ""
            Watch.musicAlbum = md?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
            val state = c.playbackState
            Watch.musicState = stateName(state?.state)
            Watch.musicPosSec = ((state?.position ?: 0L) / 1000L).toInt().coerceAtLeast(0)
            val dur = md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
            Watch.musicLenSec = (dur / 1000L).toInt().coerceAtLeast(0)
        } catch (e: Exception) {
            // Keep the last known info.
        }
    }

    private fun stateName(state: Int?): String = when (state) {
        PlaybackState.STATE_PLAYING -> "PLAYING"
        PlaybackState.STATE_PAUSED -> "PAUSED"
        PlaybackState.STATE_STOPPED -> "STOPPED"
        PlaybackState.STATE_BUFFERING -> "BUFFERING"
        PlaybackState.STATE_ERROR -> "ERROR"
        PlaybackState.STATE_FAST_FORWARDING -> "FORWARDING"
        PlaybackState.STATE_REWINDING -> "REWINDING"
        PlaybackState.STATE_SKIPPING_TO_NEXT -> "SKIPPING_FORWARDS"
        PlaybackState.STATE_SKIPPING_TO_PREVIOUS -> "SKIPPING_BACKWARDS"
        else -> "NONE"
    }

    companion object {
        /** How often the listener checks the media sessions while it is connected. */
        const val POLL_MS = 2000L
    }
}
