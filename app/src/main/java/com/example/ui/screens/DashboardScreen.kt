package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.StudyDay
import com.example.ui.StudyDashboardData
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber600
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Indigo100
import com.example.ui.theme.Indigo600
import com.example.ui.theme.Indigo950
import com.example.ui.theme.Navy900
import com.example.ui.theme.Phase1Teal
import com.example.ui.theme.Phase2Orange
import com.example.ui.theme.Phase3Purple
import com.example.ui.theme.Phase4Rose
import com.example.ui.theme.Rose100
import com.example.ui.theme.Rose600
import com.example.util.PrintHelper

@Composable
fun DashboardScreen(
    data: StudyDashboardData,
    onSetActiveDay: (Int) -> Unit,
    onToggleSlot: (StudyDay, Int) -> Unit,
    onOpenSlot4: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenMistakes: () -> Unit
) {
    val context = LocalContext.current
    var selectedPhase by rememberSaveable { mutableIntStateOf(0) } // 0 = All

    val activeDayObj = data.days.find { it.dayNumber == data.profile.activeDay }
        ?: data.days.find { it.dayNumber == 5 }
        ?: data.days.firstOrNull()

    val totalSlotsDone = data.days.sumOf { it.completedSlotCount() }
    val fullDaysDone = data.days.count { it.completedSlotCount() == 4 }
    val unmasteredMistakes = data.mistakes.count { !it.mastered }

    // Compute active day OMR score summary
    val activeDayNum = activeDayObj?.dayNumber ?: 5
    val gradedBatchesForDay = data.omrBatches.values.filter { it.dayNumber == activeDayNum && it.graded }
    val omrTotals = if (gradedBatchesForDay.isNotEmpty()) {
        var total = 0; var core = 0; var eng = 0; var hin = 0
        gradedBatchesForDay.forEach { batch ->
            batch.questions.forEachIndexed { idx, q ->
                if (batch.userAnswers.getOrElse(idx) { "" } == q.correct) {
                    total++
                    when (q.subject) {
                        "English" -> eng++
                        "Hindi" -> hin++
                        else -> core++
                    }
                }
            }
        }
        QuadScore(total, core, eng, hin)
    } else {
        val summary = data.omrSummaries[activeDayNum] ?: data.omrSummaries[5]
        QuadScore(
            summary?.totalScore ?: 85,
            summary?.coreScore ?: 35,
            summary?.englishScore ?: 36,
            summary?.hindiScore ?: 14
        )
    }

    val filteredDays = if (selectedPhase == 0) data.days else data.days.filter { it.phase == selectedPhase }
    val groupedByPhase = filteredDays.groupBy { it.phase }.toSortedMap()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Active Day Resume Banner
        item(key = "hero_banner") {
            val dayStr = (activeDayObj?.dayNumber ?: 5).toString().padStart(2, '0')
            val phaseNum = activeDayObj?.phase ?: 1
            val nextIdx = activeDayObj?.nextPendingSlotIndex() ?: 3
            val pendingLabel = if (nextIdx == -1) "All 4 Slots Mastered!" else "Slot ${nextIdx + 1} Pending"

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.horizontalGradient(listOf(Navy900, Indigo950, Navy900)))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = Amber400.copy(alpha = 0.2f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Amber400.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = "Active streak",
                                tint = Amber400,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "ACTIVE DAY $dayStr • PHASE $phaseNum",
                                style = MaterialTheme.typography.labelSmall,
                                color = Amber400
                            )
                        }
                    }

                    Text(
                        text = "Resume Day $dayStr — $pendingLabel",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )

                    if (activeDayObj != null) {
                        Text(
                            text = "${activeDayObj.slot1Topic} • ${activeDayObj.slot2Topic}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }

                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenSlot4,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                            modifier = Modifier.testTag("banner_open_slot4_button")
                        ) {
                            Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Slot 4 Grader", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onOpenNotes,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.testTag("banner_open_notes_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Study Notes", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // 2. KPI Summary Cards (2x2 on Phone, 4-col on Tablet)
        item(key = "kpi_grid") {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 680.dp
                if (isWide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        KpiCard(
                            title = "Overall Progress",
                            value = "$totalSlotsDone / 120",
                            subtitle = "$fullDaysDone Full Days Completed",
                            icon = Icons.AutoMirrored.Filled.TrendingUp,
                            accent = Emerald600,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = "BSEB Target Score",
                            value = "95%+",
                            subtitle = "475+ / 500 Board Marks",
                            icon = Icons.Filled.EmojiEvents,
                            accent = Indigo600,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = "Latest OMR Score",
                            value = "${omrTotals.total} / 100",
                            subtitle = "Core ${omrTotals.core} • Eng ${omrTotals.eng} • Hin ${omrTotals.hin}",
                            icon = Icons.Filled.TrackChanges,
                            accent = Amber600,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = "Active Mistake Traps",
                            value = "$unmasteredMistakes",
                            subtitle = "Tap to fix in Mistake Bank",
                            icon = Icons.Filled.WarningAmber,
                            accent = Rose600,
                            onClick = onOpenMistakes,
                            modifier = Modifier.weight(1f).testTag("kpi_mistakes_card")
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiCard(
                                title = "Overall Progress",
                                value = "$totalSlotsDone / 120",
                                subtitle = "$fullDaysDone Full Days Done",
                                icon = Icons.AutoMirrored.Filled.TrendingUp,
                                accent = Emerald600,
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                title = "BSEB Target",
                                value = "95%+",
                                subtitle = "475+ / 500 Marks",
                                icon = Icons.Filled.EmojiEvents,
                                accent = Indigo600,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiCard(
                                title = "Latest OMR Score",
                                value = "${omrTotals.total} / 100",
                                subtitle = "Eco ${omrTotals.core} • Eng ${omrTotals.eng} • Hin ${omrTotals.hin}",
                                icon = Icons.Filled.TrackChanges,
                                accent = Amber600,
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                title = "Active Traps",
                                value = "$unmasteredMistakes",
                                subtitle = "Tap to review",
                                icon = Icons.Filled.WarningAmber,
                                accent = Rose600,
                                onClick = onOpenMistakes,
                                modifier = Modifier.weight(1f).testTag("kpi_mistakes_card")
                            )
                        }
                    }
                }
            }
        }

        // 3. Timetable Header + Phase Filters + Print PDF
        item(key = "timetable_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "30-Day BSEB Study Timetable",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Tap any day to set Active • Tap S1–S4 pills to toggle",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { PrintHelper.printTimetable(context, data.days) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("print_timetable_button")
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = "Print Timetable", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Print PDF", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val chips = listOf(
                        0 to "All (1–30)",
                        1 to "Phase 1: Eco & Prose",
                        2 to "Phase 2: BST & Poetry",
                        3 to "Phase 3: Accounts",
                        4 to "Phase 4: Full Mocks"
                    )
                    chips.forEach { (phaseVal, label) ->
                        FilterChip(
                            selected = selectedPhase == phaseVal,
                            onClick = { selectedPhase = phaseVal },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }
        }

        // 4. Phase Sections & Day Cards
        groupedByPhase.forEach { (phase, phaseDays) ->
            val (phaseTitle, phaseColor) = when (phase) {
                1 -> "PHASE 1: DAYS 01–13 — ECONOMICS & LANGUAGE PROSE" to Phase1Teal
                2 -> "PHASE 2: DAYS 14–21 — BUSINESS STUDIES & POETRY" to Phase2Orange
                3 -> "PHASE 3: DAYS 22–27 — ACCOUNTANCY & GRAMMAR / WRITING" to Phase3Purple
                else -> "PHASE 4: DAYS 28–30 — FULL BOARD SIMULATIONS & REVISION" to Phase4Rose
            }

            item(key = "phase_header_$phase") {
                Surface(
                    color = phaseColor,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = phaseTitle,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }

            items(phaseDays, key = { "day_${it.dayNumber}" }) { day ->
                val isActive = day.dayNumber == data.profile.activeDay
                TimetableDayCard(
                    day = day,
                    isActive = isActive,
                    onSelectDay = { onSetActiveDay(day.dayNumber) },
                    onToggleSlot = { slotIdx -> onToggleSlot(day, slotIdx) }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = accent,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun TimetableDayCard(
    day: StudyDay,
    isActive: Boolean,
    onSelectDay: () -> Unit,
    onToggleSlot: (Int) -> Unit
) {
    val containerColor = if (isActive) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelectDay)
            .testTag("day_card_${day.dayNumber}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Day ${day.dayNumber.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    if (isActive) {
                        Surface(
                            color = Indigo600,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "ACTIVE",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // 4 interactive Slot pills (S1-S4)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..3).forEach { slotIdx ->
                        val done = day.isSlotDone(slotIdx)
                        Surface(
                            color = if (done) Emerald100 else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (done) Emerald600.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
                            ),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier
                                .clickable { onToggleSlot(slotIdx) }
                                .testTag("day_${day.dayNumber}_slot_${slotIdx + 1}")
                        ) {
                            Text(
                                text = "S${slotIdx + 1}${if (done) "✓" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (done) Emerald600 else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Slot 1: ${day.slot1Topic}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Slot 2: ${day.slot2Topic}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private data class QuadScore(val total: Int, val core: Int, val eng: Int, val hin: Int)
