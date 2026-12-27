package com.alvarogg.bip.feature.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarogg.bip.core.domain.repository.FavoritesRepository
import com.alvarogg.bip.core.model.FavoriteStop
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The saved stops. They come from the device, so the list works without a connection. */
@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val repository: FavoritesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FavoritesUiState())
    val uiState: StateFlow<FavoritesUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    init {
        observeFavorites()
    }

    fun onRetry() = observeFavorites()

    /** Removes at once; [onUndoRemove] can bring it back while the snackbar is up. */
    fun onRemove(favorite: FavoriteStop) {
        viewModelScope.launch {
            repository.remove(favorite.stop.id)
            _uiState.update { it.copy(removed = favorite) }
        }
    }

    /** Saves the stop again with its original date, so it goes back to its place in the list. */
    fun onUndoRemove() {
        val removed = _uiState.value.removed ?: return
        _uiState.update { it.copy(removed = null) }
        viewModelScope.launch { repository.save(removed) }
    }

    /** The snackbar went away without undoing. */
    fun onRemovedShown() = _uiState.update { it.copy(removed = null) }

    private fun observeFavorites() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            repository.observeFavorites()
                .catch { show(FavoritesContent.Error) }
                .collect { show(if (it.isEmpty()) FavoritesContent.Empty else FavoritesContent.Success(it)) }
        }
    }

    private fun show(content: FavoritesContent) = _uiState.update { it.copy(content = content) }
}
