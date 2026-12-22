import io.github.z00mggwp.whosead.*
import org.junit.Assert.*
import org.junit.Test

class JudgeTest {
    private val apps = mapOf(
        "home" to About(hasIcon = false, system = true, home = true),
        "settings" to About(hasIcon = true, system = true),
        "chat" to About(hasIcon = true, system = false),
        "browser" to About(hasIcon = true, system = false),
        "game" to About(hasIcon = true, system = false),
        "ghost" to About(hasIcon = false, system = false),
    )
    private val ad = "com.google.android.gms.ads.AdActivity"

    private fun visits(vararg shown: Pair<String, String>) = Judge.visits(
        shown.mapIndexed { i, (app, screen) -> Shown(i * 1000L, app, screen) }, "self") { apps.getValue(it) }

    private fun signs(vararg shown: Pair<String, String>) = visits(*shown).map { it.app to it.sign }

    @Test fun adOverAnotherAppIsCaught() {
        val visits = visits("home" to "Home", "chat" to "Main", "game" to ad, "chat" to "Main")
        assertEquals(listOf(Suspect("game", Sign.AD, 2000, 1)), Judge.suspects(visits))
        assertEquals("chat", visits[1].over)
    }

    @Test fun adOverTheHomeScreenIsCaught() =
        assertEquals(listOf("game" to Sign.AD), signs("home" to "Home", "game" to ad, "home" to "Home"))

    @Test fun adInsideAnOpenGameIsNormal() =
        assertEquals(listOf("game" to Sign.NONE), signs("home" to "Home", "game" to "Main", "game" to ad, "game" to "Main"))

    @Test fun returningToAnAdIsNotAPopUp() = assertEquals(
        listOf("game" to Sign.NONE, "game" to Sign.NONE),
        signs("home" to "Home", "game" to "Main", "game" to ad, "home" to "Home", "game" to ad))

    @Test fun appWithoutIconIsWorthALook() =
        assertEquals(listOf(Sign.HIDDEN), Judge.suspects(visits("home" to "Home", "ghost" to "Offer")).map { it.sign })

    @Test fun openingALinkAccusesNobody() {
        val visits = visits("home" to "Home", "chat" to "Main", "browser" to "Tab")
        assertEquals(Sign.OVER, visits.last().sign)
        assertTrue(Judge.suspects(visits).isEmpty())
    }

    @Test fun systemAppsAndSelfAreLeftAlone() {
        assertEquals(listOf("settings" to Sign.NONE), signs("chat" to "Main", "settings" to ad).drop(1))
        assertEquals(listOf("chat"), visits("chat" to "Main", "self" to "MainActivity").map { it.app })
    }

    @Test fun proofComesBeforeSuspicionAndIsCounted() {
        val found = Judge.suspects(visits("ghost" to "Offer", "game" to ad, "home" to "Home", "ghost" to ad, "chat" to "Main", "ghost" to "Offer"))
        assertEquals(listOf("ghost" to Sign.AD, "game" to Sign.AD), found.map { it.app to it.sign })
        assertEquals(1, found[0].times)
    }

    @Test fun orderOfTheListDoesNotMatter() {
        val shown = listOf(Shown(2, "game", ad), Shown(1, "chat", "Main"))
        assertEquals(listOf("chat", "game"), Judge.visits(shown, "self") { apps.getValue(it) }.map { it.app })
    }

    @Test fun similarNamesAreNotAds() {
        assertFalse(Judge.isAd("com.example.ads.Main"))
        assertFalse(Judge.isAd("com.facebook.adsmanager.Main"))
        assertTrue(Judge.isAd("com.applovin.adview.AppLovinFullscreenActivity"))
    }
}
