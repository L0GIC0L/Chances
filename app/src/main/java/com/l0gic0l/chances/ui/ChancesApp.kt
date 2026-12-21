package com.l0gic0l.chances.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.navigation.NavigableListDetailPaneScaffold
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.tools.CardsScreen
import com.l0gic0l.chances.tools.CoinScreen
import com.l0gic0l.chances.tools.DiceScreen
import com.l0gic0l.chances.tools.NumberScreen
import com.l0gic0l.chances.tools.OracleScreen
import com.l0gic0l.chances.tools.PickerScreen
import com.l0gic0l.chances.tools.RpsScreen
import com.l0gic0l.chances.tools.StrawsScreen
import com.l0gic0l.chances.tools.Tool
import com.l0gic0l.chances.tools.WheelScreen
import kotlinx.coroutines.launch

private enum class Section(val label: String, val icon: ImageVector) {
    Play("Play", Icons.Rounded.AutoAwesomeMosaic),
    History("History", Icons.Rounded.History),
}

@Composable
fun ChancesApp(vm: ChancesViewModel) {
    var section by rememberSaveable { mutableStateOf(Section.Play) }
    val holder = rememberSaveableStateHolder()
    NavigationSuiteScaffold(
        navigationSuiteItems = {
            Section.entries.forEach {
                item(
                    selected = section == it,
                    onClick = { section = it },
                    icon = { Icon(it.icon, null) },
                    label = { Text(it.label) },
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        AnimatedContent(
            section,
            transitionSpec = { (fadeIn(tween(260)) + scaleIn(tween(260), 0.98f)) togetherWith fadeOut(tween(120)) },
            label = "section",
        ) { s ->
            holder.SaveableStateProvider(s.name) {
                when (s) {
                    Section.Play -> PlayPane(vm)
                    Section.History -> HistoryScreen(vm)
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
    NavigableListDetailPaneScaffold(
        navigator = navigator,
        listPane = {
            AnimatedPane {
                GalleryScreen(
                    vm = vm,
                    selected = Tool.byId(navigator.currentDestination?.contentKey),
                    onSelect = { tool ->
                        scope.launch { navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, tool.id) }
                    },
                )
            }
        },
        detailPane = {
            AnimatedPane {
                val tool = Tool.byId(navigator.currentDestination?.contentKey)
                val singlePane = navigator.scaffoldValue[ListDetailPaneScaffoldRole.List] == PaneAdaptedValue.Hidden
                val onBack: (() -> Unit)? = if (singlePane) {
                    { scope.launch { navigator.navigateBack() } }
                } else null
                AnimatedContent(
                    tool,
                    transitionSpec = { (fadeIn(tween(320)) + scaleIn(tween(320), 0.95f)) togetherWith fadeOut(tween(140)) },
                    label = "tool",
                ) { t ->
                    if (t == null) WelcomePane() else ToolHost(t, vm, onBack)
                }
            }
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
    }
}
