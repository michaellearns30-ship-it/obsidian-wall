package com.michaellearns.obsidianwall

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.provider.Settings
import com.michaellearns.obsidianwall.core.FormulaData
import com.michaellearns.obsidianwall.wall.Watch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Reads live values from the phone: time, date, battery and Wi-Fi on/off.
 * Battery and Wi-Fi are read again at most every 1.5 seconds.
 * No permission is needed for any of these reads.
 */
class WallData(private val context: Context) {
    private val timeFmt = SimpleDateFormat("HH:mm", Locale.US)
    private val time12Fmt = SimpleDateFormat("h:mm a", Locale.US)
    private val dateFmt = SimpleDateFormat("EEE dd MMM", Locale.US)
    private val dayFmt = SimpleDateFormat("EEEE", Locale.US)

    private var lastSlowRead = 0L
    private var batt = 100
    private var charging = false
    private var wifi = false

    fun snapshot(now: Long = System.currentTimeMillis()): FormulaData {
        val d = Date(now)
        if (lastSlowRead == 0L || now - lastSlowRead > 1500L || now < lastSlowRead) {
            readBattery()
            readWifi()
            lastSlowRead = now
        }
        return FormulaData(
            time = timeFmt.format(d),
            time12 = time12Fmt.format(d),
            date = dateFmt.format(d).uppercase(Locale.US),
            day = dayFmt.format(d),
            batt = batt,
            charging = charging,
            wifi = wifi,
            musicTitle = Watch.musicTitle,
            musicArtist = Watch.musicArtist,
            musicAlbum = Watch.musicAlbum,
            musicState = Watch.musicState,
            musicPosSec = Watch.musicPosSec,
            musicLenSec = Watch.musicLenSec,
            musicPkg = Watch.musicState.takeIf { it != "NONE" }?.let { Watch.musicPkg ?: musicPackageFallback() } ?: "",
            nowMs = now
        )
    }

    private fun readBattery() {
        try {
            val i: Intent? = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (i != null) {
                val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                if (level >= 0 && scale > 0) batt = Math.round(level * 100f / scale).coerceIn(0, 100)
                val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }
        } catch (e: Exception) {
            // Keep the last known value.
        }
    }

    private fun readWifi() {
        wifi = try {
            Settings.Global.getInt(context.contentResolver, "wifi_on", 0) == 1
        } catch (e: Exception) {
            false
        }
    }

    /** Package of the current player, even when it is paused (musicPkg is set only while playing). */
    private fun musicPackageFallback(): String = try {
        Watch.controller?.packageName ?: ""
    } catch (e: Exception) {
        ""
    }
}
