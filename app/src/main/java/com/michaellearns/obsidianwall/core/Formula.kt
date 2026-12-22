package com.michaellearns.obsidianwall.core

/** The live values a design can show. */
data class FormulaData(
    val time: String = "00:00",
    val time12: String = "12:00 AM",
    val date: String = "",
    val day: String = "",
    val batt: Int = 100,
    val charging: Boolean = false,
    val wifi: Boolean = false
)

/**
 * Turns text like "BAT \$batt\$" into "BAT 82".
 * Tokens are written between two dollar signs: \$time\$, \$date\$, \$batt\$ and so on.
 * An unknown token stays as typed, so a mistake is easy to see.
 */
object Formula {
    data class Token(val name: String, val what: String, val example: String)

    val TOKENS: List<Token> = listOf(
        Token("time", "Time in 24 hours", "20:34"),
        Token("time12", "Time with AM or PM", "8:34 PM"),
        Token("date", "Day, date and month", "MON 22 DEC"),
        Token("day", "Day name", "Monday"),
        Token("batt", "Battery percent, a number", "82"),
        Token("charging", "CHARGING when on charge, empty when not", "CHARGING"),
        Token("wifi", "ON or OFF", "ON")
    )

    private val tokenRegex = Regex("\\$([A-Za-z0-9_]+)\\$")

    fun render(template: String, data: FormulaData): String =
        tokenRegex.replace(template) { m ->
            when (m.groupValues[1].lowercase()) {
                "time" -> data.time
                "time12" -> data.time12
                "date" -> data.date
                "day" -> data.day
                "batt" -> data.batt.coerceIn(0, 100).toString()
                "charging" -> if (data.charging) "CHARGING" else ""
                "wifi" -> if (data.wifi) "ON" else "OFF"
                else -> m.value
            }
        }

    /** The first number in the rendered text, or null. Used by progress bars. */
    fun number(template: String, data: FormulaData): Float? =
        render(template, data).trim().removeSuffix("%").trim().toFloatOrNull()

    /** Progress bar fill as 0..1. The value is read as a percent (0 to 100). */
    fun progress(template: String, data: FormulaData): Float {
        val n = number(template, data) ?: return 0f
        return (n / 100f).coerceIn(0f, 1f)
    }

    /** A fixed sample for help pages and previews. */
    fun sample(): FormulaData = FormulaData(
        time = "20:34", time12 = "8:34 PM", date = "MON 22 DEC", day = "Monday",
        batt = 82, charging = false, wifi = true
    )
}

/** Small pure rules for tap actions. */
object TapRules {
    /** Accepts only http and https links. Returns the trimmed link or null. */
    fun validUrl(raw: String?): String? {
        val u = raw?.trim() ?: return null
        if (u.length < 8 || u.contains(' ')) return null
        if (!u.startsWith("http://", ignoreCase = true) && !u.startsWith("https://", ignoreCase = true)) return null
        val afterScheme = u.substringAfter("://")
        if (afterScheme.isEmpty() || afterScheme.startsWith("/")) return null
        return u
    }

    fun validPackage(raw: String?): String? {
        val p = raw?.trim() ?: return null
        if (p.isEmpty() || p.contains(' ')) return null
        return if (Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$").matches(p)) p else null
    }
}
