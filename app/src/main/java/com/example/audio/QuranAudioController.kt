package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.AudioDownloadEntity
import com.example.data.local.AyahEntity
import com.example.data.local.QuranDao
import com.example.data.remote.ReciterCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.Locale

enum class SleepTimerOption(val minutes: Int?, val endOfSurah: Boolean = false) {
    OFF(null),
    MIN_5(5),
    MIN_10(10),
    MIN_15(15),
    MIN_30(30),
    MIN_45(45),
    MIN_60(60),
    END_OF_SURAH(null, endOfSurah = true)
}

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentSurahNumber: Int = 0,
    val currentSurahName: String = "",
    val currentAyahNumber: Int = 0,
    val currentGlobalNumber: Int = 0,
    val reciterId: String = "Alafasy_128kbps",
    val playbackSpeed: Float = 1.0f,
    val repeatAyahCount: Int = 1, // 1 = no extra repeat, 2, 3, 5, -1 = infinite
    val rangeStartAyah: Int? = null,
    val rangeEndAyah: Int? = null,
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepRemainingSeconds: Long = 0L,
    val errorMessage: String? = null
)

data class SurahDownloadProgress(
    val reciterId: String,
    val surahNumber: Int,
    val downloaded: Int,
    val total: Int
)

data class PackDownloadProgress(
    val reciterId: String,
    val label: String,
    val currentSurahNumber: Int,
    val completedSurahs: Int,
    val totalSurahs: Int
)

