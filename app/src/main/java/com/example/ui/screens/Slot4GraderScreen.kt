package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.MistakeTrapDoc
import com.example.data.Slot4DrillDoc
import com.example.data.StudyDay
import com.example.ui.AiOperationStatus
import com.example.ui.StudyDashboardData
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.FormattedMarkdownText
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber600
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Indigo600
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun Slot4GraderScreen(
    data: StudyDashboardData,
    aiStatus: AiOperationStatus,
    onGenerateCustomDrill: (StudyDay, List<MistakeTrapDoc>) -> Unit,
    onGradeNotebook: (StudyDay, Slot4DrillDoc?, String, Bitmap?) -> Unit,
    onDismissError: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val activeDayNum = data.profile.activeDay
    val activeDay = data.days.find { it.dayNumber == activeDayNum } ?: data.days.firstOrNull()
    val currentDrill = data.slot4Drills[activeDayNum]

    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var typedAnswers by rememberSaveable(activeDayNum) { mutableStateOf("") }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedPhotoUri = uri
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header & Custom Drill Generator
        item(key = "slot4_header") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Slot 4: Subjective Drill & AI Notebook Grader",
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (activeDay != null) {
                        Text(
                            text = "Day ${activeDay.dayNumber.toString().padStart(2, '0')} — ${activeDay.slot1Topic} • ${activeDay.slot2Topic}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { activeDay?.let { onGenerateCustomDrill(it, data.mistakes) } },
                        enabled = activeDay != null && !aiStatus.generatingDrill,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("generate_slot4_drill_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (aiStatus.generatingDrill) "Generating Custom Drill..." else "Generate Custom Slot 4 Drill",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        if (aiStatus.errorMessage != null) {
            item(key = "slot4_error") {
                AiErrorBanner(message = aiStatus.errorMessage, onDismiss = onDismissError)
            }
        }

        // Section-B Questions Header
        item(key = "slot4_questions_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BSEB SECTION-B QUESTIONS",
                    style = MaterialTheme.typography.labelLarge,
                    color = Indigo600
                )
                Surface(
                    color = Amber100,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Write in Notebook or Type",
                        style = MaterialTheme.typography.labelSmall,
                        color = Amber600,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (aiStatus.generatingDrill) {
            item(key = "slot4_drill_loading") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(color = Indigo600)
                        Text(
                            text = "Building Section-B questions targeting your Mistake Bank...",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else if (currentDrill == null || currentDrill.questions.isEmpty()) {
            item(key = "slot4_drill_empty") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "No Slot 4 drill generated for Day ${activeDayNum.toString().padStart(2, '0')} yet. Tap \"Generate Custom Slot 4 Drill\" above to create targeted BSEB Section-B questions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    )
                }
            }
        } else {
            items(currentDrill.questions) { q ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = q.qno,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Indigo600
                        )
                        Text(
                            text = q.text,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // Notebook Photo Upload + Typed Answers Card
        item(key = "slot4_submission_card") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = Indigo600, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Upload Notebook Photo or Type Answers",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    // Photo Picker Dropzone
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.5.dp, Indigo600.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("pick_notebook_photo_button")
                    ) {
                        if (selectedPhotoUri == null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Indigo600.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AddPhotoAlternate,
                                        contentDescription = "Select notebook photo",
                                        tint = Indigo600,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Text(
                                    text = "Tap to Select Notebook Photo",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Gemini Vision reads handwritten formulas, steps & grammar",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AsyncImage(
                                        model = selectedPhotoUri,
                                        contentDescription = "Selected notebook photo preview",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(210.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Text(
                                        text = "Photo ready for AI evaluation • Tap to replace",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Emerald600
                                    )
                                }
                                IconButton(
                                    onClick = { selectedPhotoUri = null },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = typedAnswers,
                        onValueChange = { typedAnswers = it },
                        label = { Text("Or Type Your Answers Here (Optional if photo attached)") },
                        placeholder = { Text("Q1. Domestic Income is NDP_FC...\nQ2. (a) Excluded because...") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("slot4_typed_answers_input")
                    )

                    Button(
                        onClick = {
                            val day = activeDay ?: return@Button
                            scope.launch {
                                val bmp = selectedPhotoUri?.let { decodeScaledBitmap(context, it) }
                                onGradeNotebook(day, currentDrill, typedAnswers, bmp)
                            }
                        },
                        enabled = activeDay != null && !aiStatus.gradingNotebook,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("grade_notebook_ai_button")
                    ) {
                        if (aiStatus.gradingNotebook) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = Color.White
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("AI Examiner is checking...", style = MaterialTheme.typography.titleMedium)
                        } else {
                            Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Grade My Notebook with AI", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }

        // Streaming or Saved Evaluation Result Card
        val evaluationText = aiStatus.streamingEvaluation.ifBlank { currentDrill?.evaluation.orEmpty() }
        if (evaluationText.isNotBlank()) {
            item(key = "slot4_evaluation_card") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.8.dp, Emerald600.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("slot4_evaluation_result_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = Emerald600, modifier = Modifier.size(20.dp))
                            Text(
                                text = "AI BSEB Examiner Evaluation",
                                style = MaterialTheme.typography.titleMedium,
                                color = Emerald600,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        FormattedMarkdownText(
                            text = evaluationText,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

private suspend fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int = 1600): Bitmap? =
    withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (_: Exception) {
            null
        }
    }
