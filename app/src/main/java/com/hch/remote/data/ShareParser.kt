package com.hch.remote.data

object ShareParser {
    private val URL = Regex("https?://[^\\s<>\"]+", RegexOption.IGNORE_CASE)

    /** Lấy đường link đầu tiên trong nội dung được chia sẻ (bỏ dấu câu dính ở cuối). */
    fun extractUrl(text: String): String? =
        URL.find(text)?.value?.trimEnd('.', ',', ')', ']', '!', ';', ':')
}
