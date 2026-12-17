package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.RpgFirestoreRepository
import com.example.model.AppTab
import com.example.model.CloudSyncStatus
import com.example.ui.components.LabTopHeader
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CodeCompilerScreen
import com.example.ui.screens.MeshPapersScreen
import com.example.ui.screens.StorylinesScreen
import com.example.ui.screens.VideoPhotoScreen
import com.example.ui.screens.signOutUser
import com.example.ui.theme.LocalSimsColors
import com.example.ui.theme.SimsLabTheme
import com.example.viewmodel.SimsViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var darkTheme by remember { mutableStateOf(true) }
            SimsLabTheme(darkTheme = darkTheme) {
                AppContent(
                    darkTheme = darkTheme,
                    onToggleTheme = { darkTheme = !darkTheme }
                )
            }
        }
    }
}

@Composable
fun AppContent(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: SimsViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        SimsViewModel(
                            repository = RpgFirestoreRepository(db),
                            currentUserId = uid
                        )
                    }
                }
            )
            SimsLabApp(
                viewModel = viewModel,
                darkTheme = darkTheme,
                onToggleTheme = onToggleTheme
            )
        }
    }
}

@Composable
fun SimsLabApp(
    viewModel: SimsViewModel,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val simsColors = LocalSimsColors.current

    if (uiState.activeTab != AppTab.STORYLINES) {
        BackHandler {
            viewModel.selectTab(AppTab.STORYLINES)
        }
    }

    val syncBadgeColor = when (uiState.syncStatus) {
        CloudSyncStatus.SYNCED -> simsColors.validEmerald
        CloudSyncStatus.SYNCING, CloudSyncStatus.LOADING -> simsColors.physicsCyan
        CloudSyncStatus.LOCAL_DRAFT -> simsColors.styleAmber
        CloudSyncStatus.ERROR -> simsColors.kinematicCoral
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            val selected = uiState.activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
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
                        AppTab.entries.forEach { tab ->
                            val selected = uiState.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 860.dp)
                            .fillMaxHeight()
                    ) {
                        LabTopHeader(
                            title = "TR183 × SIMS",
                            subtitleTag = uiState.syncStatus.label,
                            darkTheme = darkTheme,
                            onToggleTheme = onToggleTheme,
                            onSignOut = {
                                signOutUser(credentialManager, scope)
                            },
                            syncColor = syncBadgeColor,
                            modifier = Modifier.fillMaxWidth()
                        )

                        when (uiState.activeTab) {
                            AppTab.STORYLINES -> StorylinesScreen(
                                uiState = uiState,
                                onSelectNode = viewModel::selectGraphNode,
                                onChooseAction = viewModel::chooseRpgAction,
                                onGenerateGrammarBeat = viewModel::generateGrammarStoryBeat,
                                onStageInVideo = viewModel::stageCurrentBeatInMeshVideo,
                                onResetCampaign = viewModel::resetStoryCampaign,
                                onSyncNow = {
                                    viewModel.syncNow()
                                    scope.launch { snackbarHostState.showSnackbar("Saving campaign to Firestore") }
                                },
                                onCreateCampaign = { title ->
                                    viewModel.createNewCampaign(title)
                                    scope.launch { snackbarHostState.showSnackbar("Started new cloud campaign") }
                                },
                                onSelectCampaign = viewModel::selectCampaign,
                                modifier = Modifier.weight(1f)
                            )

                            AppTab.CODE_COMPILER -> CodeCompilerScreen(
                                uiState = uiState,
                                onSelectFormat = viewModel::selectCodeFormat,
                                onToggleRule = viewModel::toggleRuleEnabled,
                                onProbabilityChange = viewModel::updateRuleProbability,
                                onAutoInferRule = viewModel::autoInferRuleFromCurrentTriples,
                                onRunStochasticTick = viewModel::runStochasticRuleTick,
                                onCustomRelationChange = viewModel::updateCustomRelation,
                                onCycleCustomSubject = viewModel::cycleCustomSubject,
                                onCycleCustomObject = viewModel::cycleCustomObject,
                                onInjectCustomTriple = viewModel::injectCustomTriple,
                                onPlayInRpg = { viewModel.selectTab(AppTab.STORYLINES) },
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                modifier = Modifier.weight(1f)
                            )

                            AppTab.VIDEO_PHOTOS -> VideoPhotoScreen(
                                uiState = uiState,
                                onSelectMode = viewModel::selectSimulationMode,
                                onSelectStyle = viewModel::selectSimulationStyle,
                                onSelectActionType = viewModel::selectRpgActionType,
                                onSelectLighting = viewModel::selectLightingMood,
                                onSelectCamera = viewModel::selectCameraPreset,
                                onSelectFilter = viewModel::selectPhotoFilter,
                                onTogglePlay = viewModel::toggleVideoPlaying,
                                onReset = viewModel::resetVideoLoop,
                                onProgressChange = viewModel::updateVideoProgress,
                                onPickBackdropUri = { uri ->
                                    viewModel.loadPickedBackdrop(context, uri)
                                },
                                onClearBackdrop = viewModel::clearBackdrop,
                                onCapturePhoto = {
                                    viewModel.captureProceduralPhoto {
                                        scope.launch { snackbarHostState.showSnackbar("Procedural RPG photo added & synced") }
                                    }
                                },
                                onPreviewPhoto = viewModel::openPhotoPreview,
                                onToggleBibleLock = viewModel::toggleBibleLock,
                                onVerifyShotContinuity = viewModel::verifyShotContinuity,
                                modifier = Modifier.weight(1f)
                            )

                            AppTab.MESH_PAPERS -> MeshPapersScreen(
                                uiState = uiState,
                                onSelectParadigm = viewModel::selectParadigm,
                                onToggleMethod = viewModel::toggleMethodExpanded,
                                onSelectAxis = viewModel::selectCapabilityAxis,
                                onSelectPaperSection = viewModel::selectPaperSection,
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean): ImageVector = when (tab) {
    AppTab.STORYLINES -> if (selected) Icons.Filled.AccountTree else Icons.Outlined.AccountTree
    AppTab.CODE_COMPILER -> if (selected) Icons.Filled.Code else Icons.Outlined.Code
    AppTab.VIDEO_PHOTOS -> if (selected) Icons.Filled.Movie else Icons.Outlined.Movie
    AppTab.MESH_PAPERS -> if (selected) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook
}
