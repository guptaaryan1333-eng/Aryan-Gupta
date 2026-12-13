package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GeminiAiService
import com.example.data.StudyRepository
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.ui.StreamState
import com.example.ui.StudyDashboardData
import com.example.ui.StudyViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MistakeBankCoachScreen
import com.example.ui.screens.NotesStudioScreen
import com.example.ui.screens.OmrMarathonScreen
import com.example.ui.screens.Slot4GraderScreen
import com.example.ui.theme.Amber400
import com.example.ui.theme.Indigo600
import com.example.ui.theme.Navy900
import com.example.ui.theme.Roadmap95Theme
import com.example.ui.theme.Rose600
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class StudyTab(
    val routeId: String,
    val shortLabel: String,
    val fullLabel: String,
    val icon: ImageVector
) {
    DASHBOARD("dashboard", "Map", "Dashboard & 30-Day Map", Icons.Filled.Dashboard),
    NOTES("notes", "Notes", "Slots 1 & 2: Notes Studio", Icons.AutoMirrored.Filled.MenuBook),
    OMR("omr", "OMR", "Slot 3: 100-MCQ OMR", Icons.Filled.CheckCircle),
    SLOT4("slot4", "Slot 4", "Slot 4: AI Photo Grader", Icons.Filled.DocumentScanner),
    MISTAKES("mistakes", "Traps", "Mistake Bank & Coach", Icons.Filled.Shield)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            AppRoot()
        }
    }
}

