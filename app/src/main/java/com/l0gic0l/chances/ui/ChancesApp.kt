package com.l0gic0l.chances.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.navigation.NavigableListDetailPaneScaffold
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.tools.CardsScreen
import com.l0gic0l.chances.tools.CoinScreen
import com.l0gic0l.chances.tools.DiceScreen
import com.l0gic0l.chances.tools.NumberScreen
import com.l0gic0l.chances.tools.OracleScreen
import com.l0gic0l.chances.tools.PickerScreen
import com.l0gic0l.chances.tools.TeamsScreen
import com.l0gic0l.chances.tools.RpsScreen
import com.l0gic0l.chances.tools.StrawsScreen
import com.l0gic0l.chances.tools.Tool
import com.l0gic0l.chances.tools.WheelScreen
import com.l0gic0l.chances.ui.adaptive.Fold
import com.l0gic0l.chances.ui.adaptive.LocalFold
import com.l0gic0l.chances.ui.adaptive.LocalScreenSettled
import com.l0gic0l.chances.ui.adaptive.rememberFold
import com.l0gic0l.chances.ui.expressive.TabPages
import com.l0gic0l.chances.ui.motion.AnimationSpeed
import com.l0gic0l.chances.ui.motion.notesTouch
import com.l0gic0l.chances.ui.motion.rememberPaneMotion
import com.l0gic0l.chances.ui.motion.roundedWhileMoving
import com.l0gic0l.chances.ui.settings.SettingsScreen
import com.l0gic0l.chances.ui.theme.ChancesTheme
import com.l0gic0l.chances.ui.theme.LocalDark
import kotlinx.coroutines.launch

private enum class Section(val label: String, val icon: ImageVector) {
    Play("Play", Icons.Rounded.AutoAwesomeMosaic),
    History("History", Icons.Rounded.History),
    Settings("Settings", Icons.Rounded.Settings),
}

/** The whole app in the look chosen in Settings. */
@Composable
fun ChancesApp(vm: ChancesViewModel, fold: Fold = rememberFold()) {
    val prefs = vm.look
    SideEffect { AnimationSpeed.user = prefs.motionSpeed.factor }
    ChancesTheme(prefs) {
        SystemBarIcons()
        CompositionLocalProvider(LocalFold provides fold) { AppShell(vm) }
    }
}

/** Android picks the color of the icons in its bars by its own theme, which is not always the app's. */
@Composable
private fun SystemBarIcons() {
    val view = LocalView.current
    val dark = LocalDark.current
    val activity = LocalActivity.current
    LaunchedEffect(activity, dark) {
        val window = activity?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).run { isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark }
    }
}

@Composable
private fun AppShell(vm: ChancesViewModel) {
    var section by rememberSaveable { mutableStateOf(Section.Play) }
    /** The page of Settings that is open, if any. */
    var settingsPage by rememberSaveable { mutableStateOf<String?>(null) }
    val holder = rememberSaveableStateHolder()
    BackHandler(section != Section.Play) { section = Section.Play }
    LaunchedEffect(vm.asked) { if (vm.asked != null) section = Section.Play }
    NavigationSuiteScaffold(
        navigationSuiteItems = {
            Section.entries.forEach {
                item(
                    selected = section == it,
                    onClick = {
                        // Settings, touched again, goes back to its list of pages.
                        if (section == it) settingsPage = null
                        section = it
                    },
                    icon = { Icon(it.icon, null) },
                    label = { Text(it.label) },
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        TabPages(section.ordinal) { at ->
            val s = Section.entries[at]
            CompositionLocalProvider(LocalScreenSettled provides !transition.isRunning) {
                holder.SaveableStateProvider(s.name) {
                    when (s) {
                        Section.Play -> PlayPane(vm)
                        Section.History -> HistoryScreen(vm)
                        Section.Settings -> SettingsScreen(vm.look, vm::changeLook, settingsPage, { settingsPage = it })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun PlayPane(vm: ChancesViewModel) {
    val navigator = rememberListDetailPaneScaffoldNavigator<String>()
    val scope = rememberCoroutineScope()
    val motion = rememberPaneMotion()
    // On a folded phone the gallery and the tool take turns; unfolded they lie side by side and only the tool changes.
    val oneAtATime = navigator.scaffoldDirective.maxHorizontalPartitions == 1
    val open = Tool.byId(navigator.currentDestination?.contentKey)
    // Going back, the tool stays drawn until it has shrunk away.
    var last by remember { mutableStateOf(open) }
    if (open != null) last = open
    LaunchedEffect(vm.asked) { vm.asked?.let { if (it != open) navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, it.id) } }
    NavigableListDetailPaneScaffold(
        navigator = navigator,
        listPane = {
            val gallery = @Composable { modifier: Modifier ->
                GalleryScreen(
                    selected = open,
                    onSelect = { tool ->
                        scope.launch { navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, tool.id) }
                    },
                    modifier = modifier,
                )
            }
            if (oneAtATime) AnimatedPane(enterTransition = motion.listEnter, exitTransition = motion.listExit) { gallery(Modifier.notesTouch(motion)) }
            else AnimatedPane { gallery(Modifier) }
        },
        detailPane = {
            val detail = @Composable { modifier: Modifier ->
                val tool = if (oneAtATime) last else open
                val singlePane = navigator.scaffoldValue[ListDetailPaneScaffoldRole.List] == PaneAdaptedValue.Hidden
                val onBack: (() -> Unit)? = if (singlePane) {
                    { scope.launch { navigator.navigateBack() } }
                } else null
                val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
                val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
                AnimatedContent(
                    tool,
                    transitionSpec = { (fadeIn(effects) + scaleIn(spatial, 0.95f)) togetherWith fadeOut(effects) },
                    label = "tool",
                    modifier = modifier,
                ) { t ->
                    if (t == null) WelcomePane() else ToolHost(t, vm, onBack)
                }
            }
            if (oneAtATime) AnimatedPane(enterTransition = motion.toolEnter, exitTransition = motion.toolExit) {
                Surface(Modifier.roundedWhileMoving(this, motion), color = MaterialTheme.colorScheme.surface) { detail(Modifier.fillMaxSize()) }
            } else AnimatedPane { detail(Modifier) }
        },
    )
}

@Composable
fun ToolHost(tool: Tool, vm: ChancesViewModel, onBack: (() -> Unit)?) {
    when (tool) {
        Tool.Coin -> CoinScreen(vm, onBack)
        Tool.Dice -> DiceScreen(vm, onBack)
        Tool.Straws -> StrawsScreen(vm, onBack)
        Tool.Wheel -> WheelScreen(vm, onBack)
        Tool.Cards -> CardsScreen(vm, onBack)
        Tool.Number -> NumberScreen(vm, onBack)
        Tool.Oracle -> OracleScreen(vm, onBack)
        Tool.Rps -> RpsScreen(vm, onBack)
        Tool.Picker -> PickerScreen(vm, onBack)
        Tool.Teams -> TeamsScreen(vm, onBack)
    }
}
