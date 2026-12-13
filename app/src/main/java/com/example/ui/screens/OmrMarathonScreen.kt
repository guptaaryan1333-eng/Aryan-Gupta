package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.OmrBatchDoc
import com.example.data.OmrQuestion
import com.example.data.StudyDay
import com.example.ui.AiOperationStatus
import com.example.ui.StudyDashboardData
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.DayDropdownSelector
import com.example.ui.components.SubjectBadge
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber600
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Indigo600
import com.example.ui.theme.Rose100
import com.example.ui.theme.Rose600

@Composable
fun OmrMarathonScreen(
    data: StudyDashboardData,
    aiStatus: AiOperationStatus,
    onSelectDay: (Int) -> Unit,
    onGenerateBatch: (StudyDay, Int) -> Unit,
    onSelectOption: (OmrBatchDoc, Int, String) -> Unit,
    onApplyQuickOmr: (OmrBatchDoc, String) -> Unit,
    onGradeBatch: (OmrBatchDoc) -> Unit,
    onDismissError: () -> Unit
) {
    var selectedBatchNum by rememberSaveable { mutableIntStateOf(1) }
    var quickOmrInput by rememberSaveable { mutableStateOf("") }

    val activeDayNum = data.profile.activeDay
    val activeDay = data.days.find { it.dayNumber == activeDayNum } ?: data.days.firstOrNull()
    val currentBatch = data.omrBatches["$activeDayNum-$selectedBatchNum"]

    // Compute live running score for activeDayNum
    val gradedBatches = data.omrBatches.values.filter { it.dayNumber == activeDayNum && it.graded }
    val (totalScore, coreScore, engScore, hinScore) = if (gradedBatches.isNotEmpty()) {
        var total = 0; var core = 0; var eng = 0; var hin = 0
        gradedBatches.forEach { b ->
            b.questions.forEachIndexed { idx, q ->
                if (b.userAnswers.getOrElse(idx) { "" } == q.correct) {
                    total++
                    when (q.subject) {
                        "English" -> eng++
                        "Hindi" -> hin++
                        else -> core++
                    }
                }
            }
        }
        listOf(total, core, eng, hin)
    } else {
        val summary = data.omrSummaries[activeDayNum]
        listOf(
            summary?.totalScore ?: 0,
            summary?.coreScore ?: 0,
            summary?.englishScore ?: 0,
            summary?.hindiScore ?: 0
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Controls & Running Score Header
        item(key = "omr_header") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Slot 3: 100-MCQ OMR Marathon Engine",
                        style = MaterialTheme.typography.titleLarge
                    )

                    DayDropdownSelector(
                        days = data.days,
                        selectedDayNumber = activeDayNum,
                        onSelectDay = onSelectDay
                    )

                    // 10 Batch Progress Pills (B1..B10)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (1..10).forEach { bNum ->
                            val bDoc = data.omrBatches["$activeDayNum-$bNum"]
                            val isSelected = bNum == selectedBatchNum
                            val bg = when {
                                bDoc?.graded == true -> Emerald100
                                bDoc != null -> Amber100
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            val fg = when {
                                bDoc?.graded == true -> Emerald600
                                bDoc != null -> Amber600
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                color = bg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    if (isSelected) 2.dp else 1.dp,
                                    if (isSelected) Indigo600 else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .clickable { selectedBatchNum = bNum }
                                    .testTag("omr_batch_pill_$bNum")
                            ) {
                                Text(
                                    text = if (bDoc?.graded == true) "B$bNum (${bDoc.score}/10)" else "B$bNum",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = fg,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { activeDay?.let { onGenerateBatch(it, selectedBatchNum) } },
                        enabled = activeDay != null && !aiStatus.generatingOmr,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("generate_omr_batch_button")
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (aiStatus.generatingOmr) {
                                "Generating Batch $selectedBatchNum (10 MCQs)..."
                            } else {
                                "Generate Batch $selectedBatchNum (10 MCQs)"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    // Running Score & Subject Accuracy Bars
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "DAY ${activeDayNum.toString().padStart(2, '0')} MARATHON SCORE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$totalScore / 100",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Indigo600
                                )
                            }
                            SubjectAccuracyBar("Core Commerce", coreScore, 40, Indigo600)
                            SubjectAccuracyBar("English", engScore, 40, Emerald600)
                            SubjectAccuracyBar("Hindi", hinScore, 20, Amber600)
                        }
                    }
                }
            }
        }

        // Error Banner
        if (aiStatus.errorMessage != null) {
            item(key = "omr_error") {
                AiErrorBanner(message = aiStatus.errorMessage, onDismiss = onDismissError)
            }
        }

        // Quick One-Line OMR Bar (when batch exists and is not graded)
        if (currentBatch != null && !currentBatch.graded && !aiStatus.generatingOmr) {
            item(key = "quick_omr_bar") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, Indigo600.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Quick One-Line OMR Bar (e.g., B,C,C,C,B,A,A,B,B,C)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = quickOmrInput,
                                onValueChange = { quickOmrInput = it },
                                placeholder = { Text("A,B,C,D,A,B,C,D,A,B", style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_omr_input")
                            )
                            Button(
                                onClick = {
                                    onApplyQuickOmr(currentBatch, quickOmrInput)
                                    quickOmrInput = ""
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                                modifier = Modifier.testTag("apply_quick_omr_button")
                            ) {
                                Text("Apply", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Loading or Empty or Questions
        if (aiStatus.generatingOmr) {
            item(key = "omr_loading") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = Indigo600)
                        Text(
                            text = "Generating 10 High-Yield BSEB OMR Questions...",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "4 Core Commerce + 4 English + 2 Hindi (Board Exam Pattern)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (currentBatch == null) {
            item(key = "omr_empty") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Indigo600.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.FactCheck, contentDescription = null, tint = Indigo600, modifier = Modifier.size(28.dp))
                        }
                        val qStart = (selectedBatchNum - 1) * 10 + 1
                        val qEnd = selectedBatchNum * 10
                        Text(
                            text = "Batch $selectedBatchNum (Q$qStart–Q$qEnd) Ready",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Tap \"Generate Batch $selectedBatchNum (10 MCQs)\" above to launch 4 Core Commerce + 4 English + 2 Hindi OMR questions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            itemsIndexed(currentBatch.questions, key = { idx, _ -> "omr_q_${selectedBatchNum}_$idx" }) { idx, q ->
                val qNum = (selectedBatchNum - 1) * 10 + idx + 1
                val selectedOpt = currentBatch.userAnswers.getOrElse(idx) { "" }
                OmrQuestionCard(
                    qNum = qNum,
                    question = q,
                    selectedOption = selectedOpt,
                    graded = currentBatch.graded,
                    onSelectOption = { opt -> onSelectOption(currentBatch, idx, opt) }
                )
            }

            if (!currentBatch.graded) {
                item(key = "omr_submit_btn") {
                    Button(
                        onClick = { onGradeBatch(currentBatch) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_grade_batch_button")
                    ) {
                        Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Submit & Grade Batch $selectedBatchNum", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SubjectAccuracyBar(
    label: String,
    score: Int,
    maxScore: Int,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text("$score / $maxScore", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { (score.toFloat() / maxScore.toFloat()).coerceIn(0f, 1f) },
            color = color,
            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
private fun OmrQuestionCard(
    qNum: Int,
    question: OmrQuestion,
    selectedOption: String,
    graded: Boolean,
    onSelectOption: (String) -> Unit
) {
    val isCorrect = selectedOption == question.correct
    val borderColor = when {
        !graded -> MaterialTheme.colorScheme.outlineVariant
        isCorrect -> Emerald600.copy(alpha = 0.6f)
        else -> Rose600.copy(alpha = 0.6f)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SubjectBadge(subject = question.subject)
                if (graded) {
                    Text(
                        text = if (isCorrect) "✓ Correct" else "✗ Wrong (Ans: ${question.correct})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isCorrect) Emerald600 else Rose600
                    )
                }
            }

            Text(
                text = "Q$qNum. ${question.question}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("A", "B", "C", "D").forEach { letter ->
                    val optionText = question.optionText(letter)
                    val isSelected = selectedOption == letter
                    val bg = when {
                        graded && letter == question.correct -> Emerald100
                        graded && isSelected && letter != question.correct -> Rose100
                        !graded && isSelected -> Indigo600
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    }
                    val fg = when {
                        graded && letter == question.correct -> Emerald600
                        graded && isSelected && letter != question.correct -> Rose600
                        !graded && isSelected -> Color.White
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    val optBorder = when {
                        graded && letter == question.correct -> Emerald600
                        graded && isSelected && letter != question.correct -> Rose600
                        !graded && isSelected -> Indigo600
                        else -> MaterialTheme.colorScheme.outline
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg)
                            .border(1.dp, optBorder, RoundedCornerShape(12.dp))
                            .clickable(enabled = !graded) { onSelectOption(letter) }
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                            .testTag("omr_q_${qNum}_opt_$letter"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, fg, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = fg
                            )
                        }
                        Text(
                            text = optionText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = fg,
                            fontWeight = if (isSelected || (graded && letter == question.correct)) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (graded && question.explanation.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Explanation: ${question.explanation}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}
