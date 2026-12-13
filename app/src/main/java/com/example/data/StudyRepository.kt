package com.example.data

import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class StudyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireVerifiedUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.handleObserveError(uid: String, path: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    fun observeProfile(userId: String): Flow<StudyProfile?> = flow {
        val uid = requireVerifiedUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StudyProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .handleObserveError(uid, path)
        )
    }

    fun observeDays(userId: String): Flow<List<StudyDay>> = flow {
        val uid = requireVerifiedUserId(userId)
        val path = "users/$uid/days"
        emitAll(
            userDoc(uid).collection("days")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyDay::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.dayNumber }
                }
                .handleObserveError(uid, path)
        )
    }

    fun observeNotes(userId: String): Flow<List<StudyNoteDoc>> = flow {
        val uid = requireVerifiedUserId(userId)
        val path = "users/$uid/notes"
        emitAll(
            userDoc(uid).collection("notes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyNoteDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleObserveError(uid, path)
        )
    }

    fun observeOmrSummaries(userId: String): Flow<List<OmrSummaryDoc>> = flow {
        val uid = requireVerifiedUserId(userId)
        val path = "users/$uid/omrSummaries"
        emitAll(
            userDoc(uid).collection("omrSummaries")
                .snapshots()
                .map { snap ->
                    snap.toObjects(OmrSummaryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleObserveError(uid, path)
        )
    }

    fun observeOmrBatches(userId: String): Flow<List<OmrBatchDoc>> = flow {
        val uid = requireVerifiedUserId(userId)
        val path = "users/$uid/omrBatches"
        emitAll(
            userDoc(uid).collection("omrBatches")
                .snapshots()
                .map { snap ->
                    snap.toObjects(OmrBatchDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleObserveError(uid, path)
        )
    }

    fun observeSlot4Drills(userId: String): Flow<List<Slot4DrillDoc>> = flow {
        val uid = requireVerifiedUserId(userId)
        val path = "users/$uid/slot4Drills"
        emitAll(
            userDoc(uid).collection("slot4Drills")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Slot4DrillDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleObserveError(uid, path)
        )
    }

    fun observeMistakes(userId: String): Flow<List<MistakeTrapDoc>> = flow {
        val uid = requireVerifiedUserId(userId)
        val path = "users/$uid/mistakes"
        emitAll(
            userDoc(uid).collection("mistakes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MistakeTrapDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleObserveError(uid, path)
        )
    }

    fun observeCoachMessages(userId: String): Flow<List<CoachMessageDoc>> = flow {
        val uid = requireVerifiedUserId(userId)
        val path = "users/$uid/coachMessages"
        emitAll(
            userDoc(uid).collection("coachMessages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CoachMessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.orderIndex }
                }
                .handleObserveError(uid, path)
        )
    }

    suspend fun ensureSeeded(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireVerifiedUserId(userId)
            val profileSnap = userDoc(uid).get().await()
            if (profileSnap.exists() && profileSnap.getBoolean("seeded") == true) {
                return Result.success(Unit)
            }

            val batch = db.batch()
            val now = FieldValue.serverTimestamp()

            // Profile
            batch.set(
                userDoc(uid),
                mapOf(
                    "userId" to uid,
                    "activeDay" to 5,
                    "themeMode" to "light",
                    "seeded" to true,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )

            // 30-Day Curriculum
            SeedCurriculumData.initialDays.forEach { day ->
                val dayRef = userDoc(uid).collection("days").document(StudyConstants.dayDocId(day.dayNumber))
                batch.set(
                    dayRef,
                    mapOf(
                        "dayNumber" to day.dayNumber,
                        "phase" to day.phase,
                        "slot1Topic" to day.slot1Topic,
                        "slot2Topic" to day.slot2Topic,
                        "slot1Done" to day.slot1Done,
                        "slot2Done" to day.slot2Done,
                        "slot3Done" to day.slot3Done,
                        "slot4Done" to day.slot4Done,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }

            // Pre-loaded Day 5 Notes
            SeedCurriculumData.initialNotes.forEach { note ->
                val noteRef = userDoc(uid).collection("notes")
                    .document(StudyConstants.noteDocId(note.dayNumber, note.slotNumber))
                batch.set(
                    noteRef,
                    mapOf(
                        "dayNumber" to note.dayNumber,
                        "slotNumber" to note.slotNumber,
                        "title" to note.title,
                        "subtitle" to note.subtitle,
                        "sections" to note.sections.map {
                            mapOf("heading" to it.heading, "summary" to it.summary, "traps" to it.traps)
                        },
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }

            // Pre-loaded Day 5 OMR Summary
            val summary = SeedCurriculumData.initialDay5OmrSummary
            batch.set(
                userDoc(uid).collection("omrSummaries").document(StudyConstants.dayDocId(summary.dayNumber)),
                mapOf(
                    "dayNumber" to summary.dayNumber,
                    "totalScore" to summary.totalScore,
                    "coreScore" to summary.coreScore,
                    "englishScore" to summary.englishScore,
                    "hindiScore" to summary.hindiScore,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )

            // Pre-loaded Day 5 Slot 4 Drill
            val drill = SeedCurriculumData.initialDay5Slot4Drill
            batch.set(
                userDoc(uid).collection("slot4Drills").document(StudyConstants.dayDocId(drill.dayNumber)),
                mapOf(
                    "dayNumber" to drill.dayNumber,
                    "questions" to drill.questions.map { mapOf("qno" to it.qno, "text" to it.text) },
                    "evaluation" to drill.evaluation,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )

            // Pre-loaded 15 Mistake Bank Traps
            SeedCurriculumData.initialMistakes.forEach { (id, trap) ->
                val trapRef = userDoc(uid).collection("mistakes").document(id)
                batch.set(
                    trapRef,
                    mapOf(
                        "subject" to trap.subject,
                        "text" to trap.text,
                        "mastered" to trap.mastered,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }

            // Welcome Coach Message
            batch.set(
                userDoc(uid).collection("coachMessages").document("msg_welcome"),
                mapOf(
                    "role" to "model",
                    "text" to SeedCurriculumData.WELCOME_COACH_MESSAGE,
                    "orderIndex" to 0,
                    "createdAt" to now
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateActiveDay(userId: String, dayNumber: Int): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireVerifiedUserId(userId)
            val safeDay = dayNumber.coerceIn(1, 30)
            userDoc(uid).update(
                mapOf("activeDay" to safeDay, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateThemeMode(userId: String, themeMode: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireVerifiedUserId(userId)
            val safeMode = if (themeMode == "dark") "dark" else "light"
            userDoc(uid).update(
                mapOf("themeMode" to safeMode, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setSlotCompleted(
        userId: String,
        dayNumber: Int,
        slotIndex: Int,
        completed: Boolean
    ): Result<Unit> {
        val docId = StudyConstants.dayDocId(dayNumber)
        val path = "users/$userId/days/$docId"
        return try {
            val uid = requireVerifiedUserId(userId)
            val fieldName = when (slotIndex) {
                0 -> "slot1Done"
                1 -> "slot2Done"
                2 -> "slot3Done"
                3 -> "slot4Done"
                else -> throw IllegalArgumentException("Invalid slot index $slotIndex")
            }
            userDoc(uid).collection("days").document(docId).update(
                mapOf(fieldName to completed, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStudyNote(userId: String, note: StudyNoteDoc): Result<Unit> {
        val docId = StudyConstants.noteDocId(note.dayNumber, note.slotNumber)
        val path = "users/$userId/notes/$docId"
        return try {
            val uid = requireVerifiedUserId(userId)
            val ref = userDoc(uid).collection("notes").document(docId)
            val existing = ref.get().await()
            val sectionsMap = note.sections.take(12).map {
                mapOf("heading" to it.heading, "summary" to it.summary, "traps" to it.traps)
            }
            val safeTitle = note.title.trim().take(300).ifBlank { "Day ${note.dayNumber} — Slot ${note.slotNumber}" }
            val safeSubtitle = note.subtitle.trim().take(500)
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "title" to safeTitle,
                        "subtitle" to safeSubtitle,
                        "sections" to sectionsMap,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val now = FieldValue.serverTimestamp()
                ref.set(
                    mapOf(
                        "dayNumber" to note.dayNumber.coerceIn(1, 30),
                        "slotNumber" to note.slotNumber.coerceIn(1, 2),
                        "title" to safeTitle,
                        "subtitle" to safeSubtitle,
                        "sections" to sectionsMap,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveOmrBatch(
        userId: String,
        dayNumber: Int,
        batchNumber: Int,
        questions: List<OmrQuestion>,
        userAnswers: List<String>,
        graded: Boolean,
        score: Int
    ): Result<Unit> {
        val docId = StudyConstants.omrBatchDocId(dayNumber, batchNumber)
        val path = "users/$userId/omrBatches/$docId"
        return try {
            val uid = requireVerifiedUserId(userId)
            val ref = userDoc(uid).collection("omrBatches").document(docId)
            val existing = ref.get().await()
            val qMaps = questions.take(15).map { q ->
                mapOf(
                    "subject" to StudyConstants.normalizeSubject(q.subject),
                    "question" to q.question,
                    "optionA" to q.optionA,
                    "optionB" to q.optionB,
                    "optionC" to q.optionC,
                    "optionD" to q.optionD,
                    "correct" to q.correct,
                    "explanation" to q.explanation,
                    "trapNote" to q.trapNote
                )
            }
            val safeAnswers = userAnswers.take(15).map { it.uppercase().take(1) }
            val safeScore = score.coerceIn(0, 15)
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "questions" to qMaps,
                        "userAnswers" to safeAnswers,
                        "graded" to graded,
                        "score" to safeScore,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val now = FieldValue.serverTimestamp()
                ref.set(
                    mapOf(
                        "dayNumber" to dayNumber.coerceIn(1, 30),
                        "batchNumber" to batchNumber.coerceIn(1, 10),
                        "questions" to qMaps,
                        "userAnswers" to safeAnswers,
                        "graded" to graded,
                        "score" to safeScore,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSlot4Drill(
        userId: String,
        dayNumber: Int,
        questions: List<Slot4Question>,
        evaluation: String
    ): Result<Unit> {
        val docId = StudyConstants.dayDocId(dayNumber)
        val path = "users/$userId/slot4Drills/$docId"
        return try {
            val uid = requireVerifiedUserId(userId)
            val ref = userDoc(uid).collection("slot4Drills").document(docId)
            val existing = ref.get().await()
            val qMaps = questions.take(15).map { mapOf("qno" to it.qno, "text" to it.text) }
            val safeEval = evaluation.take(25000)
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "questions" to qMaps,
                        "evaluation" to safeEval,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val now = FieldValue.serverTimestamp()
                ref.set(
                    mapOf(
                        "dayNumber" to dayNumber.coerceIn(1, 30),
                        "questions" to qMaps,
                        "evaluation" to safeEval,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addMistakeTrap(userId: String, subject: String, text: String): Result<Unit> {
        val trimmed = text.trim().take(1000)
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Trap text cannot be blank."))
        val docId = "m_${System.currentTimeMillis()}_${(100..999).random()}"
        val path = "users/$userId/mistakes/$docId"
        return try {
            val uid = requireVerifiedUserId(userId)
            val now = FieldValue.serverTimestamp()
            userDoc(uid).collection("mistakes").document(docId).set(
                mapOf(
                    "subject" to StudyConstants.normalizeSubject(subject),
                    "text" to trimmed,
                    "mastered" to false,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMistakeMastered(userId: String, mistakeId: String, mastered: Boolean): Result<Unit> {
        val path = "users/$userId/mistakes/$mistakeId"
        return try {
            val uid = requireVerifiedUserId(userId)
            require(mistakeId.isNotBlank())
            userDoc(uid).collection("mistakes").document(mistakeId).update(
                mapOf("mastered" to mastered, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMistake(userId: String, mistakeId: String): Result<Unit> {
        val path = "users/$userId/mistakes/$mistakeId"
        return try {
            val uid = requireVerifiedUserId(userId)
            require(mistakeId.isNotBlank())
            userDoc(uid).collection("mistakes").document(mistakeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addCoachMessage(
        userId: String,
        role: String,
        text: String,
        orderIndex: Int
    ): Result<Unit> {
        val safeText = text.trim().take(12000)
        if (safeText.isEmpty()) return Result.success(Unit)
        val docId = "msg_${System.currentTimeMillis()}_${(100..999).random()}"
        val path = "users/$userId/coachMessages/$docId"
        return try {
            val uid = requireVerifiedUserId(userId)
            val safeRole = if (role == "user") "user" else "model"
            userDoc(uid).collection("coachMessages").document(docId).set(
                mapOf(
                    "role" to safeRole,
                    "text" to safeText,
                    "orderIndex" to orderIndex.coerceIn(0, 1_000_000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearCoachChat(userId: String, existingIds: List<String>): Result<Unit> {
        val path = "users/$userId/coachMessages"
        return try {
            val uid = requireVerifiedUserId(userId)
            val batch = db.batch()
            existingIds.forEach { id ->
                if (id.isNotBlank()) {
                    batch.delete(userDoc(uid).collection("coachMessages").document(id))
                }
            }
            batch.set(
                userDoc(uid).collection("coachMessages").document("msg_welcome_${System.currentTimeMillis()}"),
                mapOf(
                    "role" to "model",
                    "text" to "Chat cleared! Ask me any BSEB Class 12 Commerce doubt whenever you are ready.",
                    "orderIndex" to 0,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun buildBackupJson(
        profile: StudyProfile?,
        days: List<StudyDay>,
        notes: List<StudyNoteDoc>,
        mistakes: List<MistakeTrapDoc>
    ): String {
        val root = JSONObject()
        root.put("theme", profile?.themeMode ?: "light")
        root.put("activeDay", profile?.activeDay ?: 5)

        val currArr = JSONArray()
        days.sortedBy { it.dayNumber }.forEach { d ->
            currArr.put(JSONObject().apply {
                put("day", d.dayNumber)
                put("phase", d.phase)
                put("slot1", d.slot1Topic)
                put("slot2", d.slot2Topic)
                put("slots", JSONArray(listOf(d.slot1Done, d.slot2Done, d.slot3Done, d.slot4Done)))
            })
        }
        root.put("curriculum", currArr)

        val notesObj = JSONObject()
        notes.forEach { n ->
            val key = "${n.dayNumber}-${n.slotNumber}"
            notesObj.put(key, JSONObject().apply {
                put("title", n.title)
                put("subtitle", n.subtitle)
                put("sections", JSONArray().apply {
                    n.sections.forEach { s ->
                        put(JSONObject().apply {
                            put("heading", s.heading)
                            put("summary", s.summary)
                            put("traps", s.traps)
                        })
                    }
                })
            })
        }
        root.put("notes", notesObj)

        val mistakesArr = JSONArray()
        mistakes.forEach { m ->
            mistakesArr.put(JSONObject().apply {
                put("id", m.id.ifBlank { "m_${System.currentTimeMillis()}" })
                put("subject", m.subject)
                put("text", m.text)
                put("mastered", m.mastered)
            })
        }
        root.put("mistakes", mistakesArr)
        return root.toString(2)
    }

    suspend fun importBackupJson(userId: String, jsonText: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireVerifiedUserId(userId)
            val root = JSONObject(jsonText)
            if (!root.has("curriculum")) {
                return Result.failure(IllegalArgumentException("Invalid backup file: missing curriculum."))
            }

            val batch = db.batch()
            val now = FieldValue.serverTimestamp()
            val activeDay = root.optInt("activeDay", 5).coerceIn(1, 30)
            val theme = if (root.optString("theme", "light") == "dark") "dark" else "light"

            batch.update(
                userDoc(uid),
                mapOf("activeDay" to activeDay, "themeMode" to theme, "updatedAt" to now)
            )

            val currArr = root.getJSONArray("curriculum")
            for (i in 0 until currArr.length()) {
                val obj = currArr.getJSONObject(i)
                val dayNum = obj.optInt("day", i + 1).coerceIn(1, 30)
                val slotsArr = obj.optJSONArray("slots")
                val s1 = slotsArr?.optBoolean(0, false) ?: false
                val s2 = slotsArr?.optBoolean(1, false) ?: false
                val s3 = slotsArr?.optBoolean(2, false) ?: false
                val s4 = slotsArr?.optBoolean(3, false) ?: false
                val ref = userDoc(uid).collection("days").document(StudyConstants.dayDocId(dayNum))
                batch.update(
                    ref,
                    mapOf(
                        "slot1Done" to s1,
                        "slot2Done" to s2,
                        "slot3Done" to s3,
                        "slot4Done" to s4,
                        "updatedAt" to now
                    )
                )
            }

            val mistakesArr = root.optJSONArray("mistakes")
            if (mistakesArr != null) {
                for (i in 0 until minOf(mistakesArr.length(), 100)) {
                    val m = mistakesArr.getJSONObject(i)
                    val safeId = m.optString("id", "imp_${System.currentTimeMillis()}_$i")
                        .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                        .take(100)
                        .ifBlank { "imp_$i" }
                    val text = m.optString("text", "").trim().take(1000)
                    if (text.isNotEmpty()) {
                        val ref = userDoc(uid).collection("mistakes").document(safeId)
                        val exists = ref.get().await().exists()
                        val subject = StudyConstants.normalizeSubject(m.optString("subject", "Economics"))
                        val mastered = m.optBoolean("mastered", false)
                        if (exists) {
                            batch.update(
                                ref,
                                mapOf(
                                    "subject" to subject,
                                    "text" to text,
                                    "mastered" to mastered,
                                    "updatedAt" to now
                                )
                            )
                        } else {
                            batch.set(
                                ref,
                                mapOf(
                                    "subject" to subject,
                                    "text" to text,
                                    "mastered" to mastered,
                                    "createdAt" to now,
                                    "updatedAt" to now
                                )
                            )
                        }
                    }
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
