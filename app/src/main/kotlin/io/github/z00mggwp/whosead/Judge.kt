package io.github.z00mggwp.whosead

/** An activity came to the front. */
data class Shown(val time: Long, val app: String, val screen: String)

/** What has to be known about an app to judge it. */
data class About(val hasIcon: Boolean, val system: Boolean, val home: Boolean = false)

enum class Sign { AD, HIDDEN, OVER, NONE }

/** One stay of an app on the screen. [over] is the app that was there before. */
data class Visit(val time: Long, val app: String, val sign: Sign, val over: String?)

data class Suspect(val app: String, val sign: Sign, val last: Long, val times: Int)

/** Decides without Android, so that it can be tested on any computer. */
object Judge {
    /** Beginnings of the full screen ads of the common ad networks. */
    private val AD_SCREENS = listOf(
        "com.google.android.gms.ads.", "com.google.android.ads.", "com.applovin.", "com.unity3d.ads.",
        "com.unity3d.services.ads.", "com.facebook.ads.", "com.ironsource.", "com.vungle.",
        "com.mbridge.msdk.", "com.bytedance.sdk.openadsdk.", "com.inmobi.ads.", "com.chartboost.sdk.",
        "com.startapp.sdk.ads.", "com.adcolony.sdk.", "com.fyber.inneractive.", "com.yandex.mobile.ads.",
        "com.smaato.sdk.", "com.tapjoy.", "com.bigossp.", "com.my.target.", "net.pubnative.", "io.bidmachine.",
    )

    fun isAd(screen: String) = AD_SCREENS.any { screen.startsWith(it) }

    fun visits(shown: List<Shown>, self: String, about: (String) -> About): List<Visit> {
        val visits = ArrayList<Visit>()
        val lastScreen = HashMap<String, String>()
        var front: String? = null
        for (s in shown.sortedBy { it.time }) {
            if (s.app != front && s.app != self) {
                val app = about(s.app)
                val before = front?.takeIf { it != self }
                val sign = when {
                    app.system || app.home -> Sign.NONE
                    // Going back to an app that was left while it showed an ad is not a pop-up.
                    isAd(s.screen) && lastScreen[s.app] != s.screen -> Sign.AD
                    !app.hasIcon -> Sign.HIDDEN
                    before != null && !about(before).home && !about(before).system -> Sign.OVER
                    else -> Sign.NONE
                }
                if (!app.home) visits += Visit(s.time, s.app, sign, before?.takeIf { !about(it).home })
            }
            front = s.app
            lastScreen[s.app] = s.screen
        }
        return visits
    }

    /** An ad is proof, a missing icon only a reason to look. Opening over another app is normal. */
    fun suspects(visits: List<Visit>): List<Suspect> = visits
        .filter { it.sign == Sign.AD || it.sign == Sign.HIDDEN }
        .groupBy { it.app }
        .map { (app, all) ->
            val sign = if (all.any { it.sign == Sign.AD }) Sign.AD else Sign.HIDDEN
            val same = all.filter { it.sign == sign }
            Suspect(app, sign, same.maxOf { it.time }, same.size)
        }
        .sortedWith(compareBy<Suspect> { it.sign }.thenByDescending { it.last })
}
