package com.sonicglass.app.lyrics

import android.content.Context
import android.net.Uri
import com.sonicglass.app.data.Song
import java.io.ByteArrayOutputStream
import java.io.File

data class LyricLine(val timeMs: Long, val text: String)

/** [synced] = every line carries a timestamp (LRC). Otherwise plain text, shown without highlighting. */
data class Lyrics(val lines: List<LyricLine>, val synced: Boolean)

data class LyricsResult(val lyrics: Lyrics, val userImported: Boolean)

/** Parses LRC (synchronized) or plain-text lyrics. Returns null when there is nothing usable. */
object LrcParser {
    private val TIME = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val META = Regex("""^\[([A-Za-z#]+):(.*)]$""")
    private val WORD_TAG = Regex("""<\d{1,3}:\d{1,2}(?:[.:]\d{1,3})?>""")

    fun parse(raw: String): Lyrics? {
        val text = raw.removePrefix("\uFEFF")
        val synced = ArrayList<LyricLine>()
        val plain = ArrayList<String>()
        var offsetMs = 0L

        for (rawLine in text.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            val stamps = TIME.findAll(line).toList()
            if (stamps.isEmpty()) {
                val meta = META.matchEntire(line)
                if (meta != null) {
                    if (meta.groupValues[1].equals("offset", ignoreCase = true)) {
                        offsetMs = meta.groupValues[2].trim().removePrefix("+").toLongOrNull() ?: 0L
                    }
                } else {
                    plain.add(line)
                }
                continue
            }
            val body = WORD_TAG.replace(line.substring(stamps.last().range.last + 1), "").trim()
            for (s in stamps) {
                val min = s.groupValues[1].toLong()
                val sec = s.groupValues[2].toLong()
                val frac = s.groupValues[3]
                val ms = when (frac.length) {
                    0 -> 0L
                    1 -> frac.toLong() * 100
                    2 -> frac.toLong() * 10
                    else -> frac.take(3).toLong()
                }
                synced.add(LyricLine(((min * 60 + sec) * 1000 + ms - offsetMs).coerceAtLeast(0L), body))
            }
        }
        return when {
            synced.isNotEmpty() -> Lyrics(synced.sortedBy { it.timeMs }, synced = true)
            plain.isNotEmpty() -> Lyrics(plain.map { LyricLine(0L, it) }, synced = false)
            else -> null
        }
    }
}

/**
 * Lyrics only ever come from files the user owns:
 *  1. a .lrc file the user imported for a song (stored privately by the app), or
 *  2. a .lrc file with the same name beside the audio file, when Android lets the app read it.
 * Nothing is generated or downloaded.
 */
object LyricsRepository {
    private const val MAX_BYTES = 1_000_000

    private fun importedFile(context: Context, songKey: String): File {
        val dir = File(context.filesDir, "lyrics")
        dir.mkdirs()
        return File(dir, songKey.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".lrc")
    }

    fun load(context: Context, song: Song): LyricsResult? {
        val imported = importedFile(context, song.key)
        if (imported.isFile) {
            runCatching { LrcParser.parse(imported.readText(Charsets.UTF_8)) }.getOrNull()
                ?.let { return LyricsResult(it, userImported = true) }
        }
        val audioPath = song.path
        if (!audioPath.isNullOrEmpty()) {
            val audio = File(audioPath)
            val sibling = File(audio.parentFile, audio.nameWithoutExtension + ".lrc")
            if (sibling.isFile && sibling.canRead()) {
                runCatching { LrcParser.parse(sibling.readText(Charsets.UTF_8)) }.getOrNull()
                    ?.let { return LyricsResult(it, userImported = false) }
            }
        }
        return null
    }

    /** Returns true when the picked file was readable and contained usable lyrics. */
    fun import(context: Context, song: Song, source: Uri): Boolean {
        val text = runCatching {
            context.contentResolver.openInputStream(source)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    if (out.size() > MAX_BYTES) return false
                }
                out.toString("UTF-8")
            }
        }.getOrNull() ?: return false
        if (LrcParser.parse(text) == null) return false
        return runCatching { importedFile(context, song.key).writeText(text, Charsets.UTF_8) }.isSuccess
    }

    fun removeImported(context: Context, song: Song) {
        importedFile(context, song.key).delete()
    }
}
