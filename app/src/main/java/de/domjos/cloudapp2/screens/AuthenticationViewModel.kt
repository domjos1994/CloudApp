package de.domjos.cloudapp2.screens

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.repository.AuthenticationRepository
import de.domjos.cloudapp2.core.data.repository.FileSystemRepository
import de.domjos.cloudapp2.core.db.model.Authentication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.sync.repositories.LocalAccountRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject

@HiltViewModel
class AuthenticationViewModel @Inject constructor(
    private val authenticationRepository: AuthenticationRepository,
    private val fileSystemRepository: FileSystemRepository,
    private val localAccountRepository: LocalAccountRepository
) : ConnectivityViewModel() {
    private val _accountSwitched = MutableSharedFlow<Authentication>()
    val accountSwitched = _accountSwitched.asSharedFlow()
    var uiState: StateFlow<AuthenticationUiState> = authenticationRepository
        .authentications.map<List<Authentication>, AuthenticationUiState> {AuthenticationUiState.Success(data = it)}
        .catch { emit(AuthenticationUiState.Error(it)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AuthenticationUiState.Loading)

    override fun init() {

    }

    fun deleteLocalData(authentication: Authentication) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                fileSystemRepository.deleteAll(authentication)
            } catch (ex: Exception) {
                super.printException(ex, authentication)
            }
        }
    }

    fun checkAuthentications(authentication: Authentication, onFinish: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                checkConnection(authentication) { state, _ ->
                    if(state) {
                        viewModelScope.launch(Dispatchers.IO) {
                            authenticationRepository.check(authentication)
                            _accountSwitched.emit(authentication)
                            onFinish()
                        }
                    } else {
                        super.printMessage(R.string.login_check_url, authentication)
                        onFinish()
                    }
                }
            } catch (ex: Exception) {
                super.printException(ex, authentication)
                onFinish()
            }
        }
    }

    fun insertAuthentication(authentication: Authentication, msg: String, onFinish: (Long) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // select it, if it is the first one
                if(!authenticationRepository.hasAuthentications()) {
                    authentication.selected = true
                }

                // trim url
                trimUrl(authentication)

                val result = authenticationRepository.insert(authenticationRepository.updateServer(authentication, true), msg)
                if(result != "" && result.toLongOrNull() == null) {
                    message.postValue(result)
                } else if(result.toLongOrNull() != null) {
                    val id = result.toLong()
                    authentication.id = id
                    localAccountRepository.insertLocalAccount(authentication)
                    onFinish(id)
                }
            } catch (ex: Exception) {
                super.printException(ex, authentication)
            }
        }
    }

    fun updateAuthentication(authentication: Authentication, msg: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // trim url
                trimUrl(authentication)

                val result = authenticationRepository.update(authenticationRepository.updateServer(authentication, true), msg)
                if(result != "") {
                    message.postValue(result)
                } else {
                    localAccountRepository.updateLocalAccount(authentication)
                }
            } catch (ex: Exception) {
                super.printException(ex, authentication)
            }
        }
    }

    fun deleteAuthentication(authentication: Authentication) {
        viewModelScope.launch {
            try {
                authenticationRepository.delete(authentication)
                localAccountRepository.deleteLocalAccount(authentication)
            } catch (ex: Exception) {
                super.printException(ex, authentication)
            }
        }
    }

    fun checkConnection(authentication: Authentication, onSuccess: (Boolean, Any) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // trim url
                trimUrl(authentication)
                val accounts = authenticationRepository.authentications.firstOrNull()
                val filtered = accounts?.filter { it.title == authentication.title && it.id != authentication.id }
                if(filtered?.isNotEmpty() == true) {
                    onSuccess(false, R.string.validate_auth)
                    return@launch
                }


                if(authentication.url.trim().startsWith("http")) {
                    val user = authenticationRepository.checkConnection(authentication)

                    if(user != null) {
                        authenticationRepository.update(
                            authenticationRepository.updateServer(authentication, true),
                            ""
                        )
                        super.printMessage(R.string.login_check_success, authentication)
                        onSuccess(true, R.string.login_check_success)
                    } else {
                        super.printMessage(R.string.login_check_user, authentication)
                        onSuccess(false, R.string.login_check_user)
                    }
                } else {
                    super.printMessage(R.string.login_check_url, authentication)
                    onSuccess(false, R.string.login_check_url)
                }
            } catch (ex: Exception) {
                onSuccess(false, ex)
            }
        }
    }

    @Suppress("HttpUrlsUsage")
    private fun trimUrl(authentication: Authentication) {
        // add https to url
        if(authentication.url.trim().lowercase().startsWith("http://")) {
            authentication.url = authentication.url.trim().lowercase().replace("http://", "https://")
        }
        if(!authentication.url.trim().lowercase().startsWith("https://")) {
            authentication.url = "https://${authentication.url.trim().lowercase()}"
        }
    }
}

sealed interface AuthenticationUiState {
    data object Loading : AuthenticationUiState
    data class Error(val throwable: Throwable) : AuthenticationUiState
    data class Success(val data: List<Authentication>) : AuthenticationUiState
}