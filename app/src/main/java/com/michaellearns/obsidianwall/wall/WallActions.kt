package com.michaellearns.obsidianwall.wall

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.michaellearns.obsidianwall.core.TapAction
import com.michaellearns.obsidianwall.core.TapKind
import com.michaellearns.obsidianwall.core.TapRules

/** Runs a layer's tap action from the wallpaper or from the editor. */
object WallActions {
    fun run(context: Context, action: TapAction): Boolean {
        if (!action.isSet) return false
        return try {
            when (action.kind) {
                TapKind.APP -> {
                    val pkg = TapRules.validPackage(action.value) ?: return false
                    val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    true
                }
                TapKind.URL -> {
                    val url = TapRules.validUrl(action.value) ?: return false
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    true
                }
                TapKind.MUSIC -> {
                    // Sends play/pause, next, previous or stop to the current music player.
                    // Needs notification access; with access off nothing happens.
                    Watch.control(action.value)
                }
                TapKind.NONE -> false
            }
        } catch (e: Exception) {
            false
        }
    }
}
