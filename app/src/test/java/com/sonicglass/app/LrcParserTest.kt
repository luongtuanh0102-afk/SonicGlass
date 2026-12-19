package com.sonicglass.app

import com.sonicglass.app.lyrics.LrcParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {

    @Test
    fun parsesSyncedLines() {
        val l = LrcParser.parse("[00:01.50]Xin chào\n[00:05.00]Thế giới")!!
        assertTrue(l.synced)
        assertEquals(2, l.lines.size)
        assertEquals(1500L, l.lines[0].timeMs)
        assertEquals("Xin chào", l.lines[0].text)
        assertEquals(5000L, l.lines[1].timeMs)
    }

    @Test
    fun fractionDigitsAreInterpretedCorrectly() {
        val l = LrcParser.parse("[01:02.5]a\n[01:02.05]b\n[01:02.123]c\n[01:02]d")!!
        val byText = l.lines.associate { it.text to it.timeMs }
        assertEquals(62_500L, byText["a"])
        assertEquals(62_050L, byText["b"])
        assertEquals(62_123L, byText["c"])
        assertEquals(62_000L, byText["d"])
    }

    @Test
    fun multipleTimestampsOnOneLineAreExpandedAndSorted() {
        val l = LrcParser.parse("[00:10.00][00:02.00]Điệp khúc\n[00:05.00]Đoạn giữa")!!
        assertEquals(listOf(2000L, 5000L, 10000L), l.lines.map { it.timeMs })
        assertEquals("Điệp khúc", l.lines.first().text)
    }

    @Test
    fun metadataTagsAreNotShownAsLyrics() {
        val l = LrcParser.parse("[ar:Ca sĩ]\n[ti:Bài hát]\n[00:01.00]Lời")!!
        assertEquals(1, l.lines.size)
        assertEquals("Lời", l.lines[0].text)
    }

    @Test
    fun offsetTagShiftsLines() {
        val l = LrcParser.parse("[offset:500]\n[00:02.00]x")!!
        assertEquals(1500L, l.lines[0].timeMs)
    }

    @Test
    fun offsetNeverMakesTimeNegative() {
        val l = LrcParser.parse("[offset:5000]\n[00:01.00]x")!!
        assertEquals(0L, l.lines[0].timeMs)
    }

    @Test
    fun plainTextIsReturnedUnsynced() {
        val l = LrcParser.parse("dòng một\n\ndòng hai")!!
        assertFalse(l.synced)
        assertEquals(listOf("dòng một", "dòng hai"), l.lines.map { it.text })
    }

    @Test
    fun wordLevelTagsAreStripped() {
        val l = LrcParser.parse("[00:01.00]<00:01.00>Xin <00:01.50>chào")!!
        assertEquals("Xin chào", l.lines[0].text)
    }

    @Test
    fun emptyTimedLineIsKeptAsGap() {
        val l = LrcParser.parse("[00:01.00]a\n[00:03.00]\n[00:05.00]b")!!
        assertEquals(3, l.lines.size)
        assertEquals("", l.lines[1].text)
    }

    @Test
    fun byteOrderMarkIsIgnored() {
        val l = LrcParser.parse("\uFEFF[00:01.00]a")
        assertNotNull(l)
        assertTrue(l!!.synced)
    }

    @Test
    fun blankOrMetadataOnlyInputGivesNull() {
        assertNull(LrcParser.parse(""))
        assertNull(LrcParser.parse("   \n  "))
        assertNull(LrcParser.parse("[ar:Ai đó]\n[ti:Gì đó]"))
    }
}
