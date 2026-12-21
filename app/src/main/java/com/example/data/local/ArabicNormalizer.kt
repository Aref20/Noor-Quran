package com.example.data.local

object ArabicNormalizer {
    // Strips Quranic diacritics (tashkeel), Uthmani pause signs, tatweel, and normalizes letter variants
    private val tashkeelRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")

    fun normalize(input: String): String {
        if (input.isEmpty()) return ""
        val stripped = tashkeelRegex.replace(input, "")
        val sb = StringBuilder(stripped.length)
        for (ch in stripped) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ', 'ٲ', 'ٳ' -> sb.append('ا')
                'ى', 'ی' -> sb.append('ي')
                'ة' -> sb.append('ه')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                else -> sb.append(ch)
            }
        }
        return sb.toString().trim()
    }

    private val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun toArabicDigits(number: Int): String {
        val str = number.toString()
        val sb = StringBuilder(str.length)
        for (c in str) {
            if (c in '0'..'9') {
                sb.append(arabicDigits[c - '0'])
            } else {
                sb.append(c)
            }
        }
        return sb.toString()
    }

    /**
     * Parses references like "2:255", "18:10", "2 255", "٢:٢٥٥" into (surah, ayah).
     */
    fun parseVerseReference(raw: String): Pair<Int, Int>? {
        val ascii = raw.trim().map { ch ->
            val idx = arabicDigits.indexOf(ch)
            if (idx >= 0) ('0' + idx) else ch
        }.joinToString("")
        val match = Regex("^(\\d{1,3})\\s*[:\\s./-]\\s*(\\d{1,3})$").matchEntire(ascii) ?: return null
        val surah = match.groupValues[1].toIntOrNull() ?: return null
        val ayah = match.groupValues[2].toIntOrNull() ?: return null
        if (surah !in 1..114 || ayah < 1 || ayah > 286) return null
        return surah to ayah
    }
}
