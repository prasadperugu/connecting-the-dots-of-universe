package dev.prasad.ctdou.ui.universe

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun UniverseRoute(viewModel: UniverseViewModel = viewModel(factory = UniverseViewModel.Factory)) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    UniverseScreen(uiState)
}

@Composable
fun UniverseScreen(uiState: UniverseUiState) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Box(contentAlignment = Alignment.Center) {
            Text(uiState.message, style = MaterialTheme.typography.headlineLarge)
        }
    }
}