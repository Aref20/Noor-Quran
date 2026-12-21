package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.data.local.AccentPalette
import com.example.data.local.AppThemeMode
import com.example.data.local.BookmarkCollectionEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.QuranArabicFont
import com.example.data.local.QuranDao
import com.example.data.local.ReadingLogEntity
import com.example.data.local.ReadingPlanEntity
import com.example.data.local.UserPreferences
import com.example.data.local.VerseNoteEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class SyncSummary(
    val collectionsCount: Int,
    val bookmarksCount: Int,
    val notesCount: Int,
    val journalCount: Int,
    val plansCount: Int,
    val logsCount: Int
)

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val dao: QuranDao,
    private val preferencesRepository: PreferencesRepository,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(
        context: Context,
        dao: QuranDao,
        preferencesRepository: PreferencesRepository
    ) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        dao = dao,
        preferencesRepository = preferencesRepository
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing cloud backup."
        }
        return uid
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        return cleaned.ifBlank { "doc_default" }
    }

    private suspend fun upsertPreservingCreatedAt(
        docRef: DocumentReference,
        createPayload: Map<String, Any>,
        updatePayload: Map<String, Any>
    ) {
        val existing = docRef.get().await()
        if (existing.exists()) {
            docRef.update(updatePayload).await()
        } else {
            docRef.set(createPayload).await()
        }
    }

    /**
     * Backs up local Room records and DataStore preferences into /users/{uid}/...
     * Requires an authenticated Google user; never runs when signed out.
     */
    suspend fun backupAllToCloud(): Result<SyncSummary> {
        var currentPath = "users"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            currentPath = userDoc.path

            val prefs = preferencesRepository.getSnapshot()
            val displayName = auth.currentUser?.displayName?.take(100)
            val profileMutable = buildMap<String, Any> {
                if (!displayName.isNullOrBlank()) put("displayName", displayName)
                put("lastSurah", prefs.lastSurah.coerceIn(1, 114))
                put("lastAyah", prefs.lastAyah.coerceIn(1, 286))
                put("lastPage", prefs.lastPage.coerceIn(1, 604))
                put("themeMode", prefs.themeMode.name)
                put("accentPalette", prefs.accentPalette.name)
                put("arabicFont", prefs.arabicFont.name)
                put("arabicFontSize", prefs.arabicFontSizeSp.coerceIn(18, 48))
                put("translationFontSize", prefs.translationFontSizeSp.coerceIn(12, 28))
                put("uiLanguage", if (prefs.uiLanguage == "en") "en" else "ar")
                put("selectedReciterId", prefs.selectedReciterId.take(64).ifBlank { "Alafasy_128kbps" })
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val profileCreate = profileMutable + mapOf(
                "userId" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            upsertPreservingCreatedAt(userDoc, profileCreate, profileMutable)

            // 1. Collections
            val collections = dao.getCollectionsOnce()
            for (col in collections) {
                val docId = sanitizeDocId(col.id)
                val ref = userDoc.collection("collections").document(docId)
                currentPath = ref.path
                val safeName = col.name.trim().take(60).ifBlank { "Collection" }
                val safeColor = col.colorHex.trim().take(16).ifBlank { "#144D3D" }
                val updateMap = mapOf(
                    "name" to safeName,
                    "colorHex" to safeColor,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val createMap = updateMap + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                upsertPreservingCreatedAt(ref, createMap, updateMap)
            }

            // 2. Bookmarks
            val bookmarks = dao.getBookmarksOnce()
            for (bm in bookmarks) {
                val docId = sanitizeDocId(bm.id)
                val ref = userDoc.collection("bookmarks").document(docId)
                currentPath = ref.path
                val safeColId = sanitizeDocId(bm.collectionId)
                val updateMap = mapOf(
                    "collectionId" to safeColId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val createMap = mapOf(
                    "userId" to uid,
                    "surahNumber" to bm.surahNumber.coerceIn(1, 114),
                    "ayahNumber" to bm.ayahNumber.coerceIn(1, 286),
                    "globalNumber" to bm.globalNumber.coerceIn(1, 6236),
                    "collectionId" to safeColId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                upsertPreservingCreatedAt(ref, createMap, updateMap)
            }

            // 3. Verse Notes
            val notes = dao.getNotesOnce()
            for (note in notes) {
                val content = note.content.trim().take(5000)
                if (content.isBlank()) continue
                val docId = sanitizeDocId(note.id)
                val ref = userDoc.collection("notes").document(docId)
                currentPath = ref.path
                val updateMap = mapOf(
                    "content" to content,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val createMap = mapOf(
                    "userId" to uid,
                    "surahNumber" to note.surahNumber.coerceIn(1, 114),
                    "ayahNumber" to note.ayahNumber.coerceIn(1, 286),
                    "globalNumber" to note.globalNumber.coerceIn(1, 6236),
                    "content" to content,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                upsertPreservingCreatedAt(ref, createMap, updateMap)
            }

            // 4. Journal Entries
            val journals = dao.getJournalEntriesOnce()
            for (entry in journals) {
                val safeTitle = entry.title.trim().take(120).ifBlank { "Reflection" }
                val safeBody = entry.body.trim().take(10000)
                if (safeBody.isBlank()) continue
                val docId = sanitizeDocId(entry.id)
                val ref = userDoc.collection("journal").document(docId)
                currentPath = ref.path
                val updateMap = mapOf(
                    "title" to safeTitle,
                    "body" to safeBody,
                    "moodTag" to entry.moodTag.trim().take(40),
                    "dateEpochDay" to entry.dateEpochDay.coerceAtLeast(0L),
                    "linkedSurah" to entry.linkedSurah.coerceIn(0, 114),
                    "linkedAyah" to entry.linkedAyah.coerceIn(0, 286),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val createMap = updateMap + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                upsertPreservingCreatedAt(ref, createMap, updateMap)
            }

            // 5. Reading Plans
            val plans = dao.getReadingPlansOnce()
            val validPlanTypes = setOf("KHATM_30", "JUZ_DAILY", "RAMADAN", "CUSTOM_PAGES", "CUSTOM_VERSES", "CUSTOM_MINUTES")
            for (plan in plans) {
                val docId = sanitizeDocId(plan.id)
                val ref = userDoc.collection("plans").document(docId)
                currentPath = ref.path
                val safeType = if (plan.planType in validPlanTypes) plan.planType else "CUSTOM_PAGES"
                val updateMap = mapOf(
                    "title" to plan.title.trim().take(100).ifBlank { "Reading Plan" },
                    "dailyTarget" to plan.dailyTarget.coerceIn(1, 6236),
                    "totalTarget" to plan.totalTarget.coerceIn(1, 6236),
                    "completedAmount" to plan.completedAmount.coerceIn(0, 6236),
                    "active" to plan.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val createMap = updateMap + mapOf(
                    "userId" to uid,
                    "planType" to safeType,
                    "startEpochDay" to plan.startEpochDay.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                upsertPreservingCreatedAt(ref, createMap, updateMap)
            }

            // 6. Reading Logs
            val logs = dao.getReadingLogsOnce()
            for (log in logs) {
                val docId = sanitizeDocId("log_${log.dateEpochDay}")
                val ref = userDoc.collection("readingLogs").document(docId)
                currentPath = ref.path
                val updateMap = mapOf(
                    "pagesRead" to log.pagesRead.coerceIn(0, 604),
                    "versesRead" to log.versesRead.coerceIn(0, 6236),
                    "minutesRead" to log.minutesRead.coerceIn(0, 1440),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val createMap = updateMap + mapOf(
                    "userId" to uid,
                    "dateEpochDay" to log.dateEpochDay.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                upsertPreservingCreatedAt(ref, createMap, updateMap)
            }

            Result.success(
                SyncSummary(
                    collectionsCount = collections.size,
                    bookmarksCount = bookmarks.size,
                    notesCount = notes.size,
                    journalCount = journals.size,
                    plansCount = plans.size,
                    logsCount = logs.size
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    /**
     * Restores backed-up preferences, collections, bookmarks, notes, journal entries, plans, and logs
     * from Firestore into the local offline Room database and DataStore.
     */
    suspend fun restoreAllFromCloud(): Result<SyncSummary> {
        var currentPath = "users"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            currentPath = userDoc.path

            val profileSnap = userDoc.get().await()
            if (profileSnap.exists()) {
                val profile = profileSnap.toObject(
                    CloudUserSyncProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (profile != null) {
                    val existingPrefs = preferencesRepository.getSnapshot()
                    preferencesRepository.applyRestoredPreferences(
                        existingPrefs.copy(
                            lastSurah = profile.lastSurah.toInt().coerceIn(1, 114),
                            lastAyah = profile.lastAyah.toInt().coerceIn(1, 286),
                            lastPage = profile.lastPage.toInt().coerceIn(1, 604),
                            themeMode = AppThemeMode.entries.firstOrNull { it.name == profile.themeMode } ?: existingPrefs.themeMode,
                            accentPalette = AccentPalette.entries.firstOrNull { it.name == profile.accentPalette } ?: existingPrefs.accentPalette,
                            arabicFont = QuranArabicFont.entries.firstOrNull { it.name == profile.arabicFont } ?: existingPrefs.arabicFont,
                            arabicFontSizeSp = profile.arabicFontSize.toInt().coerceIn(18, 48),
                            translationFontSizeSp = profile.translationFontSize.toInt().coerceIn(12, 28),
                            uiLanguage = if (profile.uiLanguage == "en") "en" else "ar",
                            selectedReciterId = profile.selectedReciterId.ifBlank { existingPrefs.selectedReciterId }
                        )
                    )
                }
            }

            currentPath = "users/$uid/collections"
            val cloudCollections = userDoc.collection("collections").get().await()
                .toObjects(CloudBookmarkCollection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (cloudCollections.isNotEmpty()) {
                dao.insertCollections(
                    cloudCollections.map { c ->
                        BookmarkCollectionEntity(
                            id = c.id,
                            name = c.name,
                            colorHex = c.colorHex,
                            createdAtMillis = c.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                )
            }

            currentPath = "users/$uid/bookmarks"
            val cloudBookmarks = userDoc.collection("bookmarks").get().await()
                .toObjects(CloudBookmark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (cloudBookmarks.isNotEmpty()) {
                dao.insertBookmarks(
                    cloudBookmarks.map { b ->
                        BookmarkEntity(
                            id = b.id,
                            surahNumber = b.surahNumber.toInt(),
                            ayahNumber = b.ayahNumber.toInt(),
                            globalNumber = b.globalNumber.toInt(),
                            collectionId = b.collectionId,
                            createdAtMillis = b.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                )
            }

            currentPath = "users/$uid/notes"
            val cloudNotes = userDoc.collection("notes").get().await()
                .toObjects(CloudVerseNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (cloudNotes.isNotEmpty()) {
                dao.insertNotes(
                    cloudNotes.map { n ->
                        VerseNoteEntity(
                            id = n.id,
                            surahNumber = n.surahNumber.toInt(),
                            ayahNumber = n.ayahNumber.toInt(),
                            globalNumber = n.globalNumber.toInt(),
                            content = n.content,
                            createdAtMillis = n.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            updatedAtMillis = n.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                )
            }

            currentPath = "users/$uid/journal"
            val cloudJournal = userDoc.collection("journal").get().await()
                .toObjects(CloudJournalEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (cloudJournal.isNotEmpty()) {
                dao.insertJournalEntries(
                    cloudJournal.map { j ->
                        JournalEntryEntity(
                            id = j.id,
                            title = j.title,
                            body = j.body,
                            moodTag = j.moodTag,
                            dateEpochDay = j.dateEpochDay,
                            linkedSurah = j.linkedSurah.toInt(),
                            linkedAyah = j.linkedAyah.toInt(),
                            createdAtMillis = j.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            updatedAtMillis = j.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                )
            }

            currentPath = "users/$uid/plans"
            val cloudPlans = userDoc.collection("plans").get().await()
                .toObjects(CloudReadingPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (cloudPlans.isNotEmpty()) {
                dao.insertReadingPlans(
                    cloudPlans.map { p ->
                        ReadingPlanEntity(
                            id = p.id,
                            title = p.title,
                            planType = p.planType,
                            dailyTarget = p.dailyTarget.toInt(),
                            totalTarget = p.totalTarget.toInt(),
                            completedAmount = p.completedAmount.toInt(),
                            active = p.active,
                            startEpochDay = p.startEpochDay,
                            createdAtMillis = p.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                )
            }

            currentPath = "users/$uid/readingLogs"
            val cloudLogs = userDoc.collection("readingLogs").get().await()
                .toObjects(CloudReadingLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (cloudLogs.isNotEmpty()) {
                dao.insertReadingLogs(
                    cloudLogs.map { l ->
                        ReadingLogEntity(
                            dateEpochDay = l.dateEpochDay,
                            pagesRead = l.pagesRead.toInt(),
                            versesRead = l.versesRead.toInt(),
                            minutesRead = l.minutesRead.toInt(),
                            updatedAtMillis = l.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                )
            }

            Result.success(
                SyncSummary(
                    collectionsCount = cloudCollections.size,
                    bookmarksCount = cloudBookmarks.size,
                    notesCount = cloudNotes.size,
                    journalCount = cloudJournal.size,
                    plansCount = cloudPlans.size,
                    logsCount = cloudLogs.size
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, currentPath)
            Result.failure(e)
        }
    }
}
