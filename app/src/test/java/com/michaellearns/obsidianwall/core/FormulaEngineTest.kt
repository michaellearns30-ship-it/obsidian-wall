package com.michaellearns.obsidianwall.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class FormulaEngineTest {

    private val sample = Formula.sample()

    @Test
    fun arithmeticFollowsNormalPrecedence() {
        assertEquals("3", Formula.render("\$1 + 2\$", sample))
        assertEquals("14", Formula.render("\$2 * (3 + 4)\$", sample))
        assertEquals("11", Formula.render("\$3 + 4 * 2\$", sample))
        assertEquals("9", Formula.render("\$(1 + 2) * 3\$", sample))
        assertEquals("2.5", Formula.render("\$10 / 4\$", sample))
        assertEquals("1", Formula.render("\$10 % 3\$", sample))
        assertEquals("8", Formula.render("\$2 ^ 3\$", sample))
        assertEquals("2", Formula.render("\$-3 + 5\$", sample))
        assertEquals("-3", Formula.render("\$0 - 3\$", sample))
        assertEquals("0.3", Formula.render("\$0.1 + 0.2\$", sample))
    }

    @Test
    fun liveWordsWorkInsideMath() {
        assertEquals("BAT 83", Formula.render("BAT \$batt + 1\$", sample))
        assertEquals("18", Formula.render("\$100 - batt\$", sample))
        assertEquals("41", Formula.render("\$batt / 2\$", sample))
        assertEquals("82%", Formula.render("\$batt + \"%\"\$", sample))
        assertEquals("BAT 82", Formula.render("BAT \$batt\$", sample))
    }

    @Test
    fun comparisonsReturnOneOrZero() {
        assertEquals("1", Formula.render("\$batt = 82\$", sample))
        assertEquals("1", Formula.render("\$batt == 82\$", sample))
        assertEquals("0", Formula.render("\$batt != 82\$", sample))
        assertEquals("1", Formula.render("\$batt > 50\$", sample))
        assertEquals("1", Formula.render("\$batt <= 82\$", sample))
        assertEquals("0", Formula.render("\$batt < 82\$", sample))
        assertEquals("1", Formula.render("\$state = PLAYING\$", sample))
        assertEquals("1", Formula.render("\$mi(state) = PLAYING\$", sample))
        assertEquals("0", Formula.render("\$mi(state) = PAUSED\$", sample))
    }

    @Test
    fun logicAndIfPickTheRightBranch() {
        assertEquals("OK", Formula.render("\$if(batt < 20, LOW, OK)\$", sample))
        assertEquals("LOW", Formula.render("\$if(batt < 90, \"LOW\", \"OK\")\$", sample))
        assertEquals("YES", Formula.render("\$if(batt >= 82 & wifi = ON, YES, NO)\$", sample))
        assertEquals("YES", Formula.render("\$if(batt < 10 | wifi = ON, YES, NO)\$", sample))
        assertEquals("NO", Formula.render("\$if(batt < 10 | wifi = OFF, YES, NO)\$", sample))
        assertEquals("YES", Formula.render("\$if(!(batt < 10), YES, NO)\$", sample))
        assertEquals("A", Formula.render("\$if(1, A, B)\$", sample))
        assertEquals("B", Formula.render("\$if(0, A, B)\$", sample))
        assertEquals("inner", Formula.render("\$if(batt = 82, if(wifi = ON, inner, other), none)\$", sample))
        // The branch that is not taken is not calculated, so a zero divide there is harmless.
        assertEquals("OK", Formula.render("\$if(1, OK, 1 / 0)\$", sample))
        assertEquals("B", Formula.render("\$if(mi(state) = PAUSED, A, B)\$", sample))
    }

    @Test
    fun mathUtilities() {
        assertEquals("3", Formula.render("\$mu(ceil, 2.1)\$", sample))
        assertEquals("2", Formula.render("\$mu(floor, 2.9)\$", sample))
        assertEquals("3", Formula.render("\$mu(sqrt, 9)\$", sample))
        assertEquals("3", Formula.render("\$mu(round, 2.8)\$", sample))
        assertEquals("2.86", Formula.render("\$mu(round, 2.858284, 2)\$", sample))
        assertEquals("1", Formula.render("\$mu(min, 1, 3)\$", sample))
        assertEquals("3", Formula.render("\$mu(max, 1, 3)\$", sample))
        assertEquals("1", Formula.render("\$mu(abs, -1)\$", sample))
        assertEquals("0", Formula.render("\$mu(cos, 90)\$", sample))
        assertEquals("1", Formula.render("\$mu(sin, 90)\$", sample))
        assertEquals("8", Formula.render("\$mu(pow, 2, 3)\$", sample))
        assertEquals("3", Formula.render("\$mu(log, 1000)\$", sample))
        assertEquals("0", Formula.render("\$mu(ln, 1)\$", sample))
        assertEquals("95", Formula.render("\$mu(h2d, \"5F\")\$", sample))
        assertEquals("7B", Formula.render("\$mu(d2h, 123)\$", sample))
        val rnd = Formula.render("\$mu(rnd, 1, 10)\$", sample).toDouble()
        assertTrue(rnd >= 1.0 && rnd <= 10.0)
        // MU also takes the function name in quotes.
        assertEquals("2", Formula.render("\$mu(\"floor\", 2.9)\$", sample))
    }

    @Test
    fun dateFormatFunction() {
        val ms = 1_700_000_000_000L
        val d = sample.copy(nowMs = ms)
        val expectedDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ms))
        val expectedTime = SimpleDateFormat("HH:mm", Locale.US).format(Date(ms))
        assertEquals(expectedDate, Formula.render("\$df(\"yyyy-MM-dd\")\$", d))
        assertEquals(expectedTime, Formula.render("\$df(\"HH:mm\")\$", d))
        // Second argument is a time in seconds since 1970.
        assertEquals(
            SimpleDateFormat("yyyy", Locale.US).format(Date(0L)),
            Formula.render("\$df(\"yyyy\", 0)\$", d)
        )
    }

    @Test
    fun timeSpanFunction() {
        assertEquals("02:05", Formula.render("\$tf(125, mm:ss)\$", sample))
        assertEquals("01:01:01", Formula.render("\$tf(3661, HH:mm:ss)\$", sample))
        assertEquals("00:42", Formula.render("\$tf(pos, mm:ss)\$", sample))
        assertEquals("00:00", Formula.render("\$tf(-5, mm:ss)\$", sample))
        assertEquals("3:34", Formula.formatSpan(214, "m:ss"))
    }

    @Test
    fun textConverter() {
        assertEquals("ABC", Formula.render("\$tc(up, \"abc\")\$", sample))
        assertEquals("abc", Formula.render("\$tc(low, \"ABC\")\$", sample))
        assertEquals("Hello World", Formula.render("\$tc(cap, \"hello world\")\$", sample))
        assertEquals("5", Formula.render("\$tc(len, \"hello\")\$", sample))
        assertEquals("ell", Formula.render("\$tc(sub, \"hello\", 1, 4)\$", sample))
        assertEquals("ababab", Formula.render("\$tc(rep, \"ab\", 3)\$", sample))
        assertEquals("cba", Formula.render("\$tc(rev, \"abc\")\$", sample))
        assertEquals("hello\u2026", Formula.render("\$tc(ell, \"hello world\", 5)\$", sample))
        assertEquals("ABC!", Formula.render("\$tc(up, \"abc\") + \"!\"\$", sample))
        assertEquals("hello", Formula.render("\$tc(low, 'HELLO')\$", sample))
    }

    @Test
    fun musicInfoFunctionAndWords() {
        assertEquals("Midnight City", Formula.render("\$mi(title)\$", sample))
        assertEquals("M83", Formula.render("\$mi(artist)\$", sample))
        assertEquals("Hurry Up", Formula.render("\$mi(album)\$", sample))
        assertEquals("PLAYING", Formula.render("\$mi(state)\$", sample))
        assertEquals("42", Formula.render("\$mi(pos)\$", sample))
        assertEquals("214", Formula.render("\$mi(len)\$", sample))
        assertEquals("com.spotify.music", Formula.render("\$mi(package)\$", sample))
        assertEquals("PLAYING", Formula.render("\$state\$", sample))
        assertEquals("Midnight City", Formula.render("\$title\$", sample))
        assertEquals("214", Formula.render("\$len\$", sample))
        assertEquals("00:42 / 03:34", Formula.render("\$tf(mi(pos), mm:ss)\$ / \$tf(mi(len), mm:ss)\$", sample))
        assertEquals("", Formula.render("\$mi(cover)\$", sample))
        val pct = Formula.render("\$mi(percent)\$", sample).toDouble()
        assertTrue(pct > 19.0 && pct < 20.0)
        val quiet = sample.copy(musicTitle = "", musicState = "NONE", musicLenSec = 0, musicPosSec = 0)
        assertEquals("", Formula.render("\$title\$", quiet))
        assertEquals("0", Formula.render("\$mi(percent)\$", quiet))
    }

    @Test
    fun hourMinuteAndSecondFollowTheClock() {
        val ms = 1_700_000_000_000L
        val cal = Calendar.getInstance().apply { timeInMillis = ms }
        val d = sample.copy(nowMs = ms)
        assertEquals(cal.get(Calendar.HOUR_OF_DAY).toString(), Formula.render("\$hour\$", d))
        assertEquals(cal.get(Calendar.MINUTE).toString(), Formula.render("\$minute\$", d))
        assertEquals(cal.get(Calendar.SECOND).toString(), Formula.render("\$second\$", d))
    }

    @Test
    fun badFormulasStayAsTypedAndGoodTextSurvives() {
        assertEquals("\$1 +\$", Formula.render("\$1 +\$", sample))
        assertEquals("\$1 / 0\$", Formula.render("\$1 / 0\$", sample))
        assertEquals("\$foo(1)\$", Formula.render("\$foo(1)\$", sample))
        assertEquals("\$if(1, 2)\$", Formula.render("\$if(1, 2)\$", sample))
        assertEquals("\$unknown\$", Formula.render("\$unknown\$", sample))
        assertEquals("BAT 82 and \$1 / 0\$", Formula.render("BAT \$batt\$ and \$1 / 0\$", sample))
        assertEquals("a \$batt", Formula.render("a \$batt", sample))
        assertEquals("\$ batt \$", Formula.render("\$ batt \$", sample))
        assertEquals("\$time \$ ", Formula.render("\$time \$ ", sample))
        assertEquals("", Formula.render("", sample))
        assertEquals("no formulas here", Formula.render("no formulas here", sample))
        // A function with too few arguments is a mistake, not a crash.
        assertNull(Formula.evalFormula("mu(pow, 2)", sample))
        assertEquals("\$mu(pow, 2)\$", Formula.render("\$mu(pow, 2)\$", sample))
    }

    @Test
    fun progressAndNumberWorkWithFormulas() {
        assertEquals(1f, Formula.progress("\$batt + 18\$", sample), 0.001f)
        assertEquals(41f, Formula.number("\$batt / 2\$", sample)!!, 0.001f)
        assertEquals(0.5f, Formula.progress("\$if(batt > 50, 50, 10)\$", sample), 0.001f)
        assertNull(Formula.number("\$1 / 0\$", sample))
    }
}
