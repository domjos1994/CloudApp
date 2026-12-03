package de.domjos.cloudapp2.features.contact.screens

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import de.domjos.cloudapp2.core.ui.extensions.openPhone
import de.domjos.cloudapp2.core.data.repository.ContactRepository
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.ui.extensions.hasEmail
import de.domjos.cloudapp2.core.ui.extensions.hasNavigation
import de.domjos.cloudapp2.core.ui.extensions.hasPhone
import de.domjos.cloudapp2.core.ui.extensions.openEmail
import de.domjos.cloudapp2.core.ui.extensions.openNavigation
import de.domjos.cloudapp2.core.ui.model.CAListItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class ContactViewModel @Inject constructor(
    private val contactRepository: ContactRepository,
    @ApplicationContext
    private val context: Context
): LogViewModel() {
    val groups: StateFlow<Map<Long, Group>>
        field = MutableStateFlow(mapOf<Long, Group>())
    val lists: StateFlow<List<String>>
        field = MutableStateFlow(listOf<String>())
    val filter: StateFlow<Map<String, Int>>
        field = MutableStateFlow(mapOf<String, Int>())
    val contacts: StateFlow<List<CAListItem>>
        field = MutableStateFlow(listOf<CAListItem>())
    private val _group = MutableStateFlow<Group?>(null)
    val canInsert: StateFlow<Boolean>
        field = MutableStateFlow(true)
    val loading: StateFlow<Boolean>
        field = MutableStateFlow(false)

    fun reload() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                groups.value = contactRepository.loadGroups()
                    .associateBy { it.id }

                val filterMap = mutableMapOf<String, Int>()

                contacts.value = contactRepository.loadAllContacts()
                    .filter {
                        if(filterMap.containsKey(groups.value[it.groupId]?.label)) {
                            filterMap[groups.value[it.groupId]?.label ?: ""] = (filterMap[groups.value[it.groupId]?.label]?: 0) + 1
                        } else {
                            filterMap[groups.value[it.groupId]?.label ?: ""] = 1
                        }
                        if(_group.value != null && _group.value!!.id == it.groupId) {
                            true
                        } else {
                            _group.value == null
                        }
                    }
                    .map {
                        it.toListItem()
                    }
                filter.value = filterMap
                lists.value = contactRepository.listCategories()
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun selectGroup(group: Group?) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                _group.value = group
                canInsert.value = groups.value
                    .map { it.value }
                    .find { it.name == group?.name }?.writeContent == 1
                loadAddresses()
            } catch (ex: Exception) {
                printException(ex, this)
            }
        }
    }

    fun loadAddresses() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                val filterMap = mutableMapOf<String, Int>()

                contacts.value = contactRepository.loadAllContacts()
                    .filter {
                        if(filterMap.containsKey(groups.value[it.groupId]?.label)) {
                            filterMap[groups.value[it.groupId]?.label ?: ""] = (filterMap[groups.value[it.groupId]?.label]?: 0) + 1
                        } else {
                            filterMap[groups.value[it.groupId]?.label ?: ""] = 1
                        }
                        if(_group.value != null && _group.value!!.id == it.groupId) {
                            true
                        } else {
                            _group.value == null
                        }
                    }
                    .map {
                        it.toListItem()
                    }
                filter.value = filterMap
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun addOrUpdateAddress(contact: Contact) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                contactRepository.insertOrUpdateContact(contact)
                contactRepository.loadContacts(_group.value?.id ?: 0)
                loadAddresses()
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun copyContact(contact: Contact): Contact {
        return contactRepository.copyContact(contact)
    }

    fun deleteAddress(contact: Contact) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                contact.groupId = _group.value?.id ?: 0L
                contactRepository.deleteContact(contact)
                contactRepository.loadContacts(_group.value?.id ?: 0)
                loadAddresses()
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun hasAuthentications(): Boolean {
        return contactRepository.getAuthenticationId() != 0L
    }

    fun openPhone(phone: String, toPermissions: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                context.openPhone(phone)
            } catch (_: SecurityException) {
                viewModelScope.launch(Dispatchers.Main) { toPermissions() }
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun hasPhoneFeature(phone: String): Boolean {
        return this.context.hasPhone(phone = phone)
    }

    fun openEmail(email: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                context.openEmail(email)
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun hasEmail(email: String): Boolean {
        return this.context.hasEmail(email)
    }

    fun openNavigation(address: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                context.openNavigation(address)
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun hasNavigation(address: String): Boolean {
        return context.hasNavigation(address)
    }

    fun openChat(contact: Contact, onOpen: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                val token = contactRepository.getOrCreateChat(contact)
                viewModelScope.launch(Dispatchers.Main) {
                    onOpen(token)
                }
            } catch (ex: Exception) {
                printException(ex, this)
                onOpen("")
            } finally {
                loading.value = false
            }
        }
    }

    private fun Contact.toListItem(): CAListItem {
        val c = this
        var group: Group? = null
        if(groups.value.containsKey(this.groupId)) {
            group = groups.value[this.groupId]
        }

        return CAListItem(
            this.id.toString(),
            "${this.givenName} ${this.familyName}".trim(),
            group?.label ?: "",
            icon = if(this.photo == null) Icons.Default.AccountCircle else null
        ).apply {
            data = c
            imgArray = c.photo
        }
    }
}