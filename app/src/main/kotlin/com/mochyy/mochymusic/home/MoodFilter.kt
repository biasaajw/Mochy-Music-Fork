// MoodFilter.kt — fitur 2.1: filter mood Beranda (Semua/Perjalanan/Sedih/Mengisi energi/Senang/Romansa)
package com.mochyy.mochymusic.home

import androidx.annotation.StringRes
import com.mochyy.mochymusic.R

/**
 * Filter mood untuk Beranda (fitur 2.1). Setiap mood dipetakan ke query
 * search/chart InnerTube sehingga tidak butuh API tambahan dan tetap
 * konsisten dengan arsitektur CatalogBackend yang sudah ada.
 * [ALL] tidak menambahkan query apa pun (tanpa filter).
 */
enum class MoodFilter(
    val key: String,
    @param:StringRes val labelRes: Int,
    val query: String,
) {
    ALL("all", R.string.mood_all, ""),
    TRAVEL("travel", R.string.mood_travel, "musik perjalanan"),
    SAD("sad", R.string.mood_sad, "lagu sedih"),
    ENERGETIC("energetic", R.string.mood_energetic, "musik mengisi energi"),
    HAPPY("happy", R.string.mood_happy, "lagu senang"),
    ROMANCE("romance", R.string.mood_romance, "lagu romansa"),
    ;

    companion object {
        val DEFAULT: MoodFilter = ALL
        private val byKey: Map<String, MoodFilter> = entries.associateBy { it.key }

        fun fromKey(key: String): MoodFilter = byKey[key.trim()] ?: DEFAULT

        /** Query gabungan mood + istilah chart; kosong untuk [ALL]. */
        fun queryFor(mood: MoodFilter, baseQuery: String): String =
            if (mood == ALL) baseQuery else "$baseQuery ${mood.query}".trim()
    }
}
