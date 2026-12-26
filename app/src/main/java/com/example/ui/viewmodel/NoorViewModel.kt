package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.AppContainer
import com.example.audio.AudioPlaybackState
import com.example.audio.PackDownloadProgress
import com.example.audio.SleepTimerOption
import com.example.audio.SurahDownloadProgress
import com.example.data.cloud.SyncSummary
import com.example.data.cloud.authStateFlow
import com.example.data.local.AccentPalette
import com.example.data.local.AppThemeMode
import com.example.data.local.ArabicNormalizer
import com.example.data.local.AudioDownloadEntity
import com.example.data.local.AyahDisplayItem
import com.example.data.local.AyahEntity
import com.example.data.local.AyahTranslationEntity
import com.example.data.local.BookmarkCollectionEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.QuranArabicFont
import com.example.data.local.ReadingLogEntity
import com.example.data.local.ReadingMode
import com.example.data.local.ReadingPlanEntity
import com.example.data.local.SearchMatchWithContext
import com.example.data.local.SeedState
import com.example.data.local.SurahEntity
import com.example.data.local.TranslationEditionEntity
import com.example.data.local.UserPreferences
import com.example.data.local.VerseNoteEntity
import com.example.notifications.ReminderScheduler
import com.example.widget.DailyVerseCatalog
import com.example.widget.DailyVerseData
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class SearchFilter { ALL, ARABIC, TRANSLATION, SURAHS, NOTES }

data class SearchUiState(
    val query: String = "",
    val filter: SearchFilter = SearchFilter.ALL,
    val directReference: Pair<SurahEntity, AyahEntity>? = null,
    val matchingSurahs: List<SurahEntity> = emptyList(),
    val verseMatches: List<SearchMatchWithContext> = emptyList(),
    val isSearching: Boolean = false
)

data class CloudSyncUiState(
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val lastSummary: SyncSummary? = null
)

data class ReaderTarget(
    val surahNumber: Int = 1,
    val scrollToAyah: Int = 1,
    val pageNumber: Int = 1,
    val requestToken: Long = 0L
)

data class ReadingStats(
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val totalPagesRead: Int = 0,
    val totalVersesRead: Int = 0,
    val completionPercent: Float = 0f,
    val loggedEpochDays: Set<Long> = emptySet()
)

