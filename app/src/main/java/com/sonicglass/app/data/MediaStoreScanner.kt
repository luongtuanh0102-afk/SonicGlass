package com.sonicglass.app.data

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore

/** Reads the device's audio library from MediaStore. Never invents data: returns only what the OS reports. */
object MediaStoreScanner {

    const val UNKNOWN_ARTIST = "Nghệ sĩ không rõ"
    const val UNKNOWN_ALBUM = "Album không rõ"
    private const val MIN_DURATION_MS = 20_000L

    @Suppress("DEPRECATION")
    fun scan(context: Context): List<Song> {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATA,
        )
        val selection = "${MediaStore.Audio.Media.IS_RINGTONE} = 0 AND " +
            "${MediaStore.Audio.Media.IS_ALARM} = 0 AND " +
            "${MediaStore.Audio.Media.IS_NOTIFICATION} = 0 AND " +
            "${MediaStore.Audio.Media.DURATION} >= ?"
        val args = arrayOf(MIN_DURATION_MS.toString())

        val result = ArrayList<Song>()
        context.contentResolver.query(
            collection, projection, selection, args,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
        )?.use { c ->
            val iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val iTitle = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val iArtist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val iAlbum = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val iAlbumId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val iTrack = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val iDuration = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val iAdded = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val iData = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            while (c.moveToNext()) {
                val id = c.getLong(iId)
                val artist = c.getString(iArtist).cleanOr(UNKNOWN_ARTIST)
                val album = c.getString(iAlbum).cleanOr(UNKNOWN_ALBUM)
                result.add(
                    Song(
                        key = localKey(id),
                        title = c.getString(iTitle).cleanOr("Không có tiêu đề"),
                        artist = artist,
                        album = album,
                        albumId = c.getLong(iAlbumId),
                        track = c.getInt(iTrack),
                        durationMs = c.getLong(iDuration),
                        dateAddedSec = c.getLong(iAdded),
                        uriString = ContentUris.withAppendedId(collection, id).toString(),
                        path = c.getString(iData),
                    )
                )
            }
        }
        return result
    }

    private fun String?.cleanOr(fallback: String): String {
        val v = this?.trim()
        return if (v.isNullOrEmpty() || v == MediaStore.UNKNOWN_STRING) fallback else v
    }
}
