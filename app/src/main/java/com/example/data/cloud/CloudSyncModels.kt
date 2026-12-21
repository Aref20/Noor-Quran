package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudUserSyncProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String? = null,
    val lastSurah: Long = 1L,
    val lastAyah: Long = 1L,
    val lastPage: Long = 1L,
    val themeMode: String = "SYSTEM",
    val accentPalette: String = "EMERALD",
    val arabicFont: String = "AMIRI_QURAN",
    val arabicFontSize: Long = 28L,
    val translationFontSize: Long = 15L,
    val uiLanguage: String = "ar",
    val selectedReciterId: String = "Alafasy_128kbps",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudBookmarkCollection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorHex: String = "#144D3D",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudBookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val surahNumber: Long = 1L,
    val ayahNumber: Long = 1L,
    val globalNumber: Long = 1L,
    val collectionId: String = "col_favorites",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudVerseNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val surahNumber: Long = 1L,
    val ayahNumber: Long = 1L,
    val globalNumber: Long = 1L,
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudJournalEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val moodTag: String = "",
    val dateEpochDay: Long = 0L,
    val linkedSurah: Long = 0L,
    val linkedAyah: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudReadingPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val planType: String = "KHATM_30",
    val dailyTarget: Long = 20L,
    val totalTarget: Long = 604L,
    val completedAmount: Long = 0L,
    val active: Boolean = true,
    val startEpochDay: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudReadingLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateEpochDay: Long = 0L,
    val pagesRead: Long = 0L,
    val versesRead: Long = 0L,
    val minutesRead: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
