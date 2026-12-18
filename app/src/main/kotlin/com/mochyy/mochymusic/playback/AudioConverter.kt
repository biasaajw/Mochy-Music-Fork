// AudioConverter.kt

package com.mochyy.mochymusic.playback

import android.util.Log
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File

/**
 * Turns one exported song into aac (m4a), mp3 or flac with FFmpeg. It only runs on the way out of a download, so
 * nothing about playing or downloading changes. Any failure, even the FFmpeg library not loading on a device,
 * comes back as false and the exporter then writes the song as it is.
 */
internal object AudioConverter {
    fun convert(input: File, output: File, choice: ExportChoice, tags: ExportTags): Boolean {
        val args = ArrayList<String>()
        // the source's own tags and any picture inside it are dropped, the song's details from mochy go in below
        args += listOf("-y", "-i", input.absolutePath, "-vn", "-map_metadata", "-1")
        when (choice.format) {
            ExportFormat.Aac -> args += listOf("-c:a", "aac", "-b:a", "${choice.bitrateKbps}k", "-movflags", "+faststart")
            ExportFormat.Mp3 -> args += listOf("-c:a", "libmp3lame", "-b:a", "${choice.bitrateKbps}k", "-id3v2_version", "3")
            ExportFormat.Flac -> args += listOf("-c:a", "flac")
            ExportFormat.Original -> return false
        }
        if (choice.sampleRateHz > 0) args += listOf("-ar", choice.sampleRateHz.toString())
        fun tag(name: String, value: String?) {
            if (!value.isNullOrBlank()) args += listOf("-metadata", "$name=$value")
        }
        tag("title", tags.title)
        tag("artist", tags.artist)
        tag("album", tags.album)
        tag("album_artist", tags.albumArtist)
        tag("date", tags.year?.toString())
        tag("lyrics", tags.lyrics)
        args += output.absolutePath

        return try {
            val session = FFmpegKit.executeWithArguments(args.toTypedArray())
            val ok = ReturnCode.isSuccess(session.returnCode) && output.length() > 0
            if (!ok) Log.w("AudioConverter", "Conversion to ${choice.format} failed: ${session.failStackTrace ?: session.returnCode}")
            ok
        } catch (e: Throwable) {
            // an error here can be the native library missing for this device's processor
            Log.e("AudioConverter", "FFmpeg could not run", e)
            false
        }
    }
}