class QuranAudioController(
    private val context: Context,
    private val dao: QuranDao,
    private val okHttpClient: OkHttpClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var sleepTimerJob: Job? = null
    private var currentAyahRepeatDone = 0
    private var lastTrackedIndex = -1
    private var isRepeatingSingleAyah = false

    private val _playbackState = MutableStateFlow(AudioPlaybackState())
    val playbackState: StateFlow<AudioPlaybackState> = _playbackState.asStateFlow()

    private val _activeDownloads = MutableStateFlow<Map<String, SurahDownloadProgress>>(emptyMap())
    val activeDownloads: StateFlow<Map<String, SurahDownloadProgress>> = _activeDownloads.asStateFlow()

    private val _activePackDownload = MutableStateFlow<PackDownloadProgress?>(null)
    val activePackDownload: StateFlow<PackDownloadProgress?> = _activePackDownload.asStateFlow()

    private val downloadJobs = mutableMapOf<String, Job>()
    private var packDownloadJob: Job? = null

    private val bundledManifest: Map<String, Set<String>> by lazy {
        runCatching {
            val raw = context.assets.open("offline_audio/manifest.json").bufferedReader().use { it.readText() }
            val json = JSONObject(raw)
            val map = HashMap<String, Set<String>>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val reciterId = keys.next()
                val arr = json.getJSONArray(reciterId)
                val set = HashSet<String>(arr.length())
                for (i in 0 until arr.length()) {
                    set.add(arr.getString(i))
                }
                map[reciterId] = set
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun isAyahBundledOffline(reciterId: String, surahNumber: Int, ayahNumber: Int): Boolean {
        val fname = String.format(Locale.US, "%03d%03d.mp3", surahNumber, ayahNumber)
        return bundledManifest[reciterId]?.contains(fname) == true
    }

    fun isSurahBundledOffline(reciterId: String, surahNumber: Int, ayahCount: Int): Boolean {
        if (ayahCount <= 0) return false
        val set = bundledManifest[reciterId] ?: return false
        for (a in 1..ayahCount) {
            val fname = String.format(Locale.US, "%03d%03d.mp3", surahNumber, a)
            if (fname !in set) return false
        }
        return true
    }

    fun bundledAyahCount(reciterId: String): Int = bundledManifest[reciterId]?.size ?: 0

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _playbackState.update { it.copy(isPlaying = isPlaying, errorMessage = null) }
        }

        override fun onPlaybackStateChanged(state: Int) {
            val buffering = state == Player.STATE_BUFFERING
            _playbackState.update { it.copy(isBuffering = buffering) }
            if (state == Player.STATE_ENDED) {
                val st = _playbackState.value
                if (st.sleepTimerOption.endOfSurah) {
                    setSleepTimer(SleepTimerOption.OFF)
                }
                if (st.rangeStartAyah != null && st.rangeEndAyah != null) {
                    controller?.seekTo(0, 0L)
                    controller?.play()
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val ctrl = controller ?: return
            val st = _playbackState.value
            val newIndex = ctrl.currentMediaItemIndex

            // Handle per-ayah repetition when transitioning automatically to next ayah
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
                lastTrackedIndex >= 0 &&
                st.repeatAyahCount != 1 &&
                !isRepeatingSingleAyah
            ) {
                val shouldRepeat = st.repeatAyahCount == -1 || (currentAyahRepeatDone + 1 < st.repeatAyahCount)
                if (shouldRepeat) {
                    currentAyahRepeatDone++
                    isRepeatingSingleAyah = true
                    ctrl.seekTo(lastTrackedIndex, 0L)
                    ctrl.play()
                    isRepeatingSingleAyah = false
                    return
                } else {
                    currentAyahRepeatDone = 0
                }
            } else if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                currentAyahRepeatDone = 0
            }

            lastTrackedIndex = newIndex
            updateFromMediaItem(mediaItem)
        }

        override fun onPlayerError(error: PlaybackException) {
            _playbackState.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Audio unavailable offline. Connect to stream or download this Surah."
                )
            }
        }
    }

    private fun updateFromMediaItem(item: MediaItem?) {
        val extras = item?.mediaMetadata?.extras ?: return
        val surah = extras.getInt("surah", 0)
        val ayah = extras.getInt("ayah", 0)
        val global = extras.getInt("global", 0)
        val surahName = extras.getString("surahName") ?: ""
        if (surah > 0) {
            _playbackState.update {
                it.copy(
                    currentSurahNumber = surah,
                    currentSurahName = surahName,
                    currentAyahNumber = ayah,
                    currentGlobalNumber = global,
                    errorMessage = null
                )
            }
        }
    }

    private fun ensureController(onReady: (MediaController) -> Unit) {
        val existing = controller
        if (existing != null && existing.isConnected) {
            onReady(existing)
            return
        }
        val token = SessionToken(context, ComponentName(context, QuranAudioService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            {
                try {
                    val ctrl = future.get()
                    ctrl.addListener(playerListener)
                    controller = ctrl
                    onReady(ctrl)
                } catch (e: Exception) {
                    _playbackState.update {
                        it.copy(errorMessage = e.localizedMessage ?: "Audio service unavailable")
                    }
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun getLocalAudioFile(reciterId: String, surahNumber: Int, ayahNumber: Int): File {
        val dir = File(context.filesDir, "audio/$reciterId/$surahNumber")
        val name = String.format(Locale.US, "%03d%03d.mp3", surahNumber, ayahNumber)
        return File(dir, name)
    }

    fun playSurahFromAyah(
        surahNumber: Int,
        surahName: String,
        ayahs: List<AyahEntity>,
        startAyahNumber: Int,
        reciterId: String,
        speed: Float = _playbackState.value.playbackSpeed,
        rangeStart: Int? = null,
        rangeEnd: Int? = null
    ) {
        if (ayahs.isEmpty()) return
        val reciter = ReciterCatalog.byId(reciterId)
        val filtered = if (rangeStart != null && rangeEnd != null) {
            val lo = minOf(rangeStart, rangeEnd)
            val hi = maxOf(rangeStart, rangeEnd)
            ayahs.filter { it.ayahNumber in lo..hi }.ifEmpty { ayahs }
        } else {
            ayahs
        }

        val items = filtered.map { ayah ->
            val localFile = getLocalAudioFile(reciter.id, ayah.surahNumber, ayah.ayahNumber)
            val fileName = String.format(Locale.US, "%03d%03d.mp3", ayah.surahNumber, ayah.ayahNumber)
            val uri = when {
                localFile.exists() && localFile.length() > 0L -> Uri.fromFile(localFile)
                isAyahBundledOffline(reciter.id, ayah.surahNumber, ayah.ayahNumber) ->
                    Uri.parse("asset:///offline_audio/${reciter.id}/$fileName")
                else -> Uri.parse(reciter.ayahAudioUrl(ayah.surahNumber, ayah.ayahNumber))
            }
            val extras = Bundle().apply {
                putInt("surah", ayah.surahNumber)
                putInt("ayah", ayah.ayahNumber)
                putInt("global", ayah.globalNumber)
                putString("surahName", surahName)
            }
            val metadata = MediaMetadata.Builder()
                .setTitle("$surahName • ${ayah.surahNumber}:${ayah.ayahNumber}")
                .setArtist(reciter.nameEnglish)
                .setAlbumTitle("Noor Quran")
                .setExtras(extras)
                .build()
            MediaItem.Builder()
                .setMediaId("${ayah.surahNumber}:${ayah.ayahNumber}")
                .setUri(uri)
                .setMediaMetadata(metadata)
                .build()
        }

        val startIndex = filtered.indexOfFirst { it.ayahNumber == startAyahNumber }.coerceAtLeast(0)
        currentAyahRepeatDone = 0
        lastTrackedIndex = startIndex

        _playbackState.update {
            it.copy(
                currentSurahNumber = surahNumber,
                currentSurahName = surahName,
                currentAyahNumber = filtered[startIndex].ayahNumber,
                currentGlobalNumber = filtered[startIndex].globalNumber,
                reciterId = reciter.id,
                playbackSpeed = speed,
                rangeStartAyah = rangeStart,
                rangeEndAyah = rangeEnd,
                errorMessage = null
            )
        }

        ensureController { ctrl ->
            ctrl.repeatMode = if (rangeStart != null && rangeEnd != null) {
                Player.REPEAT_MODE_ALL
            } else {
                Player.REPEAT_MODE_OFF
            }
            ctrl.setPlaybackSpeed(speed)
            ctrl.setMediaItems(items, startIndex, 0L)
            ctrl.prepare()
            ctrl.play()
        }
    }

    fun playSingleVerse(
        surahName: String,
        ayah: AyahEntity,
        reciterId: String
    ) {
        playSurahFromAyah(
            surahNumber = ayah.surahNumber,
            surahName = surahName,
            ayahs = listOf(ayah),
            startAyahNumber = ayah.ayahNumber,
            reciterId = reciterId
        )
    }

    fun togglePlayPause() {
        ensureController { ctrl ->
            if (ctrl.isPlaying) ctrl.pause() else ctrl.play()
        }
    }

    fun nextAyah() {
        currentAyahRepeatDone = 0
        controller?.let { ctrl ->
            if (ctrl.hasNextMediaItem()) {
                ctrl.seekToNextMediaItem()
                ctrl.play()
            }
        }
    }

    fun previousAyah() {
        currentAyahRepeatDone = 0
        controller?.let { ctrl ->
            if (ctrl.hasPreviousMediaItem()) {
                ctrl.seekToPreviousMediaItem()
                ctrl.play()
            } else {
                ctrl.seekTo(0L)
            }
        }
    }

    fun stopPlayback() {
        sleepTimerJob?.cancel()
        controller?.stop()
        _playbackState.update {
            it.copy(
                isPlaying = false,
                isBuffering = false,
                currentSurahNumber = 0,
                currentAyahNumber = 0,
                currentGlobalNumber = 0,
                sleepTimerOption = SleepTimerOption.OFF,
                sleepRemainingSeconds = 0L
            )
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _playbackState.update { it.copy(playbackSpeed = clamped) }
        controller?.setPlaybackSpeed(clamped)
    }

    fun setRepeatAyahCount(count: Int) {
        currentAyahRepeatDone = 0
        _playbackState.update { it.copy(repeatAyahCount = count) }
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepTimerJob?.cancel()
        val mins = option.minutes
        if (mins == null) {
            _playbackState.update {
                it.copy(sleepTimerOption = option, sleepRemainingSeconds = 0L)
            }
            return
        }
        val totalSeconds = mins * 60L
        _playbackState.update {
            it.copy(sleepTimerOption = option, sleepRemainingSeconds = totalSeconds)
        }
        sleepTimerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0L) {
                delay(1000L)
                remaining--
                _playbackState.update { it.copy(sleepRemainingSeconds = remaining) }
            }
            controller?.pause()
            _playbackState.update {
                it.copy(
                    isPlaying = false,
                    sleepTimerOption = SleepTimerOption.OFF,
                    sleepRemainingSeconds = 0L
                )
            }
        }
    }

    fun downloadSurahAudio(reciterId: String, surahNumber: Int) {
        val key = "$reciterId:$surahNumber"
        if (downloadJobs[key]?.isActive == true) return
        val reciter = ReciterCatalog.byId(reciterId)

        downloadJobs[key] = scope.launch(Dispatchers.IO) {
            try {
                val ayahs = dao.getAyahsBySurahOnce(surahNumber)
                if (ayahs.isEmpty()) return@launch
                val total = ayahs.size
                var downloaded = 0
                var totalBytes = 0L

                val targetDir = File(context.filesDir, "audio/${reciter.id}/$surahNumber")
                targetDir.mkdirs()

                _activeDownloads.update {
                    it + (key to SurahDownloadProgress(reciter.id, surahNumber, 0, total))
                }

                for (ayah in ayahs) {
                    val file = getLocalAudioFile(reciter.id, surahNumber, ayah.ayahNumber)
                    if (!file.exists() || file.length() == 0L) {
                        val req = Request.Builder()
                            .url(reciter.ayahAudioUrl(surahNumber, ayah.ayahNumber))
                            .build()
                        okHttpClient.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) error("HTTP ${resp.code}")
                            val bytes = resp.body?.bytes() ?: error("Empty body")
                            file.writeBytes(bytes)
                        }
                    }
                    totalBytes += file.length()
                    downloaded++
                    _activeDownloads.update {
                        it + (key to SurahDownloadProgress(reciter.id, surahNumber, downloaded, total))
                    }
                    if (downloaded % 5 == 0 || downloaded == total) {
                        dao.insertAudioDownload(
                            AudioDownloadEntity(
                                reciterId = reciter.id,
                                surahNumber = surahNumber,
                                downloadedAyahs = downloaded,
                                totalAyahs = total,
                                completed = downloaded == total,
                                sizeBytes = totalBytes,
                                updatedAtMillis = System.currentTimeMillis()
                            )
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _playbackState.update {
                    it.copy(errorMessage = "Download paused: ${e.localizedMessage ?: "Network unavailable"}")
                }
            } finally {
                _activeDownloads.update { it - key }
                downloadJobs.remove(key)
            }
        }
    }

    fun downloadSurahPack(reciterId: String, surahNumbers: List<Int>, label: String) {
        if (packDownloadJob?.isActive == true) return
        val reciter = ReciterCatalog.byId(reciterId)
        val targets = surahNumbers.distinct().filter { it in 1..114 }
        if (targets.isEmpty()) return

        packDownloadJob = scope.launch(Dispatchers.IO) {
            try {
                var doneCount = 0
                for (surahNum in targets) {
                    _activePackDownload.value = PackDownloadProgress(
                        reciterId = reciter.id,
                        label = label,
                        currentSurahNumber = surahNum,
                        completedSurahs = doneCount,
                        totalSurahs = targets.size
                    )
                    val ayahs = dao.getAyahsBySurahOnce(surahNum)
                    if (ayahs.isEmpty()) {
                        doneCount++
                        continue
                    }
                    // Skip if all ayahs are already pre-installed in APK assets
                    if (isSurahBundledOffline(reciter.id, surahNum, ayahs.size)) {
                        doneCount++
                        continue
                    }

                    val targetDir = File(context.filesDir, "audio/${reciter.id}/$surahNum")
                    targetDir.mkdirs()
                    var downloaded = 0
                    var totalBytes = 0L

                    for (ayah in ayahs) {
                        val file = getLocalAudioFile(reciter.id, surahNum, ayah.ayahNumber)
                        if (!file.exists() || file.length() == 0L) {
                            if (!isAyahBundledOffline(reciter.id, surahNum, ayah.ayahNumber)) {
                                val req = Request.Builder()
                                    .url(reciter.ayahAudioUrl(surahNum, ayah.ayahNumber))
                                    .build()
                                okHttpClient.newCall(req).execute().use { resp ->
                                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                                    val bytes = resp.body?.bytes() ?: error("Empty body")
                                    file.writeBytes(bytes)
                                }
                            }
                        }
                        totalBytes += file.length()
                        downloaded++
                    }

                    dao.insertAudioDownload(
                        AudioDownloadEntity(
                            reciterId = reciter.id,
                            surahNumber = surahNum,
                            downloadedAyahs = ayahs.size,
                            totalAyahs = ayahs.size,
                            completed = true,
                            sizeBytes = totalBytes,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                    doneCount++
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _playbackState.update {
                    it.copy(errorMessage = "Download paused: ${e.localizedMessage ?: "Network unavailable"}")
                }
            } finally {
                _activePackDownload.value = null
                packDownloadJob = null
            }
        }
    }

    fun cancelPackDownload() {
        packDownloadJob?.cancel()
        packDownloadJob = null
        _activePackDownload.value = null
    }

    suspend fun deleteSurahAudio(reciterId: String, surahNumber: Int) = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "audio/$reciterId/$surahNumber")
        if (dir.exists()) dir.deleteRecursively()
        dao.deleteAudioDownload(reciterId, surahNumber)
    }

    fun clearError() {
        _playbackState.update { it.copy(errorMessage = null) }
    }
}