@Composable
private fun AppRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        Roadmap95Theme(darkTheme = true) {
            AuthScreen(onAuthSuccess = {})
        }
    } else {
        key(user.uid) {
            AuthenticatedStudyOs(currentUserId = user.uid)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedStudyOs(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: StudyViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StudyViewModel(
                    repository = StudyRepository(db),
                    aiService = GeminiAiService(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val streamState by viewModel.studyState.collectAsStateWithLifecycle()
    val aiStatus by viewModel.aiStatus.collectAsStateWithLifecycle()

    val data = (streamState as? StreamState.Success)?.data ?: StudyDashboardData()
    val isDarkTheme = data.profile.themeMode == "dark"

    var currentTab by rememberSaveable { mutableStateOf(StudyTab.DASHBOARD) }
    var overflowExpanded by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Hardware back returns to Dashboard from secondary tabs
    BackHandler(enabled = currentTab != StudyTab.DASHBOARD) {
        currentTab = StudyTab.DASHBOARD
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // SAF JSON Backup Export Launcher
    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = viewModel.buildBackupJson(data)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    snackbarHostState.showSnackbar("Backup JSON exported successfully!")
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar(e.localizedMessage ?: "Failed to export backup.")
                }
            }
        }
    }

    // SAF JSON Restore Import Launcher
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val jsonText = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                    if (!jsonText.isNullOrBlank()) {
                        viewModel.importBackupJson(jsonText)
                    }
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar(e.localizedMessage ?: "Failed to read backup file.")
                }
            }
        }
    }

    val activeDayStr = data.profile.activeDay.toString().padStart(2, '0')
    val activePhase = data.days.find { it.dayNumber == data.profile.activeDay }?.phase ?: 1
    val unmasteredTraps = data.mistakes.count { !it.mastered }

    Roadmap95Theme(darkTheme = isDarkTheme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 840.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Navy900,
                            titleContentColor = Color.White,
                            actionIconContentColor = Color.White
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Indigo600),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.School,
                                        contentDescription = "Roadmap 95",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Roadmap 95 OS",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Day $activeDayStr • Phase $activePhase • BSEB Commerce",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Amber400
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.toggleTheme(isDarkTheme) },
                                modifier = Modifier.testTag("toggle_theme_button")
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = "Toggle theme",
                                    tint = Amber400
                                )
                            }
                            Box {
                                IconButton(
                                    onClick = { overflowExpanded = true },
                                    modifier = Modifier.testTag("app_menu_button")
                                ) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                                }
                                DropdownMenu(
                                    expanded = overflowExpanded,
                                    onDismissRequest = { overflowExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Filled.Download, contentDescription = null) },
                                        text = { Text("Backup JSON") },
                                        onClick = {
                                            overflowExpanded = false
                                            val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                            backupLauncher.launch("BSEB_Roadmap_95_Backup_$dateStr.json")
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Filled.Upload, contentDescription = null) },
                                        text = { Text("Restore JSON") },
                                        onClick = {
                                            overflowExpanded = false
                                            restoreLauncher.launch(arrayOf("application/json", "text/plain"))
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                                        text = { Text("Sign Out") },
                                        onClick = {
                                            overflowExpanded = false
                                            signOutUser(credentialManager, scope)
                                        }
                                    )
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            StudyTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        if (tab == StudyTab.MISTAKES && unmasteredTraps > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(containerColor = Rose600, contentColor = Color.White) {
                                                        Text(unmasteredTraps.toString())
                                                    }
                                                }
                                            ) {
                                                Icon(tab.icon, contentDescription = tab.fullLabel)
                                            }
                                        } else {
                                            Icon(tab.icon, contentDescription = tab.fullLabel)
                                        }
                                    },
                                    label = { Text(tab.shortLabel, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("nav_${tab.routeId}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(Modifier.height(12.dp))
                            StudyTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        if (tab == StudyTab.MISTAKES && unmasteredTraps > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(containerColor = Rose600, contentColor = Color.White) {
                                                        Text(unmasteredTraps.toString())
                                                    }
                                                }
                                            ) {
                                                Icon(tab.icon, contentDescription = tab.fullLabel)
                                            }
                                        } else {
                                            Icon(tab.icon, contentDescription = tab.fullLabel)
                                        }
                                    },
                                    label = { Text(tab.shortLabel, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("rail_${tab.routeId}")
                                )
                            }
                        }
                    }

                    // Main Content Workspace
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        when (val state = streamState) {
                            is StreamState.Loading -> {
                                Column(
                                    modifier = Modifier.align(Alignment.Center),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(color = Indigo600)
                                    Text(
                                        text = "Syncing your 30-Day BSEB Study OS...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            is StreamState.Error -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(24.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Could not load Study OS data",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            text = state.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                            is StreamState.Success -> {
                                val loaded = state.data
                                when (currentTab) {
                                    StudyTab.DASHBOARD -> DashboardScreen(
                                        data = loaded,
                                        onSetActiveDay = viewModel::setActiveDay,
                                        onToggleSlot = viewModel::toggleSlotStatus,
                                        onOpenSlot4 = { currentTab = StudyTab.SLOT4 },
                                        onOpenNotes = { currentTab = StudyTab.NOTES },
                                        onOpenMistakes = { currentTab = StudyTab.MISTAKES }
                                    )
                                    StudyTab.NOTES -> NotesStudioScreen(
                                        data = loaded,
                                        aiStatus = aiStatus,
                                        onSelectDay = viewModel::setActiveDay,
                                        onGenerateNotes = viewModel::generateStudyNotes,
                                        onToggleSlotComplete = viewModel::toggleSlotStatus,
                                        onDismissError = viewModel::clearAiError
                                    )
                                    StudyTab.OMR -> OmrMarathonScreen(
                                        data = loaded,
                                        aiStatus = aiStatus,
                                        onSelectDay = viewModel::setActiveDay,
                                        onGenerateBatch = viewModel::generateOmrBatch,
                                        onSelectOption = viewModel::selectOmrOption,
                                        onApplyQuickOmr = viewModel::applyQuickOmr,
                                        onGradeBatch = viewModel::gradeOmrBatch,
                                        onDismissError = viewModel::clearAiError
                                    )
                                    StudyTab.SLOT4 -> Slot4GraderScreen(
                                        data = loaded,
                                        aiStatus = aiStatus,
                                        onGenerateCustomDrill = viewModel::generateCustomSlot4Drill,
                                        onGradeNotebook = viewModel::gradeSlot4Notebook,
                                        onDismissError = viewModel::clearAiError
                                    )
                                    StudyTab.MISTAKES -> MistakeBankCoachScreen(
                                        data = loaded,
                                        aiStatus = aiStatus,
                                        onAddMistake = viewModel::addCustomMistake,
                                        onToggleMastered = viewModel::toggleMistakeMastered,
                                        onDeleteMistake = viewModel::deleteMistake,
                                        onSendCoachMessage = viewModel::sendCoachMessage,
                                        onClearCoachChat = viewModel::clearCoachChat,
                                        onDismissError = viewModel::clearAiError
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
