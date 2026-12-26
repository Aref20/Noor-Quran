package com.example.data.local

import android.content.Context
import android.util.JsonReader
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

data class MushafLineSegment(
    val globalNumber: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val text: String,
    val endsAyah: Boolean
)

sealed interface MushafLine {
    data class SurahHeader(val surahNumber: Int) : MushafLine
    data object Bismillah : MushafLine
    data class AyahText(val segments: List<MushafLineSegment>) : MushafLine
}

/**
 * Loads and caches the verified 604-page Madani Mushaf line layout (King Fahd Complex /
 * Quran.com API v4, Hafs 'an 'Asim, 15 lines per page) from the compact gzipped raw resource.
 */
object MushafPageLayoutStore {
    private val mutex = Mutex()
    @Volatile
    private var cachedPages: Map<Int, List<MushafLine>>? = null

    suspend fun getPageLines(context: Context, pageNumber: Int): List<MushafLine> {
        val safePage = pageNumber.coerceIn(1, 604)
        cachedPages?.get(safePage)?.let { return it }

        val pages = loadAll(context)
        return pages[safePage].orEmpty()
    }

    suspend fun loadAll(context: Context): Map<Int, List<MushafLine>> {
        cachedPages?.let { return it }
        return mutex.withLock {
            cachedPages?.let { return it }
            withContext(Dispatchers.IO) {
                parseResource(context.applicationContext).also { cachedPages = it }
            }
        }
    }

    private fun parseResource(context: Context): Map<Int, List<MushafLine>> {
        val result = HashMap<Int, List<MushafLine>>(604)
        context.resources.openRawResource(R.raw.mushaf_page_lines).use { raw ->
            val buffered = BufferedInputStream(raw)
            buffered.mark(2)
            val b0 = buffered.read()
            val b1 = buffered.read()
            buffered.reset()
            val stream = if (b0 == 0x1f && b1 == 0x8b) GZIPInputStream(buffered) else buffered
            stream.use { input ->
                JsonReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                    reader.beginObject()
                    while (reader.hasNext()) {
                        val pageKey = reader.nextName().toIntOrNull()
                        if (pageKey == null) {
                            reader.skipValue()
                            continue
                        }
                        val lines = ArrayList<MushafLine>(15)
                        reader.beginArray()
                        while (reader.hasNext()) {
                            parseLine(reader)?.let { lines.add(it) }
                        }
                        reader.endArray()
                        result[pageKey] = lines
                    }
                    reader.endObject()
                }
            }
        }
        return result
    }

    private fun parseLine(reader: JsonReader): MushafLine? {
        var type = ""
        var surah = 0
        var segments: List<MushafLineSegment> = emptyList()

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "t" -> type = reader.nextString()
                "su" -> surah = reader.nextInt()
                "s" -> {
                    val segList = ArrayList<MushafLineSegment>()
                    reader.beginArray()
                    while (reader.hasNext()) {
                        reader.beginArray()
                        val g = reader.nextInt()
                        val su = reader.nextInt()
                        val ay = reader.nextInt()
                        val txt = reader.nextString()
                        val isEnd = reader.nextInt() != 0
                        reader.endArray()
                        segList.add(MushafLineSegment(g, su, ay, txt, isEnd))
                    }
                    reader.endArray()
                    segments = segList
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        return when (type) {
            "h" -> MushafLine.SurahHeader(surah)
            "b" -> MushafLine.Bismillah
            "a" -> MushafLine.AyahText(segments)
            else -> null
        }
    }
}
