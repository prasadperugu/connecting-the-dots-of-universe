package dev.prasad.ctdou.ui.universe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.prasad.ctdou.CtdouApp
import dev.prasad.ctdou.data.repository.MessageRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class UniverseUiState(val message: String = "")

class UniverseViewModel(repository: MessageRepository) : ViewModel() {
    val uiState = repository.observeMessage()
        .map { UniverseUiState(it.text) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UniverseUiState())

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CtdouApp
                UniverseViewModel(app.container.messageRepository)
            }
        }
    }
}