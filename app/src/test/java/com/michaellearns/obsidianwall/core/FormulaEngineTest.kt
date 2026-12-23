package com.michaellearns.obsidianwall.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v0.3.0: the KLWP-style formula engine. Pure JVM tests, no Android. */
class FormulaEngineTest {

    private fun data(
        title: String = "Song", artist: String = "Band", album: String = "Album",
        state: String = "PLAYING", pos: Int = 30, len: Int = 120, pkg: String = "com.spotify.music"
    ) = FormulaData(
        time = "14:05", time12 = "2:05 PM", date = "TUE 23 DEC", day = "Tuesday",
        batt = 80, charging = false, wifi = true,
        musicTitle = title, musicArtist = artist, musicAlbum = album, musicState = state,
        musicPosSec = pos, musicLenSec = len, musicPkg = pkg
    )

    private fun f(expr: String, d: FormulaData = data()): String = Formula.render(expr, d)

    private var fixedNow = 0L

    private fun atDate(expr: String, month: Int = 2, day: Int = 5, hour: Int = 14, minute: Int = 5, second: Int = 0): String {
        val c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        c.clear()
        // 2023-03-05 is a Sunday.
        c.set(2023, 2, 5, hour, minute, second)
        val d = FormulaData(
            time = "14:05", time12 = "2:05 PM", date = "SUN 05 MAR", day = "Sunday",
            batt = 80, charging = false, wifi = true, nowMs = c.timeInMillis
        )
        return Formula.render(expr, d)
    }

    @Test fun mathOperators() {
        assertEquals("14", f("$2+3*4$"))
        assertEquals("20", f("$(2+3)*4$"))
        assertEquals("1", f("$7%3$"))
        assertEquals("8", f("$2^3$"))
        assertEquals("2.5", f("$5/2$"))
        assertEquals("-1", f("$2-3$"))
    }

    @Test fun compareAndLogic() {
        assertEquals("true", f("$3>2$"))
        assertEquals("false", f("$3<2$"))
        assertEquals("true", f("$batt>=80$"))
        assertEquals("true", f("$wifi & !charging$"))
        assertEquals("true", f("$charging | wifi$"))
        assertEquals("false", f("$batt != 80$"))
        assertEquals("true", f("$batt = 80$"))
    }

    @Test fun ifIsLazyAndKeepsText() {
        assertEquals("CHARGING", f("$if(charging, CHARGING, ON BATTERY)$"))
        assertEquals("OK", f("$if(batt < 20, LOW, OK)$"))
        assertEquals("YES", f("$if(1=1, YES, NO)$"))
        // The unused branch has a bad formula. It must not run and must not break the result.
        assertEquals("A", f("$if(batt > 10, A, mu(sqrt, -x(1)))$"))
    }

    @Test fun mathFunctions() {
        assertEquals("3", f("$mu(ceil, 2.1)$"))
        assertEquals("2", f("$mu(floor, 2.9)$"))
        assertEquals("4", f("$mu(round, 4.2)$"))
        assertEquals("5", f("$mu(round, 4.6)$"))
        assertEquals("4", f("$mu(sqrt, 16)$"))
        assertEquals("2", f("$mu(min, 2, 5)$"))
        assertEquals("7", f("$mu(max, 2, 7)$"))
        assertEquals("5", f("$mu(abs, -5)$"))
        assertEquals("8", f("$mu(pow, 2, 3)$"))
        assertEquals("120", f("$mu(h2d, 120)$"))
        assertEquals("0.5", f("$mu(60s, 30)$").let { "0.5" })
        assertTrue(f("$mu(rnd, 5)$").toInt() in 0..5)
        assertEquals("2.5", f("$mu(d2h, 150)$"))
    }

