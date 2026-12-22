package com.sefameert.darkexcept

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sefameert.darkexcept.ui.AppsScreen
import com.sefameert.darkexcept.ui.HomeScreen
import com.sefameert.darkexcept.ui.components.AppErrorDialog
import com.sefameert.darkexcept.ui.components.titleRes
import com.sefameert.darkexcept.ui.theme.DarkExceptTheme

class MainActivity : ComponentActivity() {
    private val viewModel: DarkExceptViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DarkExceptTheme {
                DarkExceptApp(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onForeground()
    }
}

private enum class AppScreen { HOME, APPS }

@Composable
private fun DarkExceptApp(viewModel: DarkExceptViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var screen by rememberSaveable { mutableStateOf(AppScreen.HOME) }

    LaunchedEffect(viewModel) {
        viewModel.snackbar.collect { error ->
            snackbarHostState.showSnackbar(context.getString(error.kind.titleRes()))
        }
    }

    BackHandler(enabled = screen != AppScreen.HOME) {
        screen = AppScreen.HOME
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            when (screen) {
                AppScreen.HOME -> HomeScreen(
                    state = state,
                    onOpenApps = { screen = AppScreen.APPS },
                    onSelectBackend = viewModel::selectBackend,
                    onRetryPrivilege = viewModel::retryPrivilege,
                    onRequestPermission = viewModel::requestShizukuPermission,
                    onForceInvertChange = viewModel::setForceInvertEnabled,
                )

                AppScreen.APPS -> AppsScreen(
                    state = state,
                    onBack = { screen = AppScreen.HOME },
                    onRetrySystemState = viewModel::refreshSystemState,
                    onAppExcludedChange = viewModel::setPackageExcluded,
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
        )
    }

    state.modalError?.let { error ->
        AppErrorDialog(error = error, onDismiss = viewModel::dismissModal)
    }
}
