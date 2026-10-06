package de.domjos.cloudapp2.features.contact.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.ui.extensions.openEvent
import de.domjos.cloudapp2.core.ui.extensions.openPhone
import de.domjos.cloudapp2.core.data.repository.ContactRepository
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.ui.model.CAListItem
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
    val groups: StateFlow<Map<Long, Group>>
        field = MutableStateFlow(mapOf<Long, Group>())
    val filter: StateFlow<Map<String, Int>>
        field = MutableStateFlow(mapOf<String, Int>())
    val contacts: StateFlow<List<CAListItem>>
        field = MutableStateFlow(listOf<CAListItem>())
    private val _group = MutableStateFlow<Group?>(null)
    val canInsert: StateFlow<Boolean>
        field = MutableStateFlow(true)
    val loading: StateFlow<Boolean>
        field = MutableStateFlow(false)

    fun getGroups() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                val lst = LinkedHashMap<Long, Group>()
                contactRepository.loadGroups().forEach {
                    lst[it.id] = it
                }
                groups.value = lst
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
            } finally {
                loading.value = false
            }
        }
    }

    fun loadAddresses() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                val list = LinkedList<CAListItem>()
                val filterMap = mutableMapOf<String, Int>()
                contactRepository.loadGroups().forEach { address ->
                    val items = contactRepository.loadContacts(address.id)
                        .map { it.toListItem() }

                    filterMap[address.label] = items.count()
                    if(_group.value == null) {
                        list.addAll(items)
                    } else if(_group.value?.id == address.id) {
                        list.addAll(items)
                    }
                }

                contacts.value = list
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

    fun openPhone(phone: String, toPermissions: () -> Unit, context: Context) {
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

    fun hasPhoneFeature(context: Context): Boolean {
        return hasPermission(Manifest.permission.CALL_PHONE, context)
    }

    fun openEmail(email: String, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                context.openEvent(email)
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                loading.value = false
            }
        }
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

    @Suppress("SameParameterValue")
    private fun hasPermission(permission: String, context: Context): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun asBitmap(by: ByteArray?): ImageBitmap? {
        try {
            val options = BitmapFactory.Options()
            options.inPreferredConfig = Bitmap.Config.ARGB_8888
            options.inMutable = true

            return if(by != null) {
                BitmapFactory.decodeByteArray(
                    by,
                    0,
                    by.size,
                    options
                )?.asImageBitmap()
            } else { null }
        } catch (_: Exception) {
            return null
        }
    }

    private fun Contact.toListItem(): CAListItem {
        val c = this
        var group: Group? = null
        if(groups.value.containsKey(this.groupId)) {
            group = groups.value[this.groupId]
        }

        val bmp = asBitmap(this.photo)

        return CAListItem(
            this.id.toString(),
            "${this.givenName} ${this.familyName}".trim(),
            group?.label ?: "",
            icon = if(this.photo == null || bmp == null) Icons.Default.AccountCircle else null,
            image = bmp
        ).apply { data = c }
    }
}