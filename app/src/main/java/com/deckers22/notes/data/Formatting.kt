package com.deckers22.notes.data

enum class TextStyleFlag(val bit: Int, val code: Char) {
    BOLD(1, 'b'),
    ITALIC(2, 'i'),
    UNDERLINE(4, 'u'),
}

/** The characters [start] until [end] (exclusive) carry the styles in [flags] (see [TextStyleFlag.bit]). */
data class StyleRun(val start: Int, val end: Int, val flags: Int)

/**
 * Bold/italic/underline for a note text. The text itself stays plain; this only holds which
 * ranges are styled. [runs] are sorted, never overlap or touch with equal flags, and never
 * have flags 0, so equal formatting is always equal data. Plain JVM code, so it is unit-testable.
 */
class Formatting private constructor(val runs: List<StyleRun>) {

    /** Styles of the character at [index]; 0 when it is plain or out of range. */
    fun flagsAt(index: Int): Int = runs.firstOrNull { index >= it.start && index < it.end }?.flags ?: 0

    /** Styles that every character in the range has. */
    fun commonFlags(start: Int, end: Int): Int {
        if (start >= end) return 0
        var common = ALL
        var covered = 0
        for (run in runs) {
            val overlap = minOf(run.end, end) - maxOf(run.start, start)
            if (overlap > 0) {
                common = common and run.flags
                covered += overlap
            }
        }
        return if (covered == end - start) common else 0
    }

    /** Removes the style when the whole range already has it, otherwise adds it to all of it. */
    fun toggle(start: Int, end: Int, style: TextStyleFlag): Formatting {
        if (start >= end) return this
        val remove = commonFlags(start, end) and style.bit != 0
        val inside = mutableListOf<StyleRun>()
        var position = start
        for (run in slice(start, end).runs) {
            val from = run.start + start
            if (from > position) inside += StyleRun(position, from, 0)
            inside += StyleRun(from, run.end + start, run.flags)
            position = run.end + start
        }
        if (position < end) inside += StyleRun(position, end, 0)
        val changed = inside.map {
            it.copy(flags = if (remove) it.flags and style.bit.inv() else it.flags or style.bit)
        }
        return of(before(start) + changed + after(end, shift = 0))
    }

    /** The formatting of the text part from [start] until [end], with positions relative to [start]. */
    fun slice(start: Int, end: Int): Formatting = of(
        runs.map { StyleRun(maxOf(it.start, start) - start, minOf(it.end, end) - start, it.flags) },
    )

    /**
     * Moves the formatting along with an edit from [old] to [new]. [cursor] is the cursor after
     * the edit; it tells which of two equal letters was typed. Inserted text gets [typingFlags],
     * or when that is null the styles of the text it replaces or follows.
     */
    fun afterEdit(old: String, new: String, cursor: Int, typingFlags: Int? = null): Formatting {
        if (old == new || (runs.isEmpty() && (typingFlags ?: 0) == 0)) return this
        val shortest = minOf(old.length, new.length)
        val maxSuffix = minOf(shortest, new.length - cursor.coerceIn(0, new.length))
        var suffix = 0
        while (suffix < maxSuffix && old[old.length - 1 - suffix] == new[new.length - 1 - suffix]) suffix++
        var prefix = 0
        while (prefix < shortest - suffix && old[prefix] == new[prefix]) prefix++

        val oldEnd = old.length - suffix
        val newEnd = new.length - suffix
        val flags = typingFlags ?: flagsAt(if (oldEnd > prefix) prefix else prefix - 1)
        return of(
            before(prefix) + StyleRun(prefix, newEnd, flags) + after(oldEnd, shift = new.length - old.length),
        )
    }

    private fun before(position: Int) = runs.map { it.copy(end = minOf(it.end, position)) }

    private fun after(position: Int, shift: Int) =
        runs.map { StyleRun(maxOf(it.start, position) + shift, it.end + shift, it.flags) }

    /** Storage form, e.g. "b0-4;bi10-12"; empty for plain text. */
    fun encode(): String = runs.joinToString(";") { run ->
        TextStyleFlag.entries.filter { run.flags and it.bit != 0 }.joinToString("") { it.code.toString() } +
            "${run.start}-${run.end}"
    }

    override fun equals(other: Any?) = other is Formatting && other.runs == runs
    override fun hashCode() = runs.hashCode()
    override fun toString() = "Formatting(${encode()})"

    companion object {
        private const val ALL = 7
        private val RUN = Regex("([biu]+)(\\d{1,9})-(\\d{1,9})")
        val NONE = Formatting(emptyList())

        /** Drops empty and plain runs and joins neighbours; [parts] must be sorted and not overlap. */
        private fun of(parts: List<StyleRun>): Formatting {
            val result = mutableListOf<StyleRun>()
            for (part in parts) {
                if (part.start >= part.end || part.flags == 0) continue
                val last = result.lastOrNull()
                if (last != null && last.end == part.start && last.flags == part.flags) {
                    result[result.lastIndex] = last.copy(end = part.end)
                } else {
                    result += part
                }
            }
            return if (result.isEmpty()) NONE else Formatting(result)
        }

        /** Reads [encode]'s form. Anything damaged or outside the text is skipped, never an error. */
        fun decode(encoded: String, textLength: Int): Formatting {
            if (encoded.isEmpty()) return NONE
            var position = 0
            val parts = encoded.split(';').mapNotNull { RUN.matchEntire(it) }.map { match ->
                val (codes, start, end) = match.destructured
                val flags = TextStyleFlag.entries.filter { it.code in codes }.sumOf { it.bit }
                StyleRun(start.toInt(), minOf(end.toInt(), textLength), flags)
            }.sortedBy { it.start }.map { run ->
                run.copy(start = maxOf(run.start, position)).also { position = maxOf(position, run.end) }
            }
            return of(parts)
        }
    }
}