@OptIn(ExperimentalCoroutinesApi::class)
class NoorViewModel(
    private val app: Application,
    private val container: AppContainer
) : ViewModel() {

    private val dao = container.dao
    private val prefsRepo = container.preferencesRepository
    val audioController = container.audioController

    val seedState: StateFlow<SeedState> = container.datasetSeeder.seedState

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UserPreferences()
    )

    val allSurahs: StateFlow<List<SurahEntity>> = dao.observeAllSurahs().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val translationEditions: StateFlow<List<TranslationEditionEntity>> = dao.observeTranslationEditions().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val collections: StateFlow<List<BookmarkCollectionEntity>> = dao.observeCollections().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val bookmarks: StateFlow<List<BookmarkEntity>> = dao.observeBookmarks().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val notes: StateFlow<List<VerseNoteEntity>> = dao.observeNotes().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val journalEntries: StateFlow<List<JournalEntryEntity>> = dao.observeJournalEntries().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val readingPlans: StateFlow<List<ReadingPlanEntity>> = dao.observeReadingPlans().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val readingLogs: StateFlow<List<ReadingLogEntity>> = dao.observeReadingLogs().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val audioDownloads: StateFlow<List<AudioDownloadEntity>> = dao.observeAllAudioDownloads().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val playbackState: StateFlow<AudioPlaybackState> = audioController.playbackState
    val activeAudioDownloads: StateFlow<Map<String, SurahDownloadProgress>> = audioController.activeDownloads
    val activePackDownload: StateFlow<PackDownloadProgress?> = audioController.activePackDownload

    val currentUser: StateFlow<FirebaseUser?> = if (FirebaseApp.getApps(app).isNotEmpty()) {
        Firebase.auth.authStateFlow().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = Firebase.auth.currentUser
        )
    } else {
        MutableStateFlow(null)
    }

    private val _dailyVerse = MutableStateFlow<DailyVerseData?>(null)
    val dailyVerse: StateFlow<DailyVerseData?> = _dailyVerse.asStateFlow()

    private val _bismillahText = MutableStateFlow("")
    val bismillahText: StateFlow<String> = _bismillahText.asStateFlow()

    private val _initialStateReady = MutableStateFlow(false)
    val initialStateReady: StateFlow<Boolean> = _initialStateReady.asStateFlow()

    private val _initialStartOnReader = MutableStateFlow(true)
    val initialStartOnReader: StateFlow<Boolean> = _initialStartOnReader.asStateFlow()

    private val _readerTarget = MutableStateFlow(ReaderTarget())
    val readerTarget: StateFlow<ReaderTarget> = _readerTarget.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _downloadingEditions = MutableStateFlow<Set<String>>(emptySet())
    val downloadingEditions: StateFlow<Set<String>> = _downloadingEditions.asStateFlow()

    private val _cloudSyncState = MutableStateFlow(CloudSyncUiState())
    val cloudSyncState: StateFlow<CloudSyncUiState> = _cloudSyncState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val currentSurahAyahs: StateFlow<List<AyahDisplayItem>> = _readerTarget
        .flatMapLatest { target ->
            combine(
                dao.observeAyahsBySurah(target.surahNumber),
                dao.observeEnabledTranslationsForSurah(target.surahNumber),
                dao.observeTranslationEditions(),
                dao.observeBookmarks(),
                dao.observeNotes(),
                allSurahs
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                val ayahs = values[0] as List<AyahEntity>
                @Suppress("UNCHECKED_CAST")
                val transList = values[1] as List<AyahTranslationEntity>
                @Suppress("UNCHECKED_CAST")
                val editions = values[2] as List<TranslationEditionEntity>
                @Suppress("UNCHECKED_CAST")
                val bmList = values[3] as List<BookmarkEntity>
                @Suppress("UNCHECKED_CAST")
                val noteList = values[4] as List<VerseNoteEntity>
                @Suppress("UNCHECKED_CAST")
                val surahList = values[5] as List<SurahEntity>

                val surah = surahList.firstOrNull { it.number == target.surahNumber }
                val editionNames = editions.associate { it.id to it.name }
                val transByGlobal = transList.groupBy { it.globalNumber }
                val bookmarkedGlobals = bmList.map { it.globalNumber }.toSet()
                val noteByGlobal = noteList.associateBy { it.globalNumber }

                ayahs.map { ayah ->
                    val translations = transByGlobal[ayah.globalNumber].orEmpty().map { tr ->
                        (editionNames[tr.editionId] ?: tr.editionId) to tr.text
                    }
                    AyahDisplayItem(
                        ayah = ayah,
                        surahNameArabic = surah?.nameArabic ?: "",
                        surahNameEnglish = surah?.nameEnglish ?: "",
                        translations = translations,
                        bookmarked = ayah.globalNumber in bookmarkedGlobals,
                        noteContent = noteByGlobal[ayah.globalNumber]?.content
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val readingStats: StateFlow<ReadingStats> = combine(readingLogs, readingPlans) { logs, plans ->
        computeReadingStats(logs, plans)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ReadingStats()
    )

    init {
        viewModelScope.launch {
            container.datasetSeeder.ensureSeeded()
            _bismillahText.value = withContext(Dispatchers.IO) {
                dao.getAyah(1, 1)?.arabicUthmani ?: ""
            }
            val prefs = prefsRepo.getSnapshot()
            _initialStartOnReader.value = prefs.openDirectToLastRead
            _readerTarget.value = ReaderTarget(
                surahNumber = prefs.resumeSurah,
                scrollToAyah = prefs.resumeAyah,
                pageNumber = prefs.resumePage,
                requestToken = System.currentTimeMillis()
            )
            _initialStateReady.value = true
            refreshDailyVerse()
        }
    }

    private suspend fun refreshDailyVerse() {
        val daily = withContext(Dispatchers.IO) { DailyVerseCatalog.loadTodayVerse(dao) }
        _dailyVerse.value = daily
        if (daily != null) {
            DailyVerseCatalog.cacheAndRefreshWidgets(app, daily)
        }
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    // --- Navigation to specific Surah / Juz / Hizb / Page / Reference ---
    fun openSurahAyah(surahNumber: Int, ayahNumber: Int = 1, knownPage: Int? = null) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val safeAyah = ayahNumber.coerceAtLeast(1)
        val immediatePage = knownPage?.coerceIn(1, 604)
            ?: if (safeAyah == 1) allSurahs.value.firstOrNull { it.number == safeSurah }?.startPage else null
        if (immediatePage != null) {
            _readerTarget.value = ReaderTarget(
                surahNumber = safeSurah,
                scrollToAyah = safeAyah,
                pageNumber = immediatePage,
                requestToken = System.currentTimeMillis()
            )
        }
        viewModelScope.launch {
            val ayah = withContext(Dispatchers.IO) {
                dao.getAyah(safeSurah, safeAyah) ?: dao.getAyah(safeSurah, 1)
            }
            if (ayah != null) {
                _readerTarget.value = ReaderTarget(
                    surahNumber = ayah.surahNumber,
                    scrollToAyah = ayah.ayahNumber,
                    pageNumber = ayah.page,
                    requestToken = System.currentTimeMillis()
                )
                prefsRepo.updateLastRead(ayah.surahNumber, ayah.ayahNumber, ayah.page)
            }
        }
    }

    fun openResumeReading() {
        val prefs = preferences.value
        openSurahAyah(
            surahNumber = prefs.resumeSurah,
            ayahNumber = prefs.resumeAyah,
            knownPage = prefs.resumePage
        )
    }

    fun openLastBrowsed() {
        val prefs = preferences.value
        openSurahAyah(
            surahNumber = prefs.lastSurah,
            ayahNumber = prefs.lastAyah,
            knownPage = prefs.lastPage
        )
    }

    fun updateLastReadPosition(surahNumber: Int, ayahNumber: Int, page: Int) {
        viewModelScope.launch {
            prefsRepo.updateLastRead(surahNumber, ayahNumber, page)
        }
    }

    fun saveReadingRibbon(surahNumber: Int, ayahNumber: Int, page: Int, message: String? = null) {
        viewModelScope.launch {
            prefsRepo.saveReadingRibbon(surahNumber, ayahNumber, page)
            if (!message.isNullOrBlank()) {
                _snackbarMessage.value = message
            }
        }
    }

    fun clearReadingRibbon(message: String? = null) {
        viewModelScope.launch {
            prefsRepo.clearReadingRibbon()
            if (!message.isNullOrBlank()) {
                _snackbarMessage.value = message
            }
        }
    }

    fun setOpenDirectToLastRead(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setOpenDirectToLastRead(enabled) }
    }

    fun openJuz(juzNumber: Int) {
        viewModelScope.launch {
            val first = dao.getFirstAyahOfJuz(juzNumber.coerceIn(1, 30)) ?: return@launch
            openSurahAyah(first.surahNumber, first.ayahNumber)
        }
    }

    fun openHizb(hizbNumber: Int) {
        viewModelScope.launch {
            val safeHizb = hizbNumber.coerceIn(1, 60)
            val startQuarter = (safeHizb - 1) * 4 + 1
            val endQuarter = safeHizb * 4
            val first = dao.getFirstAyahOfHizb(startQuarter, endQuarter) ?: return@launch
            openSurahAyah(first.surahNumber, first.ayahNumber)
        }
    }

    fun openPage(pageNumber: Int) {
        val safePage = pageNumber.coerceIn(1, 604)
        _readerTarget.value = _readerTarget.value.copy(
            pageNumber = safePage,
            requestToken = System.currentTimeMillis()
        )
        viewModelScope.launch {
            val first = withContext(Dispatchers.IO) { dao.getFirstAyahOfPage(safePage) } ?: return@launch
            _readerTarget.value = ReaderTarget(
                surahNumber = first.surahNumber,
                scrollToAyah = first.ayahNumber,
                pageNumber = safePage,
                requestToken = System.currentTimeMillis()
            )
            prefsRepo.updateLastRead(first.surahNumber, first.ayahNumber, safePage)
        }
    }

    suspend fun loadMushafPageItems(pageNumber: Int): List<AyahDisplayItem> = withContext(Dispatchers.IO) {
        val safePage = pageNumber.coerceIn(1, 604)
        val ayahs = dao.getAyahsByPageOnce(safePage)
        if (ayahs.isEmpty()) return@withContext emptyList()
        val globals = ayahs.map { it.globalNumber }
        val translations = dao.getEnabledTranslationsForGlobalsOnce(globals)
        val editions = translationEditions.value.associate { it.id to it.name }
        val surahMap = allSurahs.value.associateBy { it.number }
        val bmGlobals = bookmarks.value.map { it.globalNumber }.toSet()
        val noteMap = notes.value.associateBy { it.globalNumber }
        val transByGlobal = translations.groupBy { it.globalNumber }

        ayahs.map { ayah ->
            val surah = surahMap[ayah.surahNumber]
            val trList = transByGlobal[ayah.globalNumber].orEmpty().map { tr ->
                (editions[tr.editionId] ?: tr.editionId) to tr.text
            }
            AyahDisplayItem(
                ayah = ayah,
                surahNameArabic = surah?.nameArabic ?: "",
                surahNameEnglish = surah?.nameEnglish ?: "",
                translations = trList,
                bookmarked = ayah.globalNumber in bmGlobals,
                noteContent = noteMap[ayah.globalNumber]?.content
            )
        }
    }

    suspend fun getPageForGlobalAyah(globalNumber: Int): Int? = withContext(Dispatchers.IO) {
        dao.getAyahByGlobal(globalNumber)?.page
    }

    fun setReadingMode(mode: ReadingMode) {
        viewModelScope.launch { prefsRepo.setReadingMode(mode) }
    }

    fun jumpToReferenceString(input: String, onResolved: () -> Unit = {}): Boolean {
        val parsed = ArabicNormalizer.parseVerseReference(input) ?: return false
        openSurahAyah(parsed.first, parsed.second)
        onResolved()
        return true
    }

    // --- Audio ---
    fun playFromVerse(surahNumber: Int, ayahNumber: Int, rangeStart: Int? = null, rangeEnd: Int? = null) {
        viewModelScope.launch {
            val surah = dao.getSurah(surahNumber) ?: return@launch
            val ayahs = dao.getAyahsBySurahOnce(surahNumber)
            val prefs = preferences.value
            audioController.playSurahFromAyah(
                surahNumber = surahNumber,
                surahName = if (prefs.uiLanguage == "en") surah.nameEnglish else surah.nameArabic,
                ayahs = ayahs,
                startAyahNumber = ayahNumber,
                reciterId = prefs.selectedReciterId,
                speed = prefs.playbackSpeed,
                rangeStart = rangeStart,
                rangeEnd = rangeEnd
            )
        }
    }

    fun playSurahWithReciter(reciterId: String, surahNumber: Int, startAyah: Int = 1) {
        viewModelScope.launch {
            prefsRepo.setReciterId(reciterId)
            val surah = dao.getSurah(surahNumber) ?: return@launch
            val ayahs = dao.getAyahsBySurahOnce(surahNumber)
            val prefs = preferences.value
            audioController.playSurahFromAyah(
                surahNumber = surahNumber,
                surahName = if (prefs.uiLanguage == "en") surah.nameEnglish else surah.nameArabic,
                ayahs = ayahs,
                startAyahNumber = startAyah,
                reciterId = reciterId,
                speed = prefs.playbackSpeed,
                rangeStart = null,
                rangeEnd = null
            )
        }
    }

    fun playDailyVerse() {
        val daily = _dailyVerse.value ?: return
        val prefs = preferences.value
        audioController.playSingleVerse(
            surahName = if (prefs.uiLanguage == "en") daily.surah.nameEnglish else daily.surah.nameArabic,
            ayah = daily.ayah,
            reciterId = prefs.selectedReciterId
        )
    }

    fun selectReciter(reciterId: String) {
        viewModelScope.launch { prefsRepo.setReciterId(reciterId) }
    }

    fun setPlaybackSpeed(speed: Float) {
        viewModelScope.launch { prefsRepo.setPlaybackSpeed(speed) }
        audioController.setPlaybackSpeed(speed)
    }

    fun setRepeatAyahCount(count: Int) {
        audioController.setRepeatAyahCount(count)
    }

    fun setSleepTimer(option: SleepTimerOption) {
        audioController.setSleepTimer(option)
    }

    fun downloadSurahAudio(surahNumber: Int) {
        audioController.downloadSurahAudio(preferences.value.selectedReciterId, surahNumber)
    }

    fun downloadSurahAudioForReciter(reciterId: String, surahNumber: Int) {
        audioController.downloadSurahAudio(reciterId, surahNumber)
    }

    fun downloadJuzAmmaPack(reciterId: String = preferences.value.selectedReciterId) {
        val label = if (preferences.value.uiLanguage == "en") "Juz Amma (78–114)" else "جزء عمّ (78–114)"
        audioController.downloadSurahPack(reciterId, (78..114).toList(), label)
    }

    fun downloadFullQuranPack(reciterId: String = preferences.value.selectedReciterId) {
        val label = if (preferences.value.uiLanguage == "en") "Full Quran (1–114)" else "المصحف الكامل (1–114)"
        audioController.downloadSurahPack(reciterId, (1..114).toList(), label)
    }

    fun cancelPackDownload() {
        audioController.cancelPackDownload()
    }

    fun isSurahBundledOffline(reciterId: String, surahNumber: Int, ayahCount: Int): Boolean =
        audioController.isSurahBundledOffline(reciterId, surahNumber, ayahCount)

    fun bundledAyahCount(reciterId: String): Int =
        audioController.bundledAyahCount(reciterId)

    fun deleteSurahAudio(reciterId: String, surahNumber: Int) {
        viewModelScope.launch {
            audioController.deleteSurahAudio(reciterId, surahNumber)
        }
    }

    // --- Translations (Offline Download + Toggle) ---
    fun toggleShowTranslation() {
        viewModelScope.launch {
            prefsRepo.setShowTranslation(!preferences.value.showTranslation)
        }
    }

    fun toggleTranslationEdition(editionId: String, enabled: Boolean) {
        viewModelScope.launch {
            dao.setTranslationEnabled(editionId, enabled)
            refreshDailyVerse()
        }
    }

    fun downloadTranslationEdition(edition: TranslationEditionEntity) {
        if (edition.id in _downloadingEditions.value) return
        viewModelScope.launch {
            _downloadingEditions.update { it + edition.id }
            try {
                val response = withContext(Dispatchers.IO) {
                    container.alQuranApi.getQuranEdition(edition.id)
                }
                val surahs = response.data?.surahs.orEmpty()
                if (surahs.size != 114) error("Incomplete translation dataset")
                val rows = ArrayList<AyahTranslationEntity>(6236)
                for (surah in surahs) {
                    for (ayah in surah.ayahs) {
                        rows.add(
                            AyahTranslationEntity(
                                editionId = edition.id,
                                globalNumber = ayah.number,
                                surahNumber = surah.number,
                                ayahNumber = ayah.numberInSurah,
                                text = ayah.text
                            )
                        )
                    }
                }
                withContext(Dispatchers.IO) {
                    container.database.withTransaction {
                        dao.insertTranslationEdition(edition.copy(downloaded = true, enabled = true))
                        rows.chunked(500).forEach { dao.insertAyahTranslations(it) }
                    }
                }
                refreshDailyVerse()
                showMessage("${edition.name} saved for offline reading")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage("Could not download ${edition.name}: ${e.localizedMessage ?: "Offline"}")
            } finally {
                _downloadingEditions.update { it - edition.id }
            }
        }
    }

    fun deleteTranslationEdition(edition: TranslationEditionEntity) {
        if (edition.id == "en.sahih") return
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteTranslationsForEdition(edition.id)
            dao.markTranslationDeleted(edition.id)
        }
    }

    // --- Search ---
    fun updateSearchQuery(query: String) {
        _searchState.update { it.copy(query = query) }
        runSearch(query, _searchState.value.filter)
    }

    fun updateSearchFilter(filter: SearchFilter) {
        _searchState.update { it.copy(filter = filter) }
        runSearch(_searchState.value.query, filter)
    }

    private fun runSearch(rawQuery: String, filter: SearchFilter) {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) {
            _searchState.update {
                it.copy(
                    directReference = null,
                    matchingSurahs = emptyList(),
                    verseMatches = emptyList(),
                    isSearching = false
                )
            }
            return
        }

        viewModelScope.launch {
            _searchState.update { it.copy(isSearching = true) }
            val result = withContext(Dispatchers.IO) {
                val surahsMap = dao.getAllSurahsOnce().associateBy { it.number }

                // Direct Surah:Ayah reference check
                val parsedRef = ArabicNormalizer.parseVerseReference(trimmed)
                val directRef = if (parsedRef != null) {
                    val s = surahsMap[parsedRef.first]
                    val a = dao.getAyah(parsedRef.first, parsedRef.second)
                    if (s != null && a != null) s to a else null
                } else null

                val normalizedArabicQuery = ArabicNormalizer.normalize(trimmed)
                val lowerQuery = trimmed.lowercase()

                val matchingSurahs = if (filter == SearchFilter.ALL || filter == SearchFilter.SURAHS) {
                    surahsMap.values.filter { s ->
                        s.nameEnglish.lowercase().contains(lowerQuery) ||
                            s.englishMeaning.lowercase().contains(lowerQuery) ||
                            ArabicNormalizer.normalize(s.nameArabic).contains(normalizedArabicQuery) ||
                            s.number.toString() == trimmed
                    }.sortedBy { it.number }.take(12)
                } else emptyList()

                val matchedAyahs = LinkedHashMap<Int, Pair<AyahEntity, String?>>() // globalNum -> (ayah, matchedNote)

                if (filter == SearchFilter.ALL || filter == SearchFilter.ARABIC) {
                    if (normalizedArabicQuery.any { it in '\u0600'..'\u06FF' }) {
                        dao.searchArabicAyahs(normalizedArabicQuery).forEach { ayah ->
                            matchedAyahs.putIfAbsent(ayah.globalNumber, ayah to null)
                        }
                    }
                }

                if (filter == SearchFilter.ALL || filter == SearchFilter.TRANSLATION) {
                    if (trimmed.length >= 2) {
                        val trHits = dao.searchTranslations(trimmed)
                        val globals = trHits.map { it.globalNumber }.distinct().take(60)
                        if (globals.isNotEmpty()) {
                            dao.getAyahsByGlobalNumbers(globals).forEach { ayah ->
                                matchedAyahs.putIfAbsent(ayah.globalNumber, ayah to null)
                            }
                        }
                    }
                }

                if (filter == SearchFilter.ALL || filter == SearchFilter.NOTES) {
                    val noteHits = dao.searchNotes(trimmed)
                    for (note in noteHits) {
                        val ayah = dao.getAyahByGlobal(note.globalNumber)
                        if (ayah != null) {
                            matchedAyahs[ayah.globalNumber] = ayah to note.content
                        }
                    }
                }

                // Fetch surrounding context (previous and next ayah) for each match
                val contextMatches = matchedAyahs.values.take(40).mapNotNull { (ayah, matchedNote) ->
                    val surah = surahsMap[ayah.surahNumber] ?: return@mapNotNull null
                    val prev = if (ayah.globalNumber > 1) dao.getAyahByGlobal(ayah.globalNumber - 1) else null
                    val next = if (ayah.globalNumber < 6236) dao.getAyahByGlobal(ayah.globalNumber + 1) else null
                    val tr = dao.getPrimaryTranslationForAyah(ayah.globalNumber)?.text
                        ?: dao.getTranslationForAyah(ayah.globalNumber, "en.sahih")?.text
                        ?: ""
                    SearchMatchWithContext(
                        ayah = ayah,
                        surah = surah,
                        translationText = tr,
                        previousAyah = prev?.takeIf { it.surahNumber == ayah.surahNumber },
                        nextAyah = next?.takeIf { it.surahNumber == ayah.surahNumber },
                        matchedNote = matchedNote
                    )
                }

                Triple(directRef, matchingSurahs, contextMatches)
            }

            _searchState.update {
                it.copy(
                    directReference = result.first,
                    matchingSurahs = result.second,
                    verseMatches = result.third,
                    isSearching = false
                )
            }
        }
    }

    // --- Bookmarks, Named Collections, Private Notes, Reflection Journal ---
    fun toggleBookmark(ayah: AyahEntity, collectionId: String = "col_favorites") {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = dao.getBookmarkByGlobal(ayah.globalNumber)
            if (existing != null && existing.collectionId == collectionId) {
                dao.deleteBookmark(existing.id)
            } else {
                dao.insertBookmark(
                    BookmarkEntity(
                        id = existing?.id ?: "bm_${ayah.surahNumber}_${ayah.ayahNumber}",
                        surahNumber = ayah.surahNumber,
                        ayahNumber = ayah.ayahNumber,
                        globalNumber = ayah.globalNumber,
                        collectionId = collectionId,
                        createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun deleteBookmark(bookmarkId: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteBookmark(bookmarkId) }
    }

    fun createCollection(name: String, colorHex: String) {
        val clean = name.trim().take(60)
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertCollection(
                BookmarkCollectionEntity(
                    id = "col_${UUID.randomUUID().toString().take(8)}",
                    name = clean,
                    colorHex = colorHex,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteCollection(collectionId: String) {
        if (collectionId == "col_favorites") return
        viewModelScope.launch(Dispatchers.IO) { dao.deleteCollection(collectionId) }
    }

    fun saveVerseNote(ayah: AyahEntity, content: String) {
        val clean = content.trim().take(5000)
        viewModelScope.launch(Dispatchers.IO) {
            val existing = dao.getNoteByGlobal(ayah.globalNumber)
            if (clean.isEmpty()) {
                if (existing != null) dao.deleteNote(existing.id)
            } else {
                val now = System.currentTimeMillis()
                dao.insertNote(
                    VerseNoteEntity(
                        id = existing?.id ?: "note_${ayah.surahNumber}_${ayah.ayahNumber}",
                        surahNumber = ayah.surahNumber,
                        ayahNumber = ayah.ayahNumber,
                        globalNumber = ayah.globalNumber,
                        content = clean,
                        createdAtMillis = existing?.createdAtMillis ?: now,
                        updatedAtMillis = now
                    )
                )
            }
        }
    }

    fun deleteVerseNote(noteId: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteNote(noteId) }
    }

    fun saveJournalEntry(
        existingId: String?,
        title: String,
        body: String,
        moodTag: String,
        linkedSurah: Int,
        linkedAyah: Int
    ) {
        val cleanTitle = title.trim().take(120)
        val cleanBody = body.trim().take(10000)
        if (cleanTitle.isEmpty() || cleanBody.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val todayEpoch = System.currentTimeMillis() / 86_400_000L
            dao.insertJournalEntry(
                JournalEntryEntity(
                    id = existingId ?: "journal_${UUID.randomUUID().toString().take(10)}",
                    title = cleanTitle,
                    body = cleanBody,
                    moodTag = moodTag.trim().take(40),
                    dateEpochDay = todayEpoch,
                    linkedSurah = linkedSurah.coerceIn(0, 114),
                    linkedAyah = linkedAyah.coerceIn(0, 286),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
        }
    }

    fun deleteJournalEntry(entryId: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteJournalEntry(entryId) }
    }

    // --- Reading Plans, Logs, Streaks & Reminders ---
    fun startBuiltInPlan(planType: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val todayEpoch = System.currentTimeMillis() / 86_400_000L
            val (title, daily, total) = when (planType) {
                "KHATM_30" -> Triple("Complete Quran in 30 Days", 20, 604)
                "JUZ_DAILY" -> Triple("1 Juz a Day", 1, 30)
                "RAMADAN" -> Triple("Ramadan Khatm", 20, 604)
                else -> Triple("Steady Daily Reading", 5, 604)
            }
            dao.deactivateAllPlans()
            dao.insertReadingPlan(
                ReadingPlanEntity(
                    id = "plan_${planType.lowercase()}",
                    title = title,
                    planType = planType,
                    dailyTarget = daily,
                    totalTarget = total,
                    completedAmount = 0,
                    active = true,
                    startEpochDay = todayEpoch,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun createCustomPlan(title: String, planType: String, dailyTarget: Int, totalTarget: Int) {
        val cleanTitle = title.trim().take(100).ifBlank { "My Reading Plan" }
        viewModelScope.launch(Dispatchers.IO) {
            val todayEpoch = System.currentTimeMillis() / 86_400_000L
            dao.deactivateAllPlans()
            dao.insertReadingPlan(
                ReadingPlanEntity(
                    id = "plan_${UUID.randomUUID().toString().take(8)}",
                    title = cleanTitle,
                    planType = planType,
                    dailyTarget = dailyTarget.coerceIn(1, 6236),
                    totalTarget = totalTarget.coerceIn(1, 6236),
                    completedAmount = 0,
                    active = true,
                    startEpochDay = todayEpoch,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun activatePlan(planId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deactivateAllPlans()
            dao.activatePlan(planId)
        }
    }

    fun deletePlan(planId: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteReadingPlan(planId) }
    }

    fun logReadingSession(pages: Int = 2, verses: Int = 20, minutes: Int = 10) {
        viewModelScope.launch(Dispatchers.IO) {
            val todayEpoch = System.currentTimeMillis() / 86_400_000L
            val existing = dao.getReadingLog(todayEpoch)
            dao.insertReadingLog(
                ReadingLogEntity(
                    dateEpochDay = todayEpoch,
                    pagesRead = ((existing?.pagesRead ?: 0) + pages).coerceAtMost(604),
                    versesRead = ((existing?.versesRead ?: 0) + verses).coerceAtMost(6236),
                    minutesRead = ((existing?.minutesRead ?: 0) + minutes).coerceAtMost(1440),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )

            // Increment active plan progress proportionally
            val activePlan = dao.getReadingPlansOnce().firstOrNull { it.active }
            if (activePlan != null) {
                val delta = when (activePlan.planType) {
                    "JUZ_DAILY" -> 1
                    "CUSTOM_VERSES" -> verses
                    "CUSTOM_MINUTES" -> minutes
                    else -> pages
                }
                dao.insertReadingPlan(
                    activePlan.copy(
                        completedAmount = (activePlan.completedAmount + delta).coerceAtMost(activePlan.totalTarget)
                    )
                )
            }
        }
    }

    fun updateDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsRepo.setReminder(enabled, hour, minute)
            if (enabled) {
                ReminderScheduler.scheduleDailyReminder(app, hour, minute)
            } else {
                ReminderScheduler.cancelDailyReminder(app)
            }
        }
    }

    // --- Readability & Personalization ---
    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setAccentPalette(palette: AccentPalette) {
        viewModelScope.launch { prefsRepo.setAccentPalette(palette) }
    }

    fun setArabicFont(font: QuranArabicFont) {
        viewModelScope.launch { prefsRepo.setArabicFont(font) }
    }

    fun setArabicFontSize(sizeSp: Int) {
        viewModelScope.launch { prefsRepo.setArabicFontSize(sizeSp) }
    }

    fun setTranslationFontSize(sizeSp: Int) {
        viewModelScope.launch { prefsRepo.setTranslationFontSize(sizeSp) }
    }

    fun setUiLanguage(langCode: String) {
        viewModelScope.launch { prefsRepo.setUiLanguage(langCode) }
    }

    // --- Optional Cloud Backup & Restore (Google Sign-In gated) ---
    fun backupToCloud() {
        viewModelScope.launch {
            _cloudSyncState.value = CloudSyncUiState(isBusy = true)
            val result = try {
                container.cloudSyncRepository.backupAllToCloud()
            } catch (err: Exception) {
                Result.failure(err)
            }
            result.fold(
                onSuccess = { summary ->
                    _cloudSyncState.value = CloudSyncUiState(
                        isBusy = false,
                        statusMessage = "Backed up ${summary.bookmarksCount} bookmarks, ${summary.notesCount} notes, ${summary.journalCount} reflections, and ${summary.plansCount} plans.",
                        lastSummary = summary
                    )
                },
                onFailure = { err ->
                    _cloudSyncState.value = CloudSyncUiState(
                        isBusy = false,
                        errorMessage = err.localizedMessage ?: "Cloud backup failed"
                    )
                }
            )
        }
    }

    fun restoreFromCloud() {
        viewModelScope.launch {
            _cloudSyncState.value = CloudSyncUiState(isBusy = true)
            val result = try {
                container.cloudSyncRepository.restoreAllFromCloud()
            } catch (err: Exception) {
                Result.failure(err)
            }
            result.fold(
                onSuccess = { summary ->
                    _cloudSyncState.value = CloudSyncUiState(
                        isBusy = false,
                        statusMessage = "Restored ${summary.bookmarksCount} bookmarks, ${summary.notesCount} notes, ${summary.journalCount} reflections, and ${summary.plansCount} plans.",
                        lastSummary = summary
                    )
                },
                onFailure = { err ->
                    _cloudSyncState.value = CloudSyncUiState(
                        isBusy = false,
                        errorMessage = err.localizedMessage ?: "Cloud restore failed"
                    )
                }
            )
        }
    }

    fun clearCloudSyncMessage() {
        _cloudSyncState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private fun computeReadingStats(
        logs: List<ReadingLogEntity>,
        plans: List<ReadingPlanEntity>
    ): ReadingStats {
        if (logs.isEmpty()) {
            val active = plans.firstOrNull { it.active }
            val pct = if (active != null && active.totalTarget > 0) {
                (active.completedAmount.toFloat() / active.totalTarget.toFloat()).coerceIn(0f, 1f)
            } else 0f
            return ReadingStats(completionPercent = pct)
        }

        val activeDays = logs.filter { it.pagesRead > 0 || it.versesRead > 0 || it.minutesRead > 0 }
            .map { it.dateEpochDay }
            .toSet()

        val sortedDays = activeDays.sorted()
        var longest = 0
        var run = 0
        var prev: Long? = null
        for (day in sortedDays) {
            run = if (prev != null && day == prev + 1L) run + 1 else 1
            if (run > longest) longest = run
            prev = day
        }

        val today = System.currentTimeMillis() / 86_400_000L
        var currentStreak = 0
        var cursor = if (today in activeDays) today else today - 1L
        while (cursor in activeDays) {
            currentStreak++
            cursor--
        }

        val totalPages = logs.sumOf { it.pagesRead }
        val totalVerses = logs.sumOf { it.versesRead }
        val activePlan = plans.firstOrNull { it.active }
        val pct = if (activePlan != null && activePlan.totalTarget > 0) {
            (activePlan.completedAmount.toFloat() / activePlan.totalTarget.toFloat()).coerceIn(0f, 1f)
        } else {
            (totalPages.toFloat() / 604f).coerceIn(0f, 1f)
        }

        return ReadingStats(
            currentStreak = currentStreak,
            longestStreak = longest,
            totalPagesRead = totalPages,
            totalVersesRead = totalVerses,
            completionPercent = pct,
            loggedEpochDays = activeDays
        )
    }
}
