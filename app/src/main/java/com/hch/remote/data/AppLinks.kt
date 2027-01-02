package com.hch.remote.data

/** Liên kết mở app trên TV. Dùng market://launch?id=<package> để mở thẳng app đã cài, không hiện hộp chọn app/trình duyệt. */
object AppLinks {
    const val YOUTUBE_TV_PACKAGE = "com.google.android.youtube.tv"
    const val NETFLIX_TV_PACKAGE = "com.netflix.ninja"

    /** Phím trên remote thực chất là lệnh mở app (Android TV không có keycode YouTube/Netflix). */
    val KEY_LINKS: Map<String, String> = mapOf(
        "YOUTUBE" to "market://launch?id=$YOUTUBE_TV_PACKAGE",
        "NETFLIX" to "market://launch?id=$NETFLIX_TV_PACKAGE"
    )

    private val YOUTUBE_ROOT = Regex("^https?://(www\\.|m\\.)?youtube\\.com/?$", RegexOption.IGNORE_CASE)
    private val NETFLIX_ROOT = Regex("^https?://(www\\.|m\\.)?netflix\\.com(/title)?/?$", RegexOption.IGNORE_CASE)

    /** Link gốc youtube.com / netflix.com (kể cả shortcut đã lưu từ trước) -> mở thẳng app trên TV. */
    fun normalize(url: String): String {
        val clean = url.trim()
        return when {
            YOUTUBE_ROOT.matches(clean) -> KEY_LINKS.getValue("YOUTUBE")
            NETFLIX_ROOT.matches(clean) -> KEY_LINKS.getValue("NETFLIX")
            else -> url
        }
    }
}
