package de.domjos.cloudapp2.features.contact.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.ui.extensions.openEvent
import de.domjos.cloudapp2.core.ui.extensions.openPhone
import de.domjos.cloudapp2.core.data.repository.ContactRepository
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import de.domjos.cloudapp2.core.db.model.Group
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.LinkedList
import javax.inject.Inject


@HiltViewModel
class ContactViewModel @Inject constructor(
    private val contactRepository: ContactRepository
): LogViewModel() {
    private val _groups = MutableStateFlow(mapOf<Long, Group>())
    val groups: StateFlow<Map<Long, Group>> get() = _groups
    private val _filter = MutableStateFlow(mapOf<String, Int>())
    val filter: StateFlow<Map<String, Int>> get() = _filter
    private val _contacts = MutableStateFlow(listOf<Contact>())
    val contacts: StateFlow<List<Contact>> get() = _contacts
    private val _group = MutableStateFlow<Group?>(null)
    private val _canInsert = MutableStateFlow(true)
    val canInsert: StateFlow<Boolean> get() = _canInsert
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> get() = _loading

    fun getGroups() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                val lst = LinkedHashMap<Long, Group>()
                contactRepository.loadGroups().forEach {
                    lst[it.id] = it
                }
                _groups.value = lst
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun selectGroup(group: Group?) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                _group.value = group
                _canInsert.value = _groups.value
                    .map { it.value }
                    .find { it.name == group?.name }?.writeContent == 1
                loadAddresses()
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun loadAddresses() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                val list = LinkedList<Contact>()
                val filterMap = mutableMapOf<String, Int>()
                contactRepository.loadGroups().forEach { address ->
                    val items = contactRepository.loadContacts(address.id)
                    filterMap[address.label] = items.count()
                    if(_group.value == null) {
                        list.addAll(items)
                    } else if(_group.value?.id == address.id) {
                        list.addAll(items)
                    }
                }

                _contacts.value = list
                _filter.value = filterMap
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun addOrUpdateAddress(contact: Contact) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                contactRepository.insertOrUpdateContact(contact)
                contactRepository.loadContacts(_group.value?.id ?: 0)
                _contacts.value = contactRepository.contacts
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun deleteAddress(contact: Contact) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                contact.groupId = _group.value?.id ?: 0L
                contactRepository.deleteContact(contact)
                contactRepository.loadContacts(_group.value?.id ?: 0)
                _contacts.value = contactRepository.contacts
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun hasAuthentications(): Boolean {
        return contactRepository.getAuthenticationId() != 0L
    }

    fun openPhone(phone: String, toPermissions: () -> Unit, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                context.openPhone(phone)
            } catch (_: SecurityException) {
                viewModelScope.launch(Dispatchers.Main) { toPermissions() }
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun hasPhoneFeature(context: Context): Boolean {
        return hasPermission(Manifest.permission.CALL_PHONE, context)
    }

    fun openEmail(email: String, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                context.openEvent(email)
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun openChat(contact: Contact, onOpen: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                val token = contactRepository.getOrCreateChat(contact)
                viewModelScope.launch(Dispatchers.Main) {
                    onOpen(token)
                }
            } catch (ex: Exception) {
                printException(ex, this)
                onOpen("")
            } finally {
                _loading.value = false
            }
        }
    }

    @Suppress("SameParameterValue")
    private fun hasPermission(permission: String, context: Context): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
}