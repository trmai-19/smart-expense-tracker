package com.smartexpense.android.presentation.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartexpense.android.data.remote.dto.response.AuthResponseDto
import com.smartexpense.android.domain.usecase.auth.LoginUseCase
import com.smartexpense.android.domain.usecase.auth.LoginWithFacebookUseCase
import com.smartexpense.android.domain.usecase.auth.LoginWithGoogleUseCase
import com.smartexpense.android.domain.usecase.auth.RegisterUseCase
import kotlinx.coroutines.launch

class AuthViewModel(
    private val loginUseCase: LoginUseCase,
    private val registerUseCase: RegisterUseCase,
    private val loginWithGoogleUseCase: LoginWithGoogleUseCase,
    private val loginWithFacebookUseCase: LoginWithFacebookUseCase
) : ViewModel() {

    private val _authSuccess = MutableLiveData<AuthResponseDto>()
    val authSuccess: LiveData<AuthResponseDto> get() = _authSuccess

    private val _authError = MutableLiveData<String>()
    val authError: LiveData<String> get() = _authError

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading

    fun login(email: String, password: String) {
        _isLoading.value = true
        viewModelScope.launch {
            val result = loginUseCase.execute(email, password)
            _isLoading.value = false
            result.onSuccess {
                _authSuccess.value = it
            }.onFailure {
                _authError.value = it.message ?: "Lỗi không xác định"
            }
        }
    }

    /** Gửi Google ID token lên server; thành công thì dùng chung luồng authSuccess với đăng nhập thường. */
    fun loginWithGoogle(idToken: String) {
        _isLoading.value = true
        viewModelScope.launch {
            val result = loginWithGoogleUseCase.execute(idToken)
            _isLoading.value = false
            result.onSuccess {
                _authSuccess.value = it
            }.onFailure {
                _authError.value = it.message ?: "Lỗi không xác định"
            }
        }
    }

    /** Gửi Facebook access token lên server; thành công thì dùng chung luồng authSuccess với đăng nhập thường. */
    fun loginWithFacebook(accessToken: String) {
        _isLoading.value = true
        viewModelScope.launch {
            val result = loginWithFacebookUseCase.execute(accessToken)
            _isLoading.value = false
            result.onSuccess {
                _authSuccess.value = it
            }.onFailure {
                _authError.value = it.message ?: "Lỗi không xác định"
            }
        }
    }

    /** Lỗi phát sinh ở bước lấy token từ Google (người dùng huỷ, chưa có tài khoản...). */
    fun showError(message: String) {
        _authError.value = message
    }

    fun register(email: String, password: String, displayName: String) {
        _isLoading.value = true
        viewModelScope.launch {
            val result = registerUseCase.execute(displayName, email, password)
            _isLoading.value = false
            result.onSuccess {
                _authSuccess.value = it
            }.onFailure {
                _authError.value = it.message ?: "Lỗi không xác định"
            }
        }
    }
}
