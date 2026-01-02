package com.finance.manager.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finance.manager.data.local.AuthDataStore
import com.finance.manager.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

// стан авторизації
data class AuthState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false
)

// стан форми логіну
data class LoginFormState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null
)

// стан форми реєстрації
data class RegisterFormState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authDataStore: AuthDataStore,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _authState = MutableStateFlow(AuthState())
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _loginForm = MutableStateFlow(LoginFormState())
    val loginForm: StateFlow<LoginFormState> = _loginForm.asStateFlow()

    private val _registerForm = MutableStateFlow(RegisterFormState())
    val registerForm: StateFlow<RegisterFormState> = _registerForm.asStateFlow()

    // перевірка, чи користувач залогінений
    val isLoggedIn = authDataStore.isLoggedIn

    // === LOGIN ===

    fun onLoginEmailChange(email: String) {
        _loginForm.value = _loginForm.value.copy(
            email = email,
            emailError = null
        )
    }

    fun onLoginPasswordChange(password: String) {
        _loginForm.value = _loginForm.value.copy(
            password = password,
            passwordError = null
        )
    }

    fun login() {
        // валідація
        val emailError = validateEmail(_loginForm.value.email)
        val passwordError = validatePassword(_loginForm.value.password)

        if (emailError != null || passwordError != null) {
            _loginForm.value = _loginForm.value.copy(
                emailError = emailError,
                passwordError = passwordError
            )
            return
        }

        viewModelScope.launch {
            _authState.value = AuthState(isLoading = true)

            try {
                // поки без сервера - просто імітуємо вхід
                delay(1000) // імітація запиту

                // перевіряємо, чи є користувач в локальній БД
                val user = userRepository.getUserByEmail(_loginForm.value.email)

                if (user != null) {
                    // TODO: пізніше додамо перевірку пароля (bcrypt)
                    // зберігаємо дані в datastore
                    authDataStore.saveUserData(
                        userId = user.id,
                        email = user.email,
                        name = user.name
                    )
                    _authState.value = AuthState(isSuccess = true)
                } else {
                    _authState.value = AuthState(error = "Користувача не знайдено")
                }
            } catch (e: Exception) {
                _authState.value = AuthState(error = "Помилка входу: ${e.message}")
            }
        }
    }

    // === REGISTER ===

    fun onRegisterNameChange(name: String) {
        _registerForm.value = _registerForm.value.copy(
            name = name,
            nameError = null
        )
    }

    fun onRegisterEmailChange(email: String) {
        _registerForm.value = _registerForm.value.copy(
            email = email,
            emailError = null
        )
    }

    fun onRegisterPasswordChange(password: String) {
        _registerForm.value = _registerForm.value.copy(
            password = password,
            passwordError = null
        )
    }

    fun onRegisterConfirmPasswordChange(confirmPassword: String) {
        _registerForm.value = _registerForm.value.copy(
            confirmPassword = confirmPassword,
            confirmPasswordError = null
        )
    }

    fun register() {
        // валідація
        val nameError = validateName(_registerForm.value.name)
        val emailError = validateEmail(_registerForm.value.email)
        val passwordError = validatePassword(_registerForm.value.password)
        val confirmPasswordError = validateConfirmPassword(
            _registerForm.value.password,
            _registerForm.value.confirmPassword
        )

        if (nameError != null || emailError != null || passwordError != null || confirmPasswordError != null) {
            _registerForm.value = _registerForm.value.copy(
                nameError = nameError,
                emailError = emailError,
                passwordError = passwordError,
                confirmPasswordError = confirmPasswordError
            )
            return
        }

        viewModelScope.launch {
            _authState.value = AuthState(isLoading = true)

            try {
                // імітація запиту
                delay(1000)

                // перевіряємо, чи є вже такий email
                val existingUser = userRepository.getUserByEmail(_registerForm.value.email)

                if (existingUser != null) {
                    _authState.value = AuthState(error = "Користувач з таким email вже існує")
                    return@launch
                }

                // створюємо користувача (поки без хешування пароля)
                val newUser = com.finance.manager.domain.model.User(
                    name = _registerForm.value.name,
                    email = _registerForm.value.email,
                    passwordHash = _registerForm.value.password // TODO: хешувати в ШАГ 14
                )

                val userId = userRepository.addUser(newUser)

                // зберігаємо дані в datastore
                authDataStore.saveUserData(
                    userId = userId,
                    email = newUser.email,
                    name = newUser.name
                )

                _authState.value = AuthState(isSuccess = true)
            } catch (e: Exception) {
                _authState.value = AuthState(error = "Помилка реєстрації: ${e.message}")
            }
        }
    }

    // === ВАЛІДАЦІЯ ===

    private fun validateEmail(email: String): String? {
        return when {
            email.isBlank() -> "Email не може бути порожнім"
            !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Невірний формат email"
            else -> null
        }
    }

    private fun validatePassword(password: String): String? {
        return when {
            password.isBlank() -> "Пароль не може бути порожнім"
            password.length < 6 -> "Пароль має бути мінімум 6 символів"
            else -> null
        }
    }

    private fun validateName(name: String): String? {
        return when {
            name.isBlank() -> "Ім'я не може бути порожнім"
            name.length < 2 -> "Ім'я має бути мінімум 2 символи"
            else -> null
        }
    }

    private fun validateConfirmPassword(password: String, confirmPassword: String): String? {
        return when {
            confirmPassword.isBlank() -> "Підтвердіть пароль"
            password != confirmPassword -> "Паролі не співпадають"
            else -> null
        }
    }

    // скидання стану
    fun resetAuthState() {
        _authState.value = AuthState()
    }

    // вихід
    fun logout() {
        viewModelScope.launch {
            authDataStore.logout()
        }
    }
}
