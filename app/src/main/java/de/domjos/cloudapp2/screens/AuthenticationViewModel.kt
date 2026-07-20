package de.domjos.cloudapp2.screens

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject

@HiltViewModel
class AuthenticationViewModel @Inject constructor(
    private val authenticationRepository: AuthenticationRepository,
    private val fileSystemRepository: FileSystemRepository
) : ViewModel() {
    private val _accountSwitched = MutableSharedFlow<Authentication>()
    val accountSwitched = _accountSwitched.asSharedFlow()
    var uiState: StateFlow<AuthenticationUiState> = authenticationRepository
        .authentications.map<List<Authentication>, AuthenticationUiState> {AuthenticationUiState.Success(data = it)}
        .catch { emit(AuthenticationUiState.Error(it)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AuthenticationUiState.Loading)
    var message = MutableLiveData<String?>()
    var resId = MutableLiveData<Int?>()

    fun deleteLocalData(authentication: Authentication) {
        viewModelScope.launch(Dispatchers.IO) {
            fileSystemRepository.deleteAll(authentication)
        }
    }

    fun checkAuthentications(authentication: Authentication) {
        viewModelScope.launch {
            try {
                authenticationRepository.check(authentication)
                _accountSwitched.emit(authentication)
            } catch (ex: Exception) {
                message.postValue(ex.message)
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

                val result = authenticationRepository.insert(authenticationRepository.updateTheme(authentication, true), msg)
                if(result != "" && result.toLongOrNull() == null) {
                    message.postValue(result)
                } else if(result.toLongOrNull() != null) {
                    onFinish(result.toLong())
                }
            } catch (ex: Exception) {
                message.postValue(ex.message)
            }
        }
    }

    fun updateAuthentication(authentication: Authentication, msg: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // trim url
                trimUrl(authentication)

                val result = authenticationRepository.update(authenticationRepository.updateTheme(authentication, true), msg)
                if(result != "") {
                    message.postValue(result)
                }
            } catch (ex: Exception) {
                message.postValue(ex.message)
            }
        }
    }

    fun deleteAuthentication(authentication: Authentication) {
        viewModelScope.launch {
            try {
                authenticationRepository.delete(authentication)
            } catch (ex: Exception) {
                message.postValue(ex.message)
            }
        }
    }

    fun checkConnection(authentication: Authentication, onSuccess: (Boolean, Any) -> Unit, quiet: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // trim url
                trimUrl(authentication)

                if(authentication.url.trim().startsWith("http")) {
                    val user = authenticationRepository.checkConnection(authentication)

                    if(user != null) {
                        viewModelScope.launch(Dispatchers.Main) {
                            if(!quiet) {
                                resId.postValue(R.string.login_check_success)
                            }
                            onSuccess(true, R.string.login_check_success)
                        }
                    } else {
                        viewModelScope.launch(Dispatchers.Main) {
                            if(!quiet) {
                                resId.postValue(R.string.login_check_user)
                            }
                            onSuccess(false, R.string.login_check_user)
                        }
                    }
                } else {
                    viewModelScope.launch(Dispatchers.Main) {
                        if(!quiet) {
                            resId.postValue(R.string.login_check_url)
                        }
                        onSuccess(false, R.string.login_check_url)
                    }
                }
            } catch (ex: Exception) {
                if(!quiet) {
                    message.postValue(ex.message)
                }
                onSuccess(false, ex)
            }
        }
    }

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