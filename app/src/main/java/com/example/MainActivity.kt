package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.PackPreferencesRepository
import com.example.domain.BatteryPackCalculator
import com.example.ui.BatteryArchitectViewModel
import com.example.ui.components.StatusPillBadge
import com.example.ui.screens.ChecklistTabScreen
import com.example.ui.screens.DesignTabScreen
import com.example.ui.screens.PromptGeneratorTabScreen
import com.example.ui.screens.SchematicBmsTabScreen
import com.example.ui.theme.BatteryArchitectTheme
import com.example.ui.theme.LocalWorkbenchColors
import kotlinx.coroutines.launch

enum class WorkbenchDestination(
    val route: String,
    val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DESIGN(
        route = "design",
        labelResId = R.string.nav_design,
        selectedIcon = Icons.Filled.BatteryChargingFull,
        unselectedIcon = Icons.Outlined.BatteryChargingFull,
        testTag = "nav_tab_design"
    ),
    SCHEMATIC(
        route = "schematic",
        labelResId = R.string.nav_schematic,
        selectedIcon = Icons.Filled.AccountTree,
        unselectedIcon = Icons.Outlined.AccountTree,
        testTag = "nav_tab_schematic"
    ),
    CHECKLIST(
        route = "checklist",
        labelResId = R.string.nav_checklist,
        selectedIcon = Icons.Filled.FactCheck,
        unselectedIcon = Icons.Outlined.FactCheck,
        testTag = "nav_tab_checklist"
    ),
    PROMPT(
        route = "prompt",
        labelResId = R.string.nav_prompt,
        selectedIcon = Icons.Filled.Architecture,
        unselectedIcon = Icons.Outlined.Architecture,
        testTag = "nav_tab_prompt"
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = PackPreferencesRepository(applicationContext)
        setContent {
            BatteryArchitectTheme {
                val vm: BatteryArchitectViewModel = viewModel(
                    factory = BatteryArchitectViewModel.Factory(repository)
                )
                BatteryArchitectApp(viewModel = vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatteryArchitectApp(viewModel: BatteryArchitectViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(WorkbenchDestination.DESIGN) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val copiedMessage = stringResource(R.string.snackbar_copied)
    val resetMessage = stringResource(R.string.snackbar_checklist_reset)

    // Return to primary Design tab before exiting app when on secondary tabs
    BackHandler(enabled = currentTab != WorkbenchDestination.DESIGN) {
        currentTab = WorkbenchDestination.DESIGN
    }

    fun copyToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(copiedMessage)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 840.dp
        val wb = LocalWorkbenchColors.current

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.header_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        StatusPillBadge(
                            text = "${uiState.calculation.configCode} • ${BatteryPackCalculator.formatVolt(uiState.calculation.nominalVoltage)}",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .testTag("topbar_pack_pill")
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        WorkbenchDestination.entries.forEach { destination ->
                            val selected = currentTab == destination
                            val label = stringResource(destination.labelResId)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = destination },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag(destination.testTag)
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        WorkbenchDestination.entries.forEach { destination ->
                            val selected = currentTab == destination
                            val label = stringResource(destination.labelResId)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = destination },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier.testTag(destination.testTag)
                            )
                        }
                    }
                    VerticalDivider(color = wb.hairlineBorder)
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        WorkbenchDestination.DESIGN -> DesignTabScreen(
                            uiState = uiState,
                            onSeriesSelected = viewModel::onSeriesSelected,
                            onParallelSelected = viewModel::onParallelSelected,
                            onPresetSelected = viewModel::onPresetSelected,
                            onCapacityChanged = viewModel::onCapacityChanged,
                            onCdrChanged = viewModel::onCdrChanged,
                            onTargetLoadChanged = viewModel::onTargetLoadChanged
                        )

                        WorkbenchDestination.SCHEMATIC -> SchematicBmsTabScreen(
                            uiState = uiState,
                            onHighlightSolderStep = viewModel::onHighlightSolderStep
                        )

                        WorkbenchDestination.CHECKLIST -> ChecklistTabScreen(
                            uiState = uiState,
                            onToggleItem = viewModel::onToggleChecklistItem,
                            onResetChecklist = {
                                viewModel.onResetChecklist()
                                coroutineScope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(resetMessage)
                                }
                            }
                        )

                        WorkbenchDestination.PROMPT -> PromptGeneratorTabScreen(
                            uiState = uiState,
                            onLayoutModeSelected = viewModel::onPromptLayoutModeSelected,
                            onCopyPrompt = ::copyToClipboard
                        )
                    }
                }
            }
        }
    }
}
