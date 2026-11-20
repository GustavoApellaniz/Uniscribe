package com.uniscribe.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.uniscribe.app.data.HistoryItem
import com.uniscribe.app.ui.HistoryViewModel
import com.uniscribe.app.ui.RecordViewModel
import com.uniscribe.app.ui.SessionState
import com.uniscribe.app.ui.screens.HistoryScreen
import com.uniscribe.app.ui.screens.ProcessingScreen
import com.uniscribe.app.ui.screens.RecordScreen
import com.uniscribe.app.ui.screens.ResultScreen
import com.uniscribe.app.ui.theme.UniScribeTheme
import kotlinx.serialization.Serializable

@Serializable
object RecordRoute

@Serializable
object ProcessingRoute

@Serializable
object HistoryRoute

@Serializable
data class ResultRoute(val id: Long)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as UniScribeApplication).container
        setContent {
            UniScribeTheme {
                Surface(Modifier.fillMaxSize()) { AppNavigation(container) }
            }
        }
    }
}

@Composable
private fun AppNavigation(container: AppContainer) {
    val nav = rememberNavController()
    val recordVm: RecordViewModel = viewModel(
        factory = com.uniscribe.app.ui.simpleFactory {
            RecordViewModel(container.recordingController, container.transcription, container.history, container.config)
        },
    )
    val historyVm: HistoryViewModel = viewModel(
        factory = com.uniscribe.app.ui.simpleFactory { HistoryViewModel(container.history) },
    )
    val session by recordVm.state.collectAsStateWithLifecycle()
    val settings by recordVm.settings.collectAsStateWithLifecycle()

    // Drive navigation from the session state machine.
    LaunchedEffect(session) {
        val current = nav.currentBackStackEntry?.destination
        val onProcessing = current?.hasRoute(ProcessingRoute::class) == true
        when (val s = session) {
            SessionState.Processing -> if (!onProcessing) nav.navigate(ProcessingRoute)
            is SessionState.Failed -> if (s.kind != null && !onProcessing) nav.navigate(ProcessingRoute)
            is SessionState.Done -> {
                nav.navigate(ResultRoute(s.historyId)) {
                    popUpTo<RecordRoute>()
                }
                recordVm.consumeDone()
            }
            SessionState.Idle -> if (onProcessing) nav.popBackStack()
            is SessionState.Recording -> Unit
        }
    }

    val bottomBar: @Composable () -> Unit = { BottomBar(nav) }

    NavHost(navController = nav, startDestination = RecordRoute) {
        composable<RecordRoute> {
            RecordScreen(
                state = session,
                settings = settings,
                disclosureAccepted = container.preferences.disclosureAccepted,
                onDisclosureAccepted = { container.preferences.disclosureAccepted = true },
                onStart = recordVm::startRecording,
                onStop = recordVm::stopRecording,
                onDismissError = recordVm::discard,
                bottomBar = bottomBar,
            )
        }
        composable<ProcessingRoute> {
            ProcessingScreen(
                state = session,
                onCancel = recordVm::cancelProcessing,
                onRetry = recordVm::retry,
                onDiscard = recordVm::discard,
            )
        }
        composable<HistoryRoute> {
            val items by historyVm.items.collectAsStateWithLifecycle()
            HistoryScreen(
                items = items,
                onOpen = { nav.navigate(ResultRoute(it)) },
                onDelete = historyVm::delete,
                onDeleteAll = historyVm::deleteAll,
                bottomBar = bottomBar,
            )
        }
        composable<ResultRoute> { entry ->
            val id = entry.toRoute<ResultRoute>().id
            val loaded by produceState<Pair<Boolean, HistoryItem?>>(true to null, id) {
                value = false to container.history.get(id)
            }
            ResultScreen(item = loaded.second, loading = loaded.first, onBack = { nav.popBackStack() })
        }
    }
}

@Composable
private fun BottomBar(nav: NavHostController) {
    val entry by nav.currentBackStackEntryAsState()
    val destination = entry?.destination
    val onRecord = destination?.hasRoute(RecordRoute::class) == true
    NavigationBar {
        NavigationBarItem(
            selected = onRecord,
            onClick = { if (!onRecord) nav.navigate(RecordRoute) { popUpTo<RecordRoute> { inclusive = true } } },
            icon = { Icon(painterResource(R.drawable.ic_stat_mic), contentDescription = null) },
            label = { Text(stringResource(R.string.nav_record)) },
        )
        NavigationBarItem(
            selected = !onRecord,
            onClick = { if (onRecord) nav.navigate(HistoryRoute) },
            icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_history)) },
        )
    }
}
