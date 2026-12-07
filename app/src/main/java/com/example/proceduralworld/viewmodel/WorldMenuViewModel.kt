
package com.example.proceduralworld.viewmodel

import androidx.lifecycle.ViewModel
import com.example.proceduralworld.save.SaveRepository
import com.example.proceduralworld.save.WorldInfo
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class WorldMenuUiState(
    val worlds: List<WorldInfo> = emptyList(),
    val status: String = "",
    val isLoading: Boolean = false,
    val isCreating: Boolean = false,
    val error: String? = null,
    val openedWorldId: String? = null,
    val loggedOut: Boolean = false
)

class WorldMenuViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()

    private val _uiState = MutableStateFlow(WorldMenuUiState())
    val uiState: StateFlow<WorldMenuUiState> = _uiState

    fun loadWorlds() {
        val uid = auth.currentUser?.uid ?: return

        _uiState.value = _uiState.value.copy(
            isLoading = true,
            status = "A carregar mundos...",
            error = null
        )

        SaveRepository.getWorlds(
            uid,
            onResult = { worlds ->
                _uiState.value = _uiState.value.copy(
                    worlds = worlds,
                    isLoading = false,
                    status = if (worlds.isEmpty()) {
                        "Ainda não tens mundos."
                    } else {
                        "Tens ${worlds.size} mundo(s)."
                    }
                )
            },
            onError = { exception ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    status = "Erro ao carregar mundos: ${exception.localizedMessage}"
                )
            }
        )
    }

    fun createWorld(name: String, seed: Int?) {
        val uid = auth.currentUser?.uid ?: return

        _uiState.value = _uiState.value.copy(
            isCreating = true,
            status = "A criar mundo...",
            error = null
        )

        SaveRepository.createWorld(
            uid = uid,
            name = name,
            manualSeed = seed,
            onDone = { world ->
                _uiState.value = _uiState.value.copy(
                    isCreating = false,
                    openedWorldId = world.id
                )
            },
            onError = { exception ->
                _uiState.value = _uiState.value.copy(
                    isCreating = false,
                    status = "Erro ao criar mundo: ${exception.localizedMessage}"
                )
            }
        )
    }

    fun logout() {
        auth.signOut()
        _uiState.value = _uiState.value.copy(loggedOut = true)
    }
}
