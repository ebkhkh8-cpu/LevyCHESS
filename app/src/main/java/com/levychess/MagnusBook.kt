package com.levychess

import android.content.Context
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

/** Exact-position move-frequency book generated from the Carlsen PGN collection. */
object MagnusBook {
    @Volatile private var cached: Map<String, String>? = null

    fun moveFor(context: Context, fen: String): String? {
        val book = cached ?: synchronized(this) {
            cached ?: runCatching {
                val map = HashMap<String, String>(180_000)
                GZIPInputStream(context.assets.open("magnus_book.tsv.gz")).bufferedReader(Charsets.US_ASCII).useLines { lines ->
                    lines.forEach { line ->
                        val split = line.indexOf(' ')
                        if (split > 0 && line.length > split + 1) {
                            map[line.substring(0, split)] = line.substring(split + 1).trim()
                        }
                    }
                }
                map.toMap().also { cached = it }
            }.getOrNull()
        }
        val position = fen.trim().split(Regex("\\s+")).take(4).joinToString(" ")
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(position.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return book?.get(hash)
    }
}
