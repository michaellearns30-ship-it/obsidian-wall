package com.michaellearns.obsidianwall.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** The live values a design can show. */
data class FormulaData(
    val time: String = "00:00",
    val time12: String = "12:00 AM",
    val date: String = "",
    val day: String = "",
    val batt: Int = 100,
    val charging: Boolean = false,
    val wifi: Boolean = false,
    val musicTitle: String = "",
    val musicArtist: String = "",
    val musicAlbum: String = "",
    val musicState: String = "NONE",
    val musicPosSec: Int = 0,
    val musicLenSec: Int = 0,
    val musicPkg: String = "",
    val nowMs: Long = System.currentTimeMillis()
)

/**
 * Turns text with formulas into live text.
 *
 * A formula sits between two dollar signs: `$time$`, `$batt$ + 1`, `$if(batt < 20, "low", "ok")$`.
 * A plain word between dollars is a live value (batt, time, title and so on).
 * Anything else between dollars is a small formula with numbers, words in quotes,
 * math (+ - * / % ^), comparisons (= != < > <= >=), logic (& | !), if(), and the
 * functions mu(), df(), tf(), tc() and mi().
 *
 * A word that is not known, or a formula with a mistake, stays as typed.
 * Caps do not matter inside a word or a function name.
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
        Token("wifi", "ON or OFF", "ON"),
        Token("hour", "Hour of day, 0 to 23", "20"),
        Token("minute", "Minute, 0 to 59", "34"),
        Token("second", "Second, 0 to 59", "5"),
        Token("title", "Music: track title", "Midnight City"),
        Token("artist", "Music: artist", "M83"),
        Token("album", "Music: album", "Hurry Up"),
        Token("state", "Music: PLAYING, PAUSED, STOPPED or NONE", "PLAYING"),
        Token("pos", "Music: track position in seconds", "42"),
        Token("len", "Music: track length in seconds", "214")
    )

    private val IDENT = Regex("^[A-Za-z_][A-Za-z0-9_]*$")

    /** A formula that cannot be read. Caught by [evalFormula], which then keeps the text as typed. */
    private class FormulaError : Exception()

    /** A value inside a formula: a number or a text. */
    private sealed class V {
        data class Num(val v: Double) : V()
        data class Str(val s: String) : V()
    }

    /** Turns a template like "BAT $batt$" into "BAT 82". */
    fun render(template: String, data: FormulaData): String {
        if (template.indexOf('$') < 0) return template
        val out = StringBuilder(template.length + 16)
        var i = 0
        while (i < template.length) {
            val start = template.indexOf('$', i)
            if (start < 0) {
                out.append(template, i, template.length)
                break
            }
            out.append(template, i, start)
            val end = template.indexOf('$', start + 1)
            if (end < 0) {
                out.append(template, start, template.length)
                break
            }
            val inner = template.substring(start + 1, end)
            val value = evalFormula(inner, data)
            if (value == null) {
                out.append('$').append(inner).append('$')
            } else {
                out.append(value)
            }
            i = end + 1
        }
        return out.toString()
    }

    /**
     * Evaluates what sits between two dollar signs. Returns null when it is not a
     * formula we know, so the caller can keep the original text.
     */
    fun evalFormula(inner: String, data: FormulaData): String? {
        val trimmed = inner.trim()
        if (trimmed.isEmpty()) return null
        // A plain word with spaces around it (like "$ time $") stayed as typed before formulas
        // had math. Keep that so old text does not change.
        if (inner != trimmed && IDENT.matches(trimmed)) return null
        if (IDENT.matches(trimmed)) return bareToken(trimmed, data)
        return try {
            val p = Parser(inner, data)
            val v = p.parseExpression(true)
            if (p.atEnd()) toText(v) else null
        } catch (e: FormulaError) {
            null
        } catch (e: Exception) {
            null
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
        batt = 82, charging = false, wifi = true,
        musicTitle = "Midnight City", musicArtist = "M83", musicAlbum = "Hurry Up",
        musicState = "PLAYING", musicPosSec = 42, musicLenSec = 214,
        musicPkg = "com.spotify.music"
    )

    // ---- plain words ----

    private fun bareToken(name: String, data: FormulaData): String? = tokenValue(name.lowercase(Locale.US), data)

    /** A live word inside a formula: numbers stay numbers so math works on them. */
    private fun tokenVal(name: String, data: FormulaData): V? = when (name) {
        "batt" -> V.Num(data.batt.coerceIn(0, 100).toDouble())
        "hour" -> V.Num(hourOf(data).toDouble())
        "minute" -> V.Num(minuteOf(data).toDouble())
        "second" -> V.Num(secondOf(data).toDouble())
        "pos" -> V.Num(data.musicPosSec.coerceAtLeast(0).toDouble())
        "len" -> V.Num(data.musicLenSec.coerceAtLeast(0).toDouble())
        else -> tokenValue(name, data)?.let { V.Str(it) }
    }

    private fun tokenValue(name: String, data: FormulaData): String? = when (name) {
        "time" -> data.time
        "time12" -> data.time12
        "date" -> data.date
        "day" -> data.day
        "batt" -> data.batt.coerceIn(0, 100).toString()
        "charging" -> if (data.charging) "CHARGING" else ""
        "wifi" -> if (data.wifi) "ON" else "OFF"
        "hour" -> hourOf(data).toString()
        "minute" -> minuteOf(data).toString()
        "second" -> secondOf(data).toString()
        "title" -> data.musicTitle
        "artist" -> data.musicArtist
        "album" -> data.musicAlbum
        "state" -> stateOf(data)
        "pos" -> data.musicPosSec.coerceAtLeast(0).toString()
        "len" -> data.musicLenSec.coerceAtLeast(0).toString()
        else -> null
    }

    private fun cal(data: FormulaData): Calendar =
        Calendar.getInstance().apply { timeInMillis = data.nowMs }

    private fun hourOf(data: FormulaData): Int = cal(data).get(Calendar.HOUR_OF_DAY)
    private fun minuteOf(data: FormulaData): Int = cal(data).get(Calendar.MINUTE)
    private fun secondOf(data: FormulaData): Int = cal(data).get(Calendar.SECOND)

    private fun stateOf(data: FormulaData): String =
        data.musicState.ifBlank { "NONE" }

    // ---- values ----

    private fun truthy(v: V): Boolean = when (v) {
        is V.Num -> v.v != 0.0
        is V.Str -> {
            val s = v.s.trim()
            s.isNotEmpty() && s != "0" && !s.equals("false", ignoreCase = true)
        }
    }

    private fun num(v: V): Double = when (v) {
        is V.Num -> v.v
        is V.Str -> v.s.trim().toDoubleOrNull() ?: throw FormulaError()
    }

    private fun fmt(d: Double): String {
        if (d.isNaN() || d.isInfinite()) return "0"
        val r = round(d)
        if (abs(d - r) < 1e-9) return r.toLong().toString()
        val s = String.format(Locale.US, "%.4f", d).trimEnd('0').trimEnd('.')
        return if (s == "-0" || s.isEmpty()) "0" else s
    }

    private fun toText(v: V): String = when (v) {
        is V.Num -> fmt(v.v)
        is V.Str -> v.s
    }

    // ---- parser ----

    private enum class T { NUM, STR, IDENT, OP, LP, RP, COMMA, END }

    private class Parser(private val s: String, private val data: FormulaData) {
        private var pos = 0
        private var type = T.END
        private var text = ""
        private var number = 0.0

        init {
            advance()
        }

        fun atEnd(): Boolean = type == T.END

        private fun advance() {
            while (pos < s.length && s[pos].isWhitespace()) pos++
            if (pos >= s.length) {
                type = T.END
                text = ""
                return
            }
            val c = s[pos]
            when {
                c.isDigit() || (c == '.' && pos + 1 < s.length && s[pos + 1].isDigit()) -> {
                    val start = pos
                    var dot = false
                    while (pos < s.length && (s[pos].isDigit() || (s[pos] == '.' && !dot))) {
                        if (s[pos] == '.') dot = true
                        pos++
                    }
                    number = s.substring(start, pos).toDoubleOrNull() ?: throw FormulaError()
                    type = T.NUM
                    text = s.substring(start, pos)
                }
                c == '"' || c == '\'' -> {
                    val quote = c
                    pos++
                    val sb = StringBuilder()
                    while (pos < s.length && s[pos] != quote) {
                        if (s[pos] == '\\' && pos + 1 < s.length) {
                            pos++
                            sb.append(
                                when (s[pos]) {
                                    'n' -> '\n'
                                    't' -> '\t'
                                    else -> s[pos]
                                }
                            )
                        } else {
                            sb.append(s[pos])
                        }
                        pos++
                    }
                    if (pos >= s.length) throw FormulaError()
                    pos++
                    text = sb.toString()
                    type = T.STR
                }
                c.isLetter() || c == '_' -> {
                    val start = pos
                    // Colons are allowed so a time format like mm:ss can be written without quotes.
                    while (pos < s.length && (s[pos].isLetterOrDigit() || s[pos] == '_' || s[pos] == ':')) pos++
                    text = s.substring(start, pos)
                    type = T.IDENT
                }
                c == '(' -> {
                    pos++
                    type = T.LP
                }
                c == ')' -> {
                    pos++
                    type = T.RP
                }
                c == ',' -> {
                    pos++
                    type = T.COMMA
                }
                c in "+-*/%^&|!<>=" -> {
                    val two = if (pos + 1 < s.length) s.substring(pos, pos + 2) else ""
                    if (two == "<=" || two == ">=" || two == "!=" || two == "==") {
                        pos += 2
                        text = two
                    } else {
                        if (two == "<>") throw FormulaError()
                        pos++
                        text = c.toString()
                    }
                    type = T.OP
                }
                else -> throw FormulaError()
            }
        }

        private fun expect(t: T) {
            if (type != t) throw FormulaError()
            advance()
        }

        private fun expectComma() = expect(T.COMMA)

        private fun op(): String = if (type == T.OP) text else ""

        fun parseExpression(eval: Boolean): V {
            return parseOr(eval)
        }

        private fun parseOr(eval: Boolean): V {
            var left = parseAnd(eval)
            while (op() == "|") {
                advance()
                val right = parseAnd(eval)
                left = if (eval) V.Num(if (truthy(left) || truthy(right)) 1.0 else 0.0) else V.Num(0.0)
            }
            return left
        }

        private fun parseAnd(eval: Boolean): V {
            var left = parseCompare(eval)
            while (op() == "&") {
                advance()
                val right = parseCompare(eval)
                left = if (eval) V.Num(if (truthy(left) && truthy(right)) 1.0 else 0.0) else V.Num(0.0)
            }
            return left
        }

        private fun parseCompare(eval: Boolean): V {
            var left = parseAdd(eval)
            while (type == T.OP && (text == "=" || text == "==" || text == "!=" || text == "<" || text == ">" || text == "<=" || text == ">=")) {
                val o = text
                advance()
                val right = parseAdd(eval)
                if (eval) {
                    val eq = equalsV(left, right)
                    val res = when (o) {
                        "=", "==" -> eq
                        "!=" -> !eq
                        "<" -> num(left) < num(right)
                        ">" -> num(left) > num(right)
                        "<=" -> num(left) <= num(right)
                        else -> num(left) >= num(right)
                    }
                    left = V.Num(if (res) 1.0 else 0.0)
                } else {
                    left = V.Num(0.0)
                }
            }
            return left
        }

        private fun equalsV(a: V, b: V): Boolean {
            val na = when (a) {
                is V.Num -> a.v
                is V.Str -> a.s.trim().toDoubleOrNull()
            }
            val nb = when (b) {
                is V.Num -> b.v
                is V.Str -> b.s.trim().toDoubleOrNull()
            }
            if (na != null && nb != null) return abs(na - nb) < 1e-9
            return toText(a) == toText(b)
        }

        private fun parseAdd(eval: Boolean): V {
            var left = parseMul(eval)
            while (op() == "+" || op() == "-") {
                val o = text
                advance()
                val right = parseMul(eval)
                left = if (!eval) {
                    V.Num(0.0)
                } else if (o == "+" && (left is V.Str || right is V.Str)) {
                    V.Str(toText(left) + toText(right))
                } else {
                    val a = num(left)
                    val b = num(right)
                    V.Num(if (o == "+") a + b else a - b)
                }
            }
            return left
        }

        private fun parseMul(eval: Boolean): V {
            var left = parseUnary(eval)
            while (op() == "*" || op() == "/" || op() == "%") {
                val o = text
                advance()
                val right = parseUnary(eval)
                left = if (!eval) {
                    V.Num(0.0)
                } else {
                    val a = num(left)
                    val b = num(right)
                    when (o) {
                        "*" -> V.Num(a * b)
                        "%" -> if (b == 0.0) throw FormulaError() else V.Num(a % b)
                        else -> if (b == 0.0) throw FormulaError() else V.Num(a / b)
                    }
                }
            }
            return left
        }

        private fun parseUnary(eval: Boolean): V {
            if (op() == "-") {
                advance()
                val v = parseUnary(eval)
                return if (eval) V.Num(-num(v)) else V.Num(0.0)
            }
            if (op() == "!") {
                advance()
                val v = parseUnary(eval)
                return if (eval) V.Num(if (truthy(v)) 0.0 else 1.0) else V.Num(0.0)
            }
            if (op() == "+") {
                advance()
                return parseUnary(eval)
            }
            return parsePow(eval)
        }

        private fun parsePow(eval: Boolean): V {
            val base = parsePrimary(eval)
            if (op() == "^") {
                advance()
                val exp = parseUnary(eval)
                return if (eval) V.Num(num(base).pow(num(exp))) else V.Num(0.0)
            }
            return base
        }

        private fun parsePrimary(eval: Boolean): V {
            when (type) {
                T.NUM -> {
                    val v = V.Num(number)
                    advance()
                    return v
                }
                T.STR -> {
                    val v = V.Str(text)
                    advance()
                    return v
                }
                T.LP -> {
                    advance()
                    val v = parseExpression(eval)
                    expect(T.RP)
                    return v
                }
                T.IDENT -> {
                    val name = text.lowercase(Locale.US)
                    val raw = text
                    advance()
                    if (type == T.LP) {
                        advance()
                        return call(name, eval)
                    }
                    if (name == "true") return V.Num(1.0)
                    if (name == "false") return V.Num(0.0)
                    tokenVal(name, data)?.let { return it }
                    // In a real formula an unknown word (like PLAYING) is its own text.
                    return V.Str(raw)
                }
                else -> throw FormulaError()
            }
        }

        /** Reads one argument that ends at a comma or a closing bracket. */
        private fun arg(eval: Boolean): V = parseExpression(eval)

        private fun endArgs() {
            expect(T.RP)
        }

        private fun call(name: String, eval: Boolean): V {
            return when (name) {
                "if" -> {
                    val cond = arg(eval)
                    expectComma()
                    val on = truthy(cond)
                    val a = arg(eval && on)
                    expectComma()
                    val b = arg(eval && !on)
                    endArgs()
                    if (!eval) V.Num(0.0) else if (on) a else b
                }
                "mu" -> fnMu(eval)
                "df" -> fnDf(eval)
                "tf" -> fnTf(eval)
                "tc" -> fnTc(eval)
                "mi" -> fnMi(eval)
                else -> throw FormulaError()
            }
        }

        /** Reads a plain function name like ceil or title. It may be written with or without quotes. */
        private fun nameArg(): String {
            return when (type) {
                T.IDENT, T.STR -> {
                    val n = text.lowercase(Locale.US)
                    advance()
                    n
                }
                else -> throw FormulaError()
            }
        }

        private fun fnMu(eval: Boolean): V {
            val fn = nameArg()
            if (type == T.RP) throw FormulaError()
            expectComma()
            val args = ArrayList<V>()
            while (true) {
                args.add(arg(eval))
                if (type == T.COMMA) {
                    advance()
                } else {
                    break
                }
            }
            endArgs()
            if (!eval) return V.Num(0.0)
            fun need(n: Int) {
                if (args.size < n) throw FormulaError()
            }
            val a = { i: Int -> num(args[i]) }
            if (fn == "d2h") {
                need(1)
                return V.Str(round(a(0)).toLong().toString(16).uppercase(Locale.US))
            }
            if (fn == "h2d") {
                need(1)
                val hex = toText(args[0]).trim().removePrefix("0x").removePrefix("0X")
                return V.Num(hex.toLong(16).toDouble())
            }
            return V.Num(
                when (fn) {
                    "ceil" -> { need(1); ceil(a(0)) }
                    "floor" -> { need(1); floor(a(0)) }
                    "sqrt" -> { need(1); sqrt(a(0)) }
                    "abs" -> { need(1); abs(a(0)) }
                    "round" -> {
                        need(1)
                        val digits = if (args.size >= 2) num(args[1]).toInt() else 0
                        val f = 10.0.pow(digits)
                        round(a(0) * f) / f
                    }
                    "min" -> { need(1); args.minOf { num(it) } }
                    "max" -> { need(1); args.maxOf { num(it) } }
                    "cos" -> { need(1); cos(Math.toRadians(a(0))) }
                    "sin" -> { need(1); sin(Math.toRadians(a(0))) }
                    "tan" -> { need(1); tan(Math.toRadians(a(0))) }
                    "acos" -> { need(1); Math.toDegrees(acos(a(0))) }
                    "asin" -> { need(1); Math.toDegrees(asin(a(0))) }
                    "atan" -> { need(1); Math.toDegrees(atan(a(0))) }
                    "log" -> { need(1); log10(a(0)) }
                    "ln" -> { need(1); ln(a(0)) }
                    "pow" -> { need(2); a(0).pow(a(1)) }
                    "rnd" -> {
                        need(2)
                        val lo = a(0)
                        val hi = a(1)
                        if (hi < lo) throw FormulaError()
                        lo + Math.random() * (hi - lo)
                    }
                    else -> throw FormulaError()
                }
            )
        }

        private fun fnDf(eval: Boolean): V {
            val fmt = arg(eval)
            val ms = if (type == T.COMMA) {
                advance()
                val sec = arg(eval)
                if (eval) (num(sec) * 1000.0).toLong() else data.nowMs
            } else data.nowMs
            endArgs()
            if (!eval) return V.Str("")
            return try {
                V.Str(SimpleDateFormat(toText(fmt), Locale.US).format(Date(ms)))
            } catch (e: Exception) {
                throw FormulaError()
            }
        }

        private fun fnTf(eval: Boolean): V {
            val secs = num(arg(eval))
            val fmtV = if (type == T.COMMA) {
                advance()
                arg(eval)
            } else null
            endArgs()
            if (!eval) return V.Str("")
            val total = secs.toLong().coerceAtLeast(0L)
            val fmt = if (fmtV == null) "mm:ss" else toText(fmtV)
            return V.Str(formatSpan(total, fmt))
        }

        private fun fnTc(eval: Boolean): V {
            val cmd = nameArg()
            if (type == T.RP) throw FormulaError()
            expectComma()
            val textV = arg(eval)
            val more = ArrayList<V>()
            while (type == T.COMMA) {
                advance()
                more.add(arg(eval))
            }
            endArgs()
            if (!eval) return V.Str("")
            val t = toText(textV)
            return when (cmd) {
                "up" -> V.Str(t.uppercase(Locale.US))
                "low" -> V.Str(t.lowercase(Locale.US))
                "cap" -> V.Str(t.split(" ").joinToString(" ") { w -> if (w.isEmpty()) w else w[0].uppercaseChar() + w.substring(1) })
                "len" -> V.Num(t.length.toDouble())
                "rev" -> V.Str(t.reversed())
                "sub" -> {
                    if (more.isEmpty()) throw FormulaError()
                    val start = num(more[0]).toInt().coerceIn(0, t.length)
                    val end = if (more.size >= 2) num(more[1]).toInt().coerceIn(start, t.length) else t.length
                    V.Str(t.substring(start, end))
                }
                "rep" -> {
                    if (more.isEmpty()) throw FormulaError()
                    val n = num(more[0]).toInt().coerceIn(0, 20)
                    V.Str(t.repeat(n))
                }
                "ell" -> {
                    if (more.isEmpty()) throw FormulaError()
                    val n = num(more[0]).toInt().coerceAtLeast(0)
                    V.Str(if (t.length <= n) t else t.take(n) + "\u2026")
                }
                else -> throw FormulaError()
            }
        }

        private fun fnMi(eval: Boolean): V {
            val what = nameArg()
            endArgs()
            if (!eval) return V.Str("")
            return when (what) {
                "title" -> V.Str(data.musicTitle)
                "artist" -> V.Str(data.musicArtist)
                "album" -> V.Str(data.musicAlbum)
                "state" -> V.Str(stateOf(data))
                "pos" -> V.Num(data.musicPosSec.coerceAtLeast(0).toDouble())
                "len" -> V.Num(data.musicLenSec.coerceAtLeast(0).toDouble())
                "percent" -> {
                    val len = data.musicLenSec
                    val p = if (len <= 0) 0.0 else (data.musicPosSec.toDouble() * 100.0 / len).coerceIn(0.0, 100.0)
                    V.Num(p)
                }
                "package" -> V.Str(data.musicPkg)
                "track", "cover", "vol" -> V.Str("")
                else -> V.Str("")
            }
        }
    }

    /** Formats a time span in seconds with mm, ss and HH tokens (for example "mm:ss"). */
    fun formatSpan(totalSec: Long, format: String): String {
        val t = totalSec.coerceAtLeast(0L)
        val h = t / 3600
        val m = (t % 3600) / 60
        val s = t % 60
        val out = StringBuilder()
        var i = 0
        while (i < format.length) {
            if (format.startsWith("HH", i)) {
                out.append(h.toString().padStart(2, '0'))
                i += 2
            } else if (format.startsWith("mm", i)) {
                out.append(m.toString().padStart(2, '0'))
                i += 2
            } else if (format.startsWith("ss", i)) {
                out.append(s.toString().padStart(2, '0'))
                i += 2
            } else if (format[i] == 'h') {
                out.append(h)
                i++
            } else if (format[i] == 'm') {
                out.append(m)
                i++
            } else if (format[i] == 's') {
                out.append(s)
                i++
            } else {
                out.append(format[i])
                i++
            }
        }
        return out.toString()
    }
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

    /** Music commands a tap can send. TOGGLE plays when paused and pauses when playing. */
    val MUSIC_COMMANDS: List<String> = listOf("TOGGLE", "NEXT", "PREVIOUS", "STOP")

    fun validMusicCommand(raw: String?): String? {
        val v = raw?.trim()?.uppercase(Locale.US) ?: return null
        return if (v in MUSIC_COMMANDS) v else null
    }
}
