
package com.example.proceduralworld.viewmodel

import androidx.lifecycle.ViewModel
import com.example.proceduralworld.save.SaveRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class LoginUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val success: Boolean = false
)

class LoginViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState

    fun hasCurrentUser(): Boolean {
        return auth.currentUser != null
    }

    fun login(email: String, password: String) {

        if (email.isBlank() || password.isBlank()) {
            _uiState.value = LoginUiState(
                error = "Preenche o email e a password"
            )
            return
        }

        _uiState.value = LoginUiState(isLoading = true)

        auth.signInWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener {
                _uiState.value = LoginUiState(success = true)
            }
            .addOnFailureListener {
                _uiState.value = LoginUiState(
                    error = "Falhou: ${it.localizedMessage}"
                )
            }
    }

    fun register(email: String, username: String, password: String) {

        if (email.isBlank() || username.isBlank()) {
            _uiState.value = LoginUiState(
                error = "Preenche o email e o nome"
            )
            return
        }

        if (password.length < 6) {
            _uiState.value = LoginUiState(
                error = "A password precisa de pelo menos 6 caracteres"
            )
            return
        }

        _uiState.value = LoginUiState(isLoading = true)

        auth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { result ->

                val uid = result.user?.uid

                if (uid == null) {
                    _uiState.value = LoginUiState(
                        error = "Não foi possível obter o utilizador"
                    )
                    return@addOnSuccessListener
                }

                SaveRepository.createProfile(
                    uid = uid,
                    email = email.trim(),
                    username = username.trim(),
                    onDone = {
                        _uiState.value = LoginUiState(success = true)
                    },
                    onError = {
                        _uiState.value = LoginUiState(
                            error = "Erro ao criar perfil: ${it.localizedMessage}"
                        )
                    }
                )
            }
            .addOnFailureListener {
                _uiState.value = LoginUiState(
                    error = "Falhou: ${it.localizedMessage}"
                )
            }
    }

    fun resetState() {
        _uiState.value = LoginUiState()
    }
}
