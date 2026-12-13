package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.NoteSection
import com.example.data.StudyDay
import com.example.ui.AiOperationStatus
import com.example.ui.StudyDashboardData
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.DayDropdownSelector
import com.example.ui.theme.Amber50
import com.example.ui.theme.Amber600
import com.example.ui.theme.Amber950
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Indigo600
import com.example.ui.theme.Navy900
import com.example.util.PrintHelper

@Composable
fun NotesStudioScreen(
    data: StudyDashboardData,
    aiStatus: AiOperationStatus,
    onSelectDay: (Int) -> Unit,
    onGenerateNotes: (StudyDay, Int) -> Unit,
    onToggleSlotComplete: (StudyDay, Int) -> Unit,
    onDismissError: () -> Unit
) {
    val context = LocalContext.current
    var selectedSlot by rememberSaveable { mutableIntStateOf(1) }

    val activeDay = data.days.find { it.dayNumber == data.profile.activeDay }
        ?: data.days.find { it.dayNumber == 5 }
        ?: data.days.firstOrNull()

    val noteKey = "${data.profile.activeDay}-$selectedSlot"
    val noteDoc = data.notes[noteKey]
    val slotDone = activeDay?.isSlotDone(selectedSlot - 1) == true
    val currentTopic = if (selectedSlot == 1) activeDay?.slot1Topic.orEmpty() else activeDay?.slot2Topic.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Controls Card
        item(key = "notes_controls") {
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
                        text = "Slots 1 & 2: Two-Column Notes Studio",
                        style = MaterialTheme.typography.titleLarge
                    )

                    DayDropdownSelector(
                        days = data.days,
                        selectedDayNumber = data.profile.activeDay,
                        onSelectDay = onSelectDay
                    )

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = selectedSlot == 1,
                            onClick = { selectedSlot = 1 },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("notes_slot1_tab")
                        ) {
                            Text("Slot 1: Core Commerce", style = MaterialTheme.typography.labelMedium)
                        }
                        SegmentedButton(
                            selected = selectedSlot == 2,
                            onClick = { selectedSlot = 2 },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("notes_slot2_tab")
                        ) {
                            Text("Slot 2: Eng & Hindi", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Button(
                        onClick = { activeDay?.let { onGenerateNotes(it, selectedSlot) } },
                        enabled = activeDay != null && !aiStatus.generatingNotes,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("generate_ai_notes_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (aiStatus.generatingNotes) "Generating Long-Form BSEB Notes..." else "Generate AI Long-Form BSEB Notes",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { noteDoc?.let { PrintHelper.printStudyNote(context, it) } },
                            enabled = noteDoc != null,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("print_notes_pdf_button")
                        ) {
                            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save / Print PDF", style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = { activeDay?.let { onToggleSlotComplete(it, selectedSlot - 1) } },
                            enabled = activeDay != null,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (slotDone) Emerald600 else MaterialTheme.colorScheme.outline
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (slotDone) Emerald100.copy(alpha = 0.55f) else Color.Transparent,
                                contentColor = if (slotDone) Emerald600 else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("toggle_note_slot_complete_button")
                        ) {
                            Icon(
                                imageVector = if (slotDone) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (slotDone) "Slot Completed" else "Mark Complete",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        // Error Banner
        if (aiStatus.errorMessage != null) {
            item(key = "notes_error") {
                AiErrorBanner(message = aiStatus.errorMessage, onDismiss = onDismissError)
            }
        }

        // Loading State
        if (aiStatus.generatingNotes) {
            item(key = "notes_loading") {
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
                            text = "Generating Exhaustive Two-Column BSEB Notes with Gemini...",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Building beginner-friendly long summaries + Most Repeated Bihar Board Exam Traps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else if (noteDoc == null) {
            // Empty State
            item(key = "notes_empty") {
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
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = Indigo600,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = "Day ${data.profile.activeDay.toString().padStart(2, '0')} — Slot $selectedSlot",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = currentTopic,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "No notes generated yet for this slot. Tap \"Generate AI Long-Form BSEB Notes\" above to build your complete two-column study guide.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            // Note Header
            item(key = "note_header") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "BSEB CLASS 12 COMMERCE • ROADMAP TO 95% • STUDY NOTES",
                            style = MaterialTheme.typography.labelSmall,
                            color = Amber600
                        )
                        Text(
                            text = noteDoc.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (noteDoc.subtitle.isNotBlank()) {
                            Text(
                                text = noteDoc.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(top = 6.dp),
                            thickness = 2.dp,
                            color = Indigo600
                        )
                    }
                }
            }

            // Responsive Two-Column Sections
            items(noteDoc.sections) { section ->
                TwoColumnNoteSectionCard(section = section)
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun TwoColumnNoteSectionCard(section: NoteSection) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val trapBg = if (isDark) Amber950.copy(alpha = 0.45f) else Amber50
    val trapBorder = if (isDark) Amber600.copy(alpha = 0.45f) else Amber600.copy(alpha = 0.3f)
    val trapTextColor = if (isDark) Color(0xFFFDE68A) else Color(0xFF78350F)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth >= 640.dp) {
                // Desktop / Tablet Two-Column Table Layout (62% Summary | 38% Exam Traps)
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .weight(0.62f)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = section.heading,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = section.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.38f)
                            .background(trapBg)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = Amber600,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "MOST REPEATED BSEB POINTS & TRAPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = Amber600
                            )
                        }
                        Text(
                            text = section.traps,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = trapTextColor
                        )
                    }
                }
            } else {
                // Mobile Dual-Pane Stacked Layout
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = Navy900,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "CONCEPT SUMMARY & EXAMPLES",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = section.heading,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = section.summary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Surface(
                        color = trapBg,
                        border = BorderStroke(1.dp, trapBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = Amber600,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "MOST REPEATED BSEB EXAM POINTS & TRAPS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Amber600
                                )
                            }
                            Text(
                                text = section.traps,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = trapTextColor
                            )
                        }
                    }
                }
            }
        }
    }
}
