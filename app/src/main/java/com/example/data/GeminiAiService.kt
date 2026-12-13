package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class GeminiAiService {

    // --- 1. Notes Structured JSON Schema & Lazy Models ---
    private val notesSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Title of the study notes"),
            "subtitle" to Schema.string(description = "Subtitle summarizing topics covered"),
            "sections" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "heading" to Schema.string(description = "Clear section heading"),
                        "summary" to Schema.string(description = "Exhaustive long-form conceptual summary, story plot, formulas, and examples"),
                        "traps" to Schema.string(description = "Bullet points using • of most repeated BSEB exam facts, dates, authors, rules, and traps")
                    )
                ),
                description = "Four detailed study sections"
            )
        )
    )

    private fun notesConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = notesSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryNotesModel by lazy {
        Firebase.ai.generativeModel(modelName = PRIMARY_MODEL, generationConfig = notesConfig(ThinkingLevel.LOW))
    }

    private val fallbackNotesModel by lazy {
        Firebase.ai.generativeModel(modelName = FALLBACK_MODEL, generationConfig = notesConfig(ThinkingLevel.MINIMAL))
    }

    // --- 2. OMR 10-MCQ Structured JSON Schema & Lazy Models ---
    private val omrBatchSchema = Schema.array(
        items = Schema.obj(
            properties = mapOf(
                "subject" to Schema.enumeration(
                    values = StudyConstants.VALID_SUBJECTS,
                    description = "Subject name"
                ),
                "question" to Schema.string(description = "BSEB exam MCQ prompt"),
                "optionA" to Schema.string(description = "Option A text"),
                "optionB" to Schema.string(description = "Option B text"),
                "optionC" to Schema.string(description = "Option C text"),
                "optionD" to Schema.string(description = "Option D text"),
                "correct" to Schema.enumeration(values = listOf("A", "B", "C", "D"), description = "Correct option letter"),
                "explanation" to Schema.string(description = "Concise 1-line explanation"),
                "trapNote" to Schema.string(description = "Concise 1-line exam trap note for Mistake Bank")
            )
        ),
        description = "Exactly 10 BSEB OMR multiple choice questions"
    )

    private fun omrConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = omrBatchSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryOmrModel by lazy {
        Firebase.ai.generativeModel(modelName = PRIMARY_MODEL, generationConfig = omrConfig(ThinkingLevel.LOW))
    }

    private val fallbackOmrModel by lazy {
        Firebase.ai.generativeModel(modelName = FALLBACK_MODEL, generationConfig = omrConfig(ThinkingLevel.MINIMAL))
    }

    // --- 3. Slot 4 Drill Structured JSON Schema & Lazy Models ---
    private val slot4DrillSchema = Schema.array(
        items = Schema.obj(
            properties = mapOf(
                "qno" to Schema.string(description = "Question label with marks and subject, e.g., Q1 (2 Marks — Economics)"),
                "text" to Schema.string(description = "Full BSEB Section-B question text")
            )
        ),
        description = "6 BSEB Section-B subjective questions"
    )

    private fun slot4DrillConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = slot4DrillSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryDrillModel by lazy {
        Firebase.ai.generativeModel(modelName = PRIMARY_MODEL, generationConfig = slot4DrillConfig(ThinkingLevel.LOW))
    }

    private val fallbackDrillModel by lazy {
        Firebase.ai.generativeModel(modelName = FALLBACK_MODEL, generationConfig = slot4DrillConfig(ThinkingLevel.MINIMAL))
    }

    // --- 4. Multimodal Grader Lazy Models ---
    private fun generalConfig(level: ThinkingLevel) = generationConfig {
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryGraderModel by lazy {
        Firebase.ai.generativeModel(modelName = PRIMARY_MODEL, generationConfig = generalConfig(ThinkingLevel.LOW))
    }

    private val fallbackGraderModel by lazy {
        Firebase.ai.generativeModel(modelName = FALLBACK_MODEL, generationConfig = generalConfig(ThinkingLevel.MINIMAL))
    }

    // --- 5. AI Study Coach Chat Lazy Models ---
    private val coachSystemInstruction = content {
        text(
            "You are an expert Bihar Board (BSEB) Class 12 Commerce AI Study Coach for Accountancy, " +
                "Economics, Business Studies, English, and Hindi. Give concise, high-yield answers, " +
                "mnemonics, journal entries, and exam tips. Use crisp Devanagari script for Hindi questions."
        )
    }

    private val primaryCoachModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generalConfig(ThinkingLevel.LOW),
            systemInstruction = coachSystemInstruction
        )
    }

    private val fallbackCoachModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generalConfig(ThinkingLevel.MINIMAL),
            systemInstruction = coachSystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateStudyNotes(dayNumber: Int, slotNumber: Int, topic: String): StudyNoteDoc {
        val prompt = """
            You are a top Bihar Board (BSEB) Class 12 Commerce tutor. Generate exhaustive, beginner-friendly, long-form descriptive study notes for Day $dayNumber, Slot $slotNumber: "$topic".
            Assume the student has NEVER read the textbook before. Explain every concept, story plot, formula, or grammar rule deeply in clear paragraphs. For Hindi topics, write in crisp Devanagari Hindi.
            Return 4 detailed sections where each section has:
            1. "heading": Clear section title
            2. "summary": Exhaustive long-form conceptual explanation, full story summary, formulas, and solved examples
            3. "traps": Bullet points (using •) of the MOST REPEATED Bihar Board (BSEB) OMR exam facts, dates, authors, golden rules, exceptions, and common traps.
        """.trimIndent()

        val jsonString = runWithFallback(primaryNotesModel, fallbackNotesModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) throw IllegalStateException("AI returned an empty notes response.")
        val json = JSONObject(jsonString)
        val sectionsJson = json.getJSONArray("sections")
        val sections = (0 until sectionsJson.length()).map { idx ->
            val obj = sectionsJson.getJSONObject(idx)
            NoteSection(
                heading = obj.optString("heading", "Section ${idx + 1}"),
                summary = obj.optString("summary", ""),
                traps = obj.optString("traps", "")
            )
        }

        return StudyNoteDoc(
            dayNumber = dayNumber,
            slotNumber = slotNumber,
            title = json.optString("title", "Day ${dayNumber.toString().padStart(2, '0')} — Slot $slotNumber").take(300),
            subtitle = json.optString("subtitle", topic).take(500),
            sections = sections.take(12)
        )
    }

    suspend fun generateOmrBatch(day: StudyDay, batchNumber: Int): List<OmrQuestion> {
        val coreSubject = StudyConstants.normalizeSubject(day.slot1Topic.substringBefore(":"))
        val prompt = """
            Generate exactly 10 high-yield Bihar Board (BSEB) Class 12 OMR MCQs for Day ${day.dayNumber}, Batch $batchNumber.
            Topics:
            - First 4 questions (subject: "$coreSubject"): based on "${day.slot1Topic}"
            - Next 4 questions (subject: "English"): based on the English part of "${day.slot2Topic}"
            - Last 2 questions (subject: "Hindi", written in crisp Devanagari Hindi): based on the Hindi part of "${day.slot2Topic}"
            Make them authentic BSEB exam-level questions with clear optionA, optionB, optionC, optionD, 1-line explanations, and a concise 1-line trapNote for the Mistake Bank.
        """.trimIndent()

        val jsonString = runWithFallback(primaryOmrModel, fallbackOmrModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) throw IllegalStateException("AI returned an empty OMR batch.")
        val array = JSONArray(jsonString)
        return (0 until array.length()).map { idx ->
            val obj = array.getJSONObject(idx)
            val correctRaw = obj.optString("correct", "A").trim().uppercase()
            val validCorrect = if (correctRaw in listOf("A", "B", "C", "D")) correctRaw else "A"
            OmrQuestion(
                subject = StudyConstants.normalizeSubject(obj.optString("subject", coreSubject)),
                question = obj.optString("question", ""),
                optionA = obj.optString("optionA", ""),
                optionB = obj.optString("optionB", ""),
                optionC = obj.optString("optionC", ""),
                optionD = obj.optString("optionD", ""),
                correct = validCorrect,
                explanation = obj.optString("explanation", ""),
                trapNote = obj.optString("trapNote", "")
            )
        }.take(10)
    }

    suspend fun generateCustomSlot4Drill(
        day: StudyDay,
        unmasteredMistakes: List<MistakeTrapDoc>
    ): List<Slot4Question> {
        val trapsBlock = unmasteredMistakes.take(8)
            .joinToString("\n") { "[${it.subject}] ${it.text}" }
            .ifBlank { "None" }

        val prompt = """
            Create a 6-question BSEB Class 12 Section-B Subjective & Error-Fix Drill for Day ${day.dayNumber}:
            Slot 1 Topic: ${day.slot1Topic}
            Slot 2 Topic: ${day.slot2Topic}
            Student's current unmastered Mistake Bank traps to specifically target:
            $trapsBlock
            Include 2-mark short answers, one 5-mark numerical/long question, English questions, and Hindi questions (in crisp Devanagari).
        """.trimIndent()

        val jsonString = runWithFallback(primaryDrillModel, fallbackDrillModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) throw IllegalStateException("AI returned an empty Slot 4 drill.")
        val array = JSONArray(jsonString)
        return (0 until array.length()).map { idx ->
            val obj = array.getJSONObject(idx)
            Slot4Question(
                qno = obj.optString("qno", "Q${idx + 1}"),
                text = obj.optString("text", "")
            )
        }.take(15)
    }

    suspend fun gradeSlot4Notebook(
        questions: List<Slot4Question>,
        typedAnswers: String,
        notebookBitmap: Bitmap?,
        onStreamingChunk: (String) -> Unit
    ): String {
        val questionsText = questions.joinToString("\n") { "${it.qno}: ${it.text}" }
        val promptContent = content {
            text(
                """
                You are a strict yet encouraging Bihar Board (BSEB) Class 12 Commerce examiner.
                Evaluate the student's submitted answers (from the attached handwritten notebook photo and/or typed text) against these Slot 4 questions:
                $questionsText

                Typed answers (if any):
                ${typedAnswers.ifBlank { "(See attached handwritten notebook photo)" }}

                Provide a clear structured evaluation with:
                1. **Total Marks Earned** (out of total marks of the questions)
                2. **Question-by-Question Evaluation** (verify formulas, step-by-step arithmetic, 1-line reasons, English/Hindi grammar)
                3. **Arithmetic / Format Corrections** (point out any tiny calculation or spelling slips)
                4. **BSEB Board Presentation Tips** to score 95%+.
                """.trimIndent()
            )
            if (notebookBitmap != null) {
                image(notebookBitmap)
            }
        }

        val fullText = runWithFallback(primaryGraderModel, fallbackGraderModel) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onStreamingChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }

        if (fullText.isBlank()) throw IllegalStateException("AI Examiner returned an empty evaluation.")
        return fullText.take(25000)
    }

    suspend fun sendCoachMessage(
        historyMessages: List<CoachMessageDoc>,
        userPrompt: String,
        onStreamingChunk: (String) -> Unit
    ): String {
        val chatHistory = historyMessages.takeLast(10).map { msg ->
            content(role = if (msg.role == "user") "user" else "model") {
                text(msg.text)
            }
        }

        val replyText = runWithFallback(primaryCoachModel, fallbackCoachModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onStreamingChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }

        if (replyText.isBlank()) throw IllegalStateException("AI Coach returned an empty reply.")
        return replyText.take(12000)
    }
}