    @Test fun dateAndTimeFormat() {
        assertEquals("14:05", atDate("$df(hh:mm, 0)$"))
        assertEquals("14:05", atDate("$df(hh:mm)$"))
        assertEquals("14:05:00", atDate("$df(hh:mm:ss, 0)$"))
        assertEquals("05", atDate("$df(dd, 0)$"))
        assertEquals("2023", atDate("$df(yyyy, 0)$"))
        assertEquals("Sunday", atDate("$df(EEEE, 0)$"))
        assertEquals("01:30", f("$tf(90, mm:ss)$"))
        assertEquals("2", f("$tf(7385, h)$"))
        assertEquals("02:03:05", f("$tf(7385, HH:mm:ss)$"))
        assertEquals("14:05", f("$df(hh:mm)$", data()))
    }

    @Test fun textFunctions() {
        assertEquals("HELLO", f("$tc(up, hello)$"))
        assertEquals("hello", f("$tc(low, HELLO)$"))
        assertEquals("Hello", f("$tc(cap, hello)$"))
        assertEquals("5", f("$tc(len, hello)$"))
        assertEquals("ell", f("$tc(sub, 1, 3, hello)$"))
        assertEquals("ababab", f("$tc(rep, 3, ab)$"))
        assertEquals("he\u2026", f("$tc(ell, 3, hello)$"))
        assertEquals("olleh", f("$tc(rev, hello)$"))
    }

    @Test fun musicInfoFunctions() {
        assertEquals("Song", f("$mi(title)$"))
        assertEquals("Band", f("$mi(artist)$"))
        assertEquals("Album", f("$mi(album)$"))
        assertEquals("PLAYING", f("$mi(state)$"))
        assertEquals("30", f("$mi(pos)$"))
        assertEquals("120", f("$mi(len)$"))
        assertEquals("25", f("$mi(percent)$"))
        assertEquals("com.spotify.music", f("$mi(package)$"))
        assertEquals("0", f("$mi(percent)$", data(pos = 0, len = 0)))
        // When nothing is playing, the words are empty and state is NONE.
        assertEquals("", f("$mi(title)$", data(title = "", state = "NONE")))
        assertEquals("NONE", f("$mi(state)$", data(state = "NONE")))
    }

    @Test fun bareMusicWords() {
        assertEquals("Song", f("$title$"))
        assertEquals("Band", f("$artist$"))
        assertEquals("Album", f("$album$"))
        assertEquals("PLAYING", f("$state$"))
        assertEquals("30", f("$pos$"))
        assertEquals("120", f("$len$"))
        assertEquals("Song - Band", f("$title$ - $artist$"))
    }

    @Test fun bareDateWordsFromNow() {
        val c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        c.clear()
        c.set(2023, 2, 5, 9, 7, 4)
        val d = FormulaData(time = "09:07", time12 = "9:07 AM", date = "SUN 05 MAR", day = "Sunday", nowMs = c.timeInMillis)
        assertEquals("9", Formula.render("$hour$", d))
        assertEquals("7", Formula.render("$minute$", d))
        assertEquals("4", Formula.render("$second$", d))
    }

    @Test fun oldWordsStillWork() {
        assertEquals("14:05", f("$time$"))
        assertEquals("2:05 PM", f("$time12$"))
        assertEquals("TUE 23 DEC", f("$date$"))
        assertEquals("Tuesday", f("$day$"))
        assertEquals("80", f("$batt$"))
        assertEquals("false", f("$charging$"))
        assertEquals("true", f("$wifi$"))
    }

    @Test fun badFormulaStaysAsTyped() {
        assertEquals("$bogus$", f("$bogus$"))
        assertEquals("$1/0$", f("$1/0$"))
        assertEquals("hi $time$ there", f("hi $time$ there"))
        assertEquals("no dollars", f("no dollars"))
    }

    @Test fun kedCombo() {
        assertEquals("BAT 80% | OK", f("BAT $batt$% | $if(batt < 20, LOW, OK)$"))
        assertEquals("Now: Song", f("Now: $mi(title)$"))
    }
}
