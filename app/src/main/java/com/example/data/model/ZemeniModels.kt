package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(
    val shortBadge: String,
    val nativeLabel: String,
    val speechLocaleTag: String,
    val aiLanguageName: String,
) {
    AMHARIC("አማ", "አማርኛ (Amharic)", "am-ET", "Amharic (አማርኛ)"),
    ENGLISH("EN", "English", "en-US", "English");

    companion object {
        fun fromRaw(raw: String?): AppLanguage =
            entries.firstOrNull { it.name == raw } ?: AMHARIC
    }
}

enum class ZemeniModelOption(
    val modelId: String,
    val labelKey: String,
) {
    HYDROGEN("gemini-4-hydrogen", "hydrogen"),
    FLASH_LITE("gemini-3.5-flash-lite", "flash_lite"),
    FLASH("gemini-3.8-flash", "flash");

    companion object {
        fun fromModelId(raw: String?): ZemeniModelOption =
            entries.firstOrNull { it.modelId == raw } ?: HYDROGEN
    }
}

enum class DraftType {
    RULING,
    JUDGMENT;

    companion object {
        fun fromRaw(raw: String?): DraftType =
            entries.firstOrNull { it.name == raw } ?: RULING
    }
}

enum class DraftGrade {
    NONE,
    BAD,
    GOOD,
    EXCELLENT;

    companion object {
        fun fromRaw(raw: String?): DraftGrade =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class MessageRole {
    USER,
    BOT;

    companion object {
        fun fromRaw(raw: String?): MessageRole =
            entries.firstOrNull { it.name == raw } ?: BOT
    }
}

@Keep
@IgnoreExtraProperties
data class UserSettingsDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courtName: String = "",
    val preferredLanguage: String = AppLanguage.AMHARIC.name,
    val preferredModel: String = ZemeniModelOption.HYDROGEN.modelId,
    val styleGuide: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun languageEnum(): AppLanguage = AppLanguage.fromRaw(preferredLanguage)
    fun modelEnum(): ZemeniModelOption = ZemeniModelOption.fromModelId(preferredModel)
}

@Keep
@IgnoreExtraProperties
data class StyleDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val content: String = "",
    val caseType: String = "General",
    val styleReference: Boolean = true,
    val sourceKind: String = "UPLOAD",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LegalCase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "",
    val summary: String = "",
    val draft: String = "",
    val draftType: String = DraftType.RULING.name,
    val draftGrade: String = DraftGrade.NONE.name,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun draftTypeEnum(): DraftType = DraftType.fromRaw(draftType)
    fun draftGradeEnum(): DraftGrade = DraftGrade.fromRaw(draftGrade)
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = MessageRole.BOT.name,
    val text: String = "",
    val attachmentCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun roleEnum(): MessageRole = MessageRole.fromRaw(role)
}
