package com.deckers22.notes

import com.deckers22.notes.data.Formatting
import com.deckers22.notes.data.TextStyleFlag
import com.deckers22.notes.data.TextStyleFlag.BOLD
import com.deckers22.notes.data.TextStyleFlag.ITALIC
import com.deckers22.notes.data.TextStyleFlag.UNDERLINE
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattingTest {
    private fun f(encoded: String) = Formatting.decode(encoded, 1_000)

    @Test
    fun toggleAddsAndRemoves() {
        val bold = Formatting.NONE.toggle(2, 5, BOLD)
        assertEquals("b2-5", bold.encode())
        assertEquals(Formatting.NONE, bold.toggle(2, 5, BOLD))
    }

    @Test
    fun partlyBoldSelectionBecomesFullyBold() = assertEquals("b0-8", f("b0-3").toggle(1, 8, BOLD).encode())

    @Test
    fun unboldingTheMiddleSplits() = assertEquals("b0-2;b4-6", f("b0-6").toggle(2, 4, BOLD).encode())

    @Test
    fun stylesCombine() {
        val mixed = f("b0-6").toggle(3, 9, ITALIC).toggle(4, 5, UNDERLINE)
        assertEquals("b0-3;bi3-4;biu4-5;bi5-6;i6-9", mixed.encode())
        assertEquals(BOLD.bit, mixed.commonFlags(0, 6))
        assertEquals(0, mixed.commonFlags(0, 9))
    }

    @Test
    fun typingInsideAndAfterBoldStaysBold() {
        assertEquals("b0-4", f("b0-3").afterEdit("abc", "abXc", 3).encode())
        assertEquals("b0-4", f("b0-3").afterEdit("abc", "abcd", 4).encode())
        assertEquals("b1-4", f("b0-3").afterEdit("abc", "Xabc", 1).encode())
    }

    @Test
    fun toolbarChoiceWinsForTypedText() {
        assertEquals("b0-3", f("b0-3").afterEdit("abc", "abcd", 4, typingFlags = 0).encode())
        assertEquals("i3-4", Formatting.NONE.afterEdit("abc", "abcd", 4, typingFlags = ITALIC.bit).encode())
    }

    @Test
    fun cursorDecidesBetweenEqualLetters() {
        // "ll" with the second l bold; a plain l typed before it, or a bold one after it.
        assertEquals("b2-3", f("b1-2").afterEdit("ll", "lll", 1).encode())
        assertEquals("b1-3", f("b1-2").afterEdit("ll", "lll", 3).encode())
    }

    @Test
    fun deletingAndReplacing() {
        assertEquals("b0-2", f("b0-3").afterEdit("abc", "ab", 2).encode())
        assertEquals("b1-4", f("b2-5").afterEdit("abcdef", "acdef", 1).encode())
        assertEquals(Formatting.NONE, f("b0-3").afterEdit("abc", "", 0))
        // Autocorrect of a bold word keeps it bold.
        assertEquals("b2-7", f("b2-5").afterEdit("a teh", "a these", 7).encode())
    }

    @Test
    fun sliceIsRelative() = assertEquals("b0-2;i4-5", f("b0-4;i6-9").slice(2, 7).encode())

    @Test
    fun damagedDataIsSkipped() {
        assertEquals("b0-3", Formatting.decode("x;b0-9;;i5-2;q1-2", 3).encode())
        assertEquals("b0-5;i5-8", f("b0-5;i3-8").encode())
        assertEquals(Formatting.NONE, Formatting.decode("b10-20", 5))
    }

    /** Compares with a simple model that keeps the styles of every character separately. */
    @Test
    fun randomEditsMatchSimpleModel() {
        val random = Random(1)
        repeat(300) {
            var nextChar = '\u4000'
            var text = ""
            var model = listOf<Int>()
            var formatting = Formatting.NONE
            repeat(60) {
                val a = random.nextInt(text.length + 1)
                val b = random.nextInt(a, text.length + 1)
                if (random.nextInt(3) == 0) {
                    val style = TextStyleFlag.entries.random(random)
                    val remove = a < b && model.subList(a, b).all { it and style.bit != 0 }
                    model = model.mapIndexed { i, flags ->
                        if (i !in a until b) flags else if (remove) flags and style.bit.inv() else flags or style.bit
                    }
                    formatting = formatting.toggle(a, b, style)
                } else {
                    // Unique characters, so there is only one way to read the edit.
                    val end = if (random.nextBoolean()) a else b
                    val typed = String(CharArray(random.nextInt(4)) { nextChar++ })
                    val flags = random.nextInt(8)
                    val new = text.substring(0, a) + typed + text.substring(end)
                    formatting = formatting.afterEdit(text, new, a + typed.length, flags)
                    model = model.subList(0, a) + List(typed.length) { flags } + model.subList(end, model.size)
                    text = new
                }
                assertEquals(model, text.indices.map(formatting::flagsAt))
                assertEquals(formatting, Formatting.decode(formatting.encode(), text.length))
                assertTrue(formatting.runs.zipWithNext().all { (x, y) -> x.end < y.start || x.flags != y.flags })
            }
        }
    }
}
