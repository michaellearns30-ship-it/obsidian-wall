package com.michaellearns.obsidianwall.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormulaTest {

    private val sample = FormulaData(
        time = "20:34", time12 = "8:34 PM", date = "MON 22 DEC", day = "Monday",
        batt = 82, charging = false, wifi = true
    )

    @Test
    fun eachTokenRendersTheLiveValue() {
        assertEquals("20:34", Formula.render("\$time\$", sample))
        assertEquals("8:34 PM", Formula.render("\$time12\$", sample))
        assertEquals("MON 22 DEC", Formula.render("\$date\$", sample))
        assertEquals("Monday", Formula.render("\$day\$", sample))
        assertEquals("82", Formula.render("\$batt\$", sample))
        assertEquals("ON", Formula.render("\$wifi\$", sample))
        assertEquals("", Formula.render("\$charging\$", sample))
    }

    @Test
    fun chargingAndWifiOff() {
        val d = sample.copy(batt = 15, charging = true, wifi = false)
        assertEquals("CHARGING", Formula.render("\$charging\$", d))
        assertEquals("OFF", Formula.render("\$wifi\$", d))
        assertEquals("BAT 15 CHARGING", Formula.render("BAT \$batt\$ \$charging\$", d))
    }

    @Test
    fun tokensMixWithPlainText() {
        assertEquals("BAT 82", Formula.render("BAT \$batt\$", sample))
        assertEquals("WIFI ON", Formula.render("WIFI \$wifi\$", sample))
        assertEquals("Monday, MON 22 DEC at 20:34", Formula.render("\$day\$, \$date\$ at \$time\$", sample))
        assertEquals("plain words", Formula.render("plain words", sample))
        assertEquals("", Formula.render("", sample))
    }

    @Test
    fun tokensIgnoreCaseAndKeepSurroundingText() {
        assertEquals("82 20:34", Formula.render("\$BATT\$ \$Time\$", sample))
        assertEquals("[82]", Formula.render("[\$batt\$]", sample))
    }

    @Test
    fun unknownOrUnclosedTokensStayAsTyped() {
        assertEquals("\$foo\$", Formula.render("\$foo\$", sample))
        assertEquals("x \$batt", Formula.render("x \$batt", sample))
        assertEquals("$ batt $", Formula.render("$ batt $", sample))
        assertEquals("\$time", Formula.render("\$time", sample))
        assertEquals("\$time \$ ", Formula.render("\$time \$ ", sample))
    }

    @Test
    fun batteryIsClampedTo0To100() {
        assertEquals("100", Formula.render("\$batt\$", sample.copy(batt = 140)))
        assertEquals("0", Formula.render("\$batt\$", sample.copy(batt = -5)))
    }

    @Test
    fun progressReadsPercentFromWordOrNumber() {
        assertEquals(0.82f, Formula.progress("\$batt\$", sample), 0.001f)
        assertEquals(0.5f, Formula.progress("50", sample), 0.001f)
        assertEquals(0.82f, Formula.progress("\$batt\$%", sample), 0.001f)
        assertEquals(1f, Formula.progress("\$batt\$", sample.copy(batt = 100)), 0.001f)
        assertEquals(0f, Formula.progress("\$batt\$", sample.copy(batt = 0)), 0.001f)
    }

    @Test
    fun progressClampsAndSurvivesBadInput() {
        assertEquals(1f, Formula.progress("250", sample), 0.001f)
        assertEquals(0f, Formula.progress("-40", sample), 0.001f)
        assertEquals(0f, Formula.progress("\$foo\$", sample), 0.001f)
        assertEquals(0f, Formula.progress("", sample), 0.001f)
        assertEquals(0f, Formula.progress("abc", sample), 0.001f)
    }

    @Test
    fun numberReadsPlainValues() {
        assertEquals(82f, Formula.number("\$batt\$", sample)!!, 0.001f)
        assertEquals(50f, Formula.number(" 50 ", sample)!!, 0.001f)
        assertNull(Formula.number("abc", sample))
        assertNull(Formula.number("", sample))
    }

    @Test
    fun helpListsEveryTokenTheCodeUnderstands() {
        val names = Formula.TOKENS.map { it.name }.toSet()
        assertEquals(
            setOf(
                "time", "time12", "date", "day", "batt", "charging", "wifi",
                "hour", "minute", "second", "title", "artist", "album", "state", "pos", "len"
            ),
            names
        )
        for (t in Formula.TOKENS) {
            val out = Formula.render("\$${t.name}\$", Formula.sample())
            assertTrue("token ${t.name} should render", out != "\$${t.name}\$")
        }
    }

    @Test
    fun sampleShowsBatteryAndWifi() {
        val s = Formula.sample()
        assertEquals("82", Formula.render("\$batt\$", s))
        assertEquals("ON", Formula.render("\$wifi\$", s))
    }

    @Test
    fun validUrlsAcceptOnlyHttpAndHttps() {
        assertEquals("https://example.com", TapRules.validUrl("https://example.com"))
        assertEquals("http://example.com/a?b=1", TapRules.validUrl("  http://example.com/a?b=1  "))
        assertEquals("HTTPS://Example.com", TapRules.validUrl("HTTPS://Example.com"))
        assertNull(TapRules.validUrl(null))
        assertNull(TapRules.validUrl(""))
        assertNull(TapRules.validUrl("example.com"))
        assertNull(TapRules.validUrl("ftp://example.com"))
        assertNull(TapRules.validUrl("javascript:alert(1)"))
        assertNull(TapRules.validUrl("https://"))
        assertNull(TapRules.validUrl("https:///path"))
        assertNull(TapRules.validUrl("https://exa mple.com"))
        assertNull(TapRules.validUrl("http:/example.com"))
    }

    @Test
    fun validPackagesLookLikeAndroidPackageNames() {
        assertEquals("com.brave.browser", TapRules.validPackage("com.brave.browser"))
        assertEquals("com.example", TapRules.validPackage(" com.example "))
        assertNull(TapRules.validPackage(null))
        assertNull(TapRules.validPackage(""))
        assertNull(TapRules.validPackage("chrome"))
        assertNull(TapRules.validPackage("com..bad"))
        assertNull(TapRules.validPackage("com.bad space"))
        assertNull(TapRules.validPackage("1com.example"))
    }
}
