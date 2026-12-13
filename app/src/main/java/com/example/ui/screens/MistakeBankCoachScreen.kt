package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.CoachMessageDoc
import com.example.data.MistakeTrapDoc
import com.example.data.StudyConstants
import com.example.ui.AiOperationStatus
import com.example.ui.StudyDashboardData
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.FormattedMarkdownText
import com.example.ui.components.SubjectBadge
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Indigo600
import com.example.ui.theme.Navy900
import com.example.ui.theme.Rose100
import com.example.ui.theme.Rose600
import com.example.ui.theme.Rose950

@Composable
fun MistakeBankCoachScreen(
    data: StudyDashboardData,
    aiStatus: AiOperationStatus,
    onAddMistake: (String, String) -> Unit,
    onToggleMastered: (MistakeTrapDoc) -> Unit,
    onDeleteMistake: (String) -> Unit,
    onSendCoachMessage: (List<CoachMessageDoc>, String) -> Unit,
    onClearCoachChat: (List<CoachMessageDoc>) -> Unit,
    onDismissError: () -> Unit
) {
    var mobilePane by rememberSaveable { mutableIntStateOf(0) } // 0 = Mistake Bank, 1 = AI Study Coach
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Chat History") },
            text = { Text("Are you sure you want to clear your BSEB AI Study Coach conversation?") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearCoachChat(data.coachMessages)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Rose600)
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxWidth >= 820.dp) {
            // Side-by-side Tablet / Desktop Layout (7:5)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(modifier = Modifier.weight(0.58f).fillMaxHeight()) {
                    MistakeBankPane(
                        mistakes = data.mistakes,
                        onAddMistake = onAddMistake,
                        onToggleMastered = onToggleMastered,
                        onDeleteMistake = onDeleteMistake
                    )
                }
                Box(modifier = Modifier.weight(0.42f).fillMaxHeight()) {
                    AiStudyCoachPane(
                        messages = data.coachMessages,
                        aiStatus = aiStatus,
                        onSendMessage = { onSendCoachMessage(data.coachMessages, it) },
                        onRequestClear = { showClearDialog = true },
                        onDismissError = onDismissError
                    )
                }
            }
        } else {
            // Mobile Segmented Switcher for spacious keyboard-friendly UX
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val activeTraps = data.mistakes.count { !it.mastered }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = mobilePane == 0,
                        onClick = { mobilePane = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("pane_mistake_bank_tab")
                    ) {
                        Text("Mistake Bank ($activeTraps)", style = MaterialTheme.typography.labelMedium)
                    }
                    SegmentedButton(
                        selected = mobilePane == 1,
                        onClick = { mobilePane = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("pane_ai_coach_tab")
                    ) {
                        Text("AI Study Coach", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (mobilePane == 0) {
                        MistakeBankPane(
                            mistakes = data.mistakes,
                            onAddMistake = onAddMistake,
                            onToggleMastered = onToggleMastered,
                            onDeleteMistake = onDeleteMistake
                        )
                    } else {
                        AiStudyCoachPane(
                            messages = data.coachMessages,
                            aiStatus = aiStatus,
                            onSendMessage = { onSendCoachMessage(data.coachMessages, it) },
                            onRequestClear = { showClearDialog = true },
                            onDismissError = onDismissError
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MistakeBankPane(
    mistakes: List<MistakeTrapDoc>,
    onAddMistake: (String, String) -> Unit,
    onToggleMastered: (MistakeTrapDoc) -> Unit,
    onDeleteMistake: (String) -> Unit
) {
    var selectedFilter by rememberSaveable { mutableStateOf("All") }
    var newTrapSubject by rememberSaveable { mutableStateOf("Economics") }
    var newTrapText by rememberSaveable { mutableStateOf("") }
    var subjectMenuExpanded by remember { mutableStateOf(false) }

    val filtered = if (selectedFilter == "All") {
        mistakes
    } else {
        mistakes.filter { it.subject == selectedFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item(key = "mistake_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = Rose600, modifier = Modifier.size(22.dp))
                    Column {
                        Text("Mistake Bank & Exam Traps", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Wrong OMR questions auto-save here. Mark traps Mastered once fixed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Filter Chips
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (listOf("All") + StudyConstants.VALID_SUBJECTS).forEach { subj ->
                        FilterChip(
                            selected = selectedFilter == subj,
                            onClick = { selectedFilter = subj },
                            label = { Text(subj, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }

                // Add Custom Mistake Form
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box {
                                OutlinedButton(
                                    onClick = { subjectMenuExpanded = true },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(newTrapSubject, style = MaterialTheme.typography.labelMedium)
                                }
                                DropdownMenu(
                                    expanded = subjectMenuExpanded,
                                    onDismissRequest = { subjectMenuExpanded = false }
                                ) {
                                    StudyConstants.VALID_SUBJECTS.forEach { subj ->
                                        DropdownMenuItem(
                                            text = { Text(subj) },
                                            onClick = {
                                                newTrapSubject = subj
                                                subjectMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    if (newTrapText.isNotBlank()) {
                                        onAddMistake(newTrapSubject, newTrapText)
                                        newTrapText = ""
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Rose600),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("add_mistake_trap_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Trap", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        OutlinedTextField(
                            value = newTrapText,
                            onValueChange = { newTrapText = it },
                            placeholder = { Text("Add a custom BSEB trap or formula reminder...", style = MaterialTheme.typography.bodySmall) },
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_mistake_trap_input")
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "mistakes_empty") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "No mistake traps in this category. Great job!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    )
                }
            }
        } else {
            items(filtered, key = { it.id.ifBlank { it.text } }) { trap ->
                MistakeTrapCard(
                    trap = trap,
                    onToggleMastered = { onToggleMastered(trap) },
                    onDelete = { onDeleteMistake(trap.id) }
                )
            }
        }
    }
}

@Composable
private fun MistakeTrapCard(
    trap: MistakeTrapDoc,
    onToggleMastered: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val bg = when {
        trap.mastered && isDark -> Emerald950.copy(alpha = 0.45f)
        trap.mastered -> Emerald100.copy(alpha = 0.45f)
        isDark -> Rose950.copy(alpha = 0.4f)
        else -> Rose100.copy(alpha = 0.45f)
    }
    val border = if (trap.mastered) Emerald600.copy(alpha = 0.4f) else Rose600.copy(alpha = 0.4f)

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(1.dp, border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SubjectBadge(subject = trap.subject)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Button(
                        onClick = onToggleMastered,
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (trap.mastered) MaterialTheme.colorScheme.surfaceVariant else Emerald600,
                            contentColor = if (trap.mastered) MaterialTheme.colorScheme.onSurfaceVariant else Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = if (trap.mastered) "Undo" else "Mastered ✓",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete trap",
                            tint = Rose600,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Text(
                text = trap.text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    textDecoration = if (trap.mastered) TextDecoration.LineThrough else TextDecoration.None
                ),
                fontWeight = if (trap.mastered) FontWeight.Normal else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun AiStudyCoachPane(
    messages: List<CoachMessageDoc>,
    aiStatus: AiOperationStatus,
    onSendMessage: (String) -> Unit,
    onRequestClear: () -> Unit,
    onDismissError: () -> Unit
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, aiStatus.streamingCoachReply) {
        val targetIdx = messages.size + (if (aiStatus.streamingCoachReply.isNotBlank()) 1 else 0) - 1
        if (targetIdx >= 0) {
            listState.animateScrollToItem(targetIdx)
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Coach Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Navy900)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Indigo600),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.SmartToy, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text(
                            text = "BSEB AI Study Coach",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "Accounts • Eco • BST • Eng • Hindi",
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald400
                        )
                    }
                }
                TextButton(
                    onClick = onRequestClear,
                    modifier = Modifier.testTag("clear_coach_chat_button")
                ) {
                    Text("Clear", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
                }
            }

            if (aiStatus.errorMessage != null) {
                AiErrorBanner(
                    message = aiStatus.errorMessage,
                    onDismiss = onDismissError,
                    modifier = Modifier.padding(10.dp)
                )
            }

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id.ifBlank { "${it.orderIndex}_${it.role}" } }) { msg ->
                    ChatBubble(role = msg.role, text = msg.text)
                }

                if (aiStatus.sendingCoach) {
                    item(key = "streaming_reply") {
                        if (aiStatus.streamingCoachReply.isNotBlank()) {
                            ChatBubble(role = "model", text = aiStatus.streamingCoachReply)
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(6.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Indigo600)
                                Text("Coach is thinking...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Input Composer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask a doubt, mnemonic, or journal entry...", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("coach_message_input")
                )
                Button(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            onSendMessage(inputText)
                            inputText = ""
                        }
                    },
                    enabled = inputText.isNotBlank() && !aiStatus.sendingCoach,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.testTag("send_coach_message_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(role: String, text: String) {
    val isUser = role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (isUser) Indigo600 else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            FormattedMarkdownText(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    }
}
