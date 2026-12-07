package com.p4mindset.tutorials.presentation.login

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.p4mindset.tutorials.api.LoginRequest
import com.p4mindset.tutorials.api.RetrofitClient
import com.p4mindset.tutorials.auth.SessionManager
import com.p4mindset.tutorials.utils.NetworkUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class LoginUiState {
    object Idle : LoginUiState()
    object Loading : LoginUiState()
    data class Success(val userName: String) : LoginUiState()
    data class Error(val message: String) : LoginUiState()
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableLiveData<LoginUiState>(LoginUiState.Idle)
    val uiState: LiveData<LoginUiState> = _uiState

    private val sessionManager = SessionManager(context)

    fun login(username: String, password: String) {
        if (username.isEmpty() || password.isEmpty()) {
            _uiState.value = LoginUiState.Error("Please enter username and password")
            return
        }

        if (!NetworkUtils.isNetworkAvailable(context)) {
            _uiState.value = LoginUiState.Error("No internet connection. Login requires network access.")
            return
        }

        viewModelScope.launch {
            _uiState.value = LoginUiState.Loading

            try {
                val response = RetrofitClient.apiService.login(LoginRequest(username, password))

                if (response.isSuccessful && response.body() != null) {
                    val loginResponse = response.body()!!

                    sessionManager.saveAuthToken(loginResponse.accessToken)
                    sessionManager.saveUserData(loginResponse.user)
                    RetrofitClient.setAuthToken(loginResponse.accessToken)
                    com.p4mindset.tutorials.auth.Access.refresh(context)

                    _uiState.value = LoginUiState.Success(loginResponse.user.fullName)
                } else {
                    val errorMessage = when (response.code()) {
                        401 -> "Invalid username or password"
                        403 -> "Account is inactive"
                        else -> "Login failed. Please try again."
                    }
                    _uiState.value = LoginUiState.Error(errorMessage)
                }
            } catch (e: Exception) {
                _uiState.value = LoginUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun isLoggedIn(): Boolean = sessionManager.isLoggedIn()
}
