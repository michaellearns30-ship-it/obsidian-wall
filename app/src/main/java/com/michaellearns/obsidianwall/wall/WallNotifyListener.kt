package com.michaellearns.obsidianwall.wall

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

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

    fun clear() {
        connected = false
        foregroundPkg = null
        musicPlaying = false
        musicPkg = null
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
 * It is used for two things only:
 * 1. "App open": the package of the newest notification. A music app posts its player
 *    notification when it plays, so this tells us the app is in use.
 * 2. "Music playing": if any media session in the phone says it is playing.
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

    /** True when any active media session says it is playing. Polled every 2 seconds while connected. */
    private fun refreshMusic() {
        var playing = false
        var pkg: String? = null
        try {
            val msm = getSystemService(MediaSessionManager::class.java)
            val sessions = msm.getActiveSessions(ComponentName(this, WallNotifyListener::class.java))
            for (c in sessions) {
                if (c.playbackState?.state == PlaybackState.STATE_PLAYING) {
                    playing = true
                    pkg = c.packageName
                    break
                }
            }
        } catch (e: Exception) {
            playing = false
        }
        Watch.musicPlaying = playing
        Watch.musicPkg = pkg
    }

    companion object {
        /** How often the listener checks the media sessions while it is connected. */
        const val POLL_MS = 2000L
    }
}
