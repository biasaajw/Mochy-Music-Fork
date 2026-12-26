// TrendingSection.kt — fitur 2.1: sumber data Lagu Trending Indonesia & Dunia
package com.mochyy.mochymusic.home

/**
 * Judul chart YouTube Music yang dipakai sebagai sumber trending (fitur 2.1).
 * Data diambil lewat [com.mochyy.mochymusic.backend.CatalogBackend.search]
 * dengan judul chart ini — jalur InnerTube yang sudah ada, gratis tanpa API key.
 *
 * Konvensi laporan master (§ 4):
 * - Tidak ada fallback yang mengisi data palsu saat chart gagal dimuat.
 * - Request trending wajib cache TTL + retry exponential backoff
 *   (diterapkan di HomeViewModel.refreshTrends).
 */
object YouTubeChart {
    /** Chart regional Indonesia di YouTube Music. */
    const val INDONESIA: String = "Trending di Indonesia"

    /** Chart global/top 10 dunia di YouTube Music. */
    const val GLOBAL: String = "Trending globally"
}
