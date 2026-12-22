package com.e80.receiver.commands

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import com.e80.receiver.accessibility.E80AccessibilityService
import com.e80.shared.protocol.Action
import com.e80.shared.protocol.TvApp

/**
 * Executes validated remote actions using supported Android APIs only.
 * Anything not implemented returns an explicit "not supported" result instead of pretending to succeed.
 */
class CommandExecutor(context: Context) {

    private val appContext = context.applicationContext
    private val audio = appContext.getSystemService(AudioManager::class.java)

    /** Returns (success, errorMessageOrNull). */
    fun execute(action: Action, text: String?): Pair<Boolean, String?> = when (action) {
        Action.VOLUME_UP -> {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
            true to null
        }
        Action.VOLUME_DOWN -> {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
            true to null
        }
        Action.MUTE -> {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI)
            true to null
        }
        Action.BACK -> performGlobal(AccessibilityService.GLOBAL_ACTION_BACK)
        Action.HOME -> performGlobal(AccessibilityService.GLOBAL_ACTION_HOME)
        else -> false to "${action.name.lowercase()} is not supported by E80 RECEIVER yet"
    }

    /** Lists apps that explicitly expose a TV or standard launcher activity. */
    @Suppress("DEPRECATION")
    fun listApps(): List<TvApp> {
        val pm = appContext.packageManager
        val leanback = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val standard = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = (pm.queryIntentActivities(leanback, PackageManager.MATCH_ALL) +
            pm.queryIntentActivities(standard, PackageManager.MATCH_ALL))
        return resolved.asSequence()
            .mapNotNull { info ->
                val packageName = info.activityInfo?.packageName ?: return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().take(64)
                if (label.isBlank()) null else TvApp(packageName, label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
            .take(30)
            .toList()
    }

    /** Launches only a package returned by the launcher query, never arbitrary components. */
    @Suppress("DEPRECATION")
    fun launchApp(packageName: String): Pair<Boolean, String?> {
        val app = listApps().firstOrNull { it.packageName == packageName }
            ?: return false to "that app is not available in the TV launcher"
        val pm = appContext.packageManager
        val leanback = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER).setPackage(app.packageName)
        val standard = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(app.packageName)
        val target = if (pm.queryIntentActivities(leanback, PackageManager.MATCH_ALL).isNotEmpty()) leanback else standard
        target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { appContext.startActivity(target); true to null }
            .getOrElse { false to "could not launch ${app.label}" }
    }

    private fun performGlobal(globalAction: Int): Pair<Boolean, String?> {
        val service = E80AccessibilityService.instance
            ?: return false to "turn on E80 RECEIVER in Accessibility settings to use this"
        return if (service.performGlobalAction(globalAction)) true to null
        else false to "the TV refused the action"
    }
}
