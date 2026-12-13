package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class StudyProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val activeDay: Int = 5,
    val themeMode: String = "light",
    val seeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyDay(
    @DocumentId val id: String = "",
    val dayNumber: Int = 1,
    val phase: Int = 1,
    val slot1Topic: String = "",
    val slot2Topic: String = "",
    val slot1Done: Boolean = false,
    val slot2Done: Boolean = false,
    val slot3Done: Boolean = false,
    val slot4Done: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun completedSlotCount(): Int =
        listOf(slot1Done, slot2Done, slot3Done, slot4Done).count { it }

    fun nextPendingSlotIndex(): Int = when {
        !slot1Done -> 0
        !slot2Done -> 1
        !slot3Done -> 2
        !slot4Done -> 3
        else -> -1
    }

    fun isSlotDone(slotIndex: Int): Boolean = when (slotIndex) {
        0 -> slot1Done
        1 -> slot2Done
        2 -> slot3Done
        3 -> slot4Done
        else -> false
    }
}

@Keep
@IgnoreExtraProperties
data class NoteSection(
    val heading: String = "",
    val summary: String = "",
    val traps: String = ""
)

@Keep
@IgnoreExtraProperties
data class StudyNoteDoc(
    @DocumentId val id: String = "",
    val dayNumber: Int = 5,
    val slotNumber: Int = 1,
    val title: String = "",
    val subtitle: String = "",
    val sections: List<NoteSection> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OmrSummaryDoc(
    @DocumentId val id: String = "",
    val dayNumber: Int = 5,
    val totalScore: Int = 0,
    val coreScore: Int = 0,
    val englishScore: Int = 0,
    val hindiScore: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OmrQuestion(
    val subject: String = "Economics",
    val question: String = "",
    val optionA: String = "",
    val optionB: String = "",
    val optionC: String = "",
    val optionD: String = "",
    val correct: String = "A",
    val explanation: String = "",
    val trapNote: String = ""
) {
    fun optionText(letter: String): String = when (letter) {
        "A" -> optionA
        "B" -> optionB
        "C" -> optionC
        "D" -> optionD
        else -> ""
    }
}

@Keep
@IgnoreExtraProperties
data class OmrBatchDoc(
    @DocumentId val id: String = "",
    val dayNumber: Int = 5,
    val batchNumber: Int = 1,
    val questions: List<OmrQuestion> = emptyList(),
    val userAnswers: List<String> = emptyList(),
    val graded: Boolean = false,
    val score: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Slot4Question(
    val qno: String = "",
    val text: String = ""
)

@Keep
@IgnoreExtraProperties
data class Slot4DrillDoc(
    @DocumentId val id: String = "",
    val dayNumber: Int = 5,
    val questions: List<Slot4Question> = emptyList(),
    val evaluation: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MistakeTrapDoc(
    @DocumentId val id: String = "",
    val subject: String = "Economics",
    val text: String = "",
    val mastered: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoachMessageDoc(
    @DocumentId val id: String = "",
    val role: String = "model",
    val text: String = "",
    val orderIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

object StudyConstants {
    val VALID_SUBJECTS = listOf(
        "Economics",
        "English",
        "Hindi",
        "Accountancy",
        "Business Studies"
    )

    fun normalizeSubject(raw: String): String {
        val trimmed = raw.trim()
        return VALID_SUBJECTS.firstOrNull { it.equals(trimmed, ignoreCase = true) }
            ?: when {
                trimmed.contains("eco", ignoreCase = true) -> "Economics"
                trimmed.contains("eng", ignoreCase = true) -> "English"
                trimmed.contains("hin", ignoreCase = true) -> "Hindi"
                trimmed.contains("acc", ignoreCase = true) -> "Accountancy"
                trimmed.contains("bst", ignoreCase = true) || trimmed.contains("bus", ignoreCase = true) -> "Business Studies"
                else -> "Economics"
            }
    }

    fun dayDocId(dayNumber: Int): String = "day_${dayNumber.toString().padStart(2, '0')}"
    fun noteDocId(dayNumber: Int, slotNumber: Int): String =
        "day_${dayNumber.toString().padStart(2, '0')}_slot_$slotNumber"
    fun omrBatchDocId(dayNumber: Int, batchNumber: Int): String =
        "day_${dayNumber.toString().padStart(2, '0')}_batch_${batchNumber.toString().padStart(2, '0')}"
}
