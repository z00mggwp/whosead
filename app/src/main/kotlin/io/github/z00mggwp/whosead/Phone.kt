package io.github.z00mggwp.whosead

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Process

/** Everything that is asked of Android. */
class Phone(private val context: Context) {
    private val packages = context.packageManager
    private val known = HashMap<String, About>()

    private val homes: Set<String> = packages
        .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)
        .map { it.activityInfo.packageName }
        // Settings has a home screen of its own for the first start.
        .filter { it != "com.android.settings" }.toSet()

    fun allowed(): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION")
        val mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun shown(since: Long, until: Long): List<Shown> {
        val events = context.getSystemService(UsageStatsManager::class.java).queryEvents(since, until) ?: return emptyList()
        val list = ArrayList<Shown>()
        val event = UsageEvents.Event()
        while (events.getNextEvent(event)) {
            // 1 is MOVE_TO_FOREGROUND, called ACTIVITY_RESUMED since Android 10.
            if (event.eventType == 1) list += Shown(event.timeStamp, event.packageName, event.className ?: "")
        }
        return list
    }

    fun about(app: String): About = known.getOrPut(app) {
        val info = find(app)
        // An app that is gone cannot be judged any more: only its ads count.
        About(
            hasIcon = info == null || packages.getLaunchIntentForPackage(app) != null,
            system = info != null && info.flags and ApplicationInfo.FLAG_SYSTEM != 0,
            home = app in homes,
        )
    }

    fun name(app: String): String = find(app)?.loadLabel(packages)?.toString() ?: app

    fun icon(app: String): Drawable = find(app)?.loadIcon(packages) ?: packages.defaultActivityIcon

    fun installed(app: String) = find(app) != null

    private fun find(app: String): ApplicationInfo? = try {
        packages.getApplicationInfo(app, 0)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }
}
