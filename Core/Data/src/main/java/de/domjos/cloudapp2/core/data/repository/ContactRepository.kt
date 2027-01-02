package de.domjos.cloudapp2.core.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.ContactDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.core.rest.model.room.RoomInput
import de.domjos.cloudapp2.core.data.repository.Type as GroupType
import de.domjos.cloudapp2.core.rest.model.room.Type
import de.domjos.cloudapp2.core.rest.model.shares.Types
import de.domjos.cloudapp2.core.rest.requests.administration.AutocompleteRequest
import de.domjos.cloudapp2.core.rest.requests.chats.RoomRequest
import kotlinx.coroutines.flow.firstOrNull
import java.util.Date
import javax.inject.Inject

interface ContactRepository {
    val contacts: List<Contact>

    suspend fun changeAccount(authentication: Authentication)
    suspend fun loadGroups(): List<Group>
    fun listCategories(): List<String>
    suspend fun loadContacts(addressBook: Long = 0): List<Contact>
    suspend fun loadAllContacts(): List<Contact>
    suspend fun getOrCreateChat(contact: Contact): String
    fun insertOrUpdateContact(contact: Contact)
    fun copyContact(contact: Contact): Contact
    fun deleteContact(contact: Contact)
    fun getAuthenticationId(): Long
}

class DefaultContactRepository @Inject constructor(
    authenticationDAO: AuthenticationDAO,
    @ApplicationContext
    private val context: Context,
    private val groupDAO: GroupDAO,
    private val contactDAO: ContactDAO
) : ContactRepository {
    private var addressBook: Int = 0
    private var authentication: Authentication? = authenticationDAO.getSelectedItem()
    override var contacts = if(authenticationDAO.getSelectedItem()!=null) {
        contactDAO.getAll(authenticationDAO.getSelectedItem()!!.id)
    } else {
        listOf()
    }
    private var groupLists = mutableListOf<String>()
    private var autocompleteRequest: AutocompleteRequest = AutocompleteRequest(authentication)

    override suspend fun changeAccount(authentication: Authentication) {
        this.authentication = authentication
        groups = null
        this.contacts = contactDAO.getAll(this.authentication!!.id)
        this.autocompleteRequest = AutocompleteRequest(authentication, true)
    }

    companion object {
        private var groups: List<Group>? = null

        fun getGroups(authentication: Authentication?, groupDAO: GroupDAO): List<Group> {
            if(authentication != null) {
                groups = DefaultDavGroupRepository.syncGroupsByDav(authentication, groupDAO, GroupType.Contact)
                return groups!!
            }
            return listOf()
        }
    }

    override suspend fun loadGroups(): List<Group> {
        var groups = getGroups(authentication, groupDAO)
        val contacts = contactDAO.getAll(authentication?.id ?: 0L)

        groups = groups.map { group ->
            group.count = contacts.count { it.groupId == group.id }
            group
        }
        return groups
    }

    override fun listCategories(): List<String> {
        return this.groupLists
    }

    override fun getAuthenticationId(): Long {
        return authentication?.id ?: 0L
    }

    override suspend fun loadContacts(addressBook: Long): List<Contact> {
        this.addressBook = addressBook.toInt()
        val items = try {
            autocompleteRequest.getUsers().firstOrNull() ?: listOf()
        } catch (_: Exception) {
            listOf()
        }
        this.contacts = contactDAO.getAddressBook(addressBook.toInt(), authentication!!.id)
        val phones = contactDAO.getAddressBookWithPhones(addressBook.toInt(), authentication!!.id)
        val addresses = contactDAO.getAddressBookWithAddresses(addressBook.toInt(), authentication!!.id)
        val emails = contactDAO.getAddressBookWithEmails(addressBook.toInt(), authentication!!.id)

        return this.contacts.map { contact ->
            contact.phoneNumbers = phones
                .find { it.contact.uid == contact.uid }
                ?.phones ?: listOf()
            contact.addresses = addresses
                .find { it.contact.uid == contact.uid }
                ?.addresses ?: listOf()
            contact.emailAddresses = emails
                .find { it.contact.uid == contact.uid }
                ?.emails ?: listOf()

            contact.contactToChat = items.any { it.label == contact.familyName }

            contact
        }
    }

    override suspend fun loadAllContacts(): List<Contact> {
        val items = try {
            autocompleteRequest.getUsers().firstOrNull() ?: listOf()
        } catch (_: Exception) {
            listOf()
        }
        this.contacts = contactDAO.getAll(authentication!!.id)
        val phones = contactDAO.getAllWithPhones(authentication!!.id)
        val addresses = contactDAO.getAllWithAddresses(authentication!!.id)
        val emails = contactDAO.getAllWithEmails(authentication!!.id)

        this.groupLists.clear()
        return this.contacts.map { contact ->
            contact.phoneNumbers = phones
                .find { it.contact.uid == contact.uid }
                ?.phones ?: listOf()
            contact.addresses = addresses
                .find { it.contact.uid == contact.uid }
                ?.addresses ?: listOf()
            contact.emailAddresses = emails
                .find { it.contact.uid == contact.uid }
                ?.emails ?: listOf()


            contact.categories.forEach { category ->
                if(!this.groupLists.contains(category)) this.groupLists.add(category)
            }
            contact.contactToChat = items.any { it.label == contact.familyName }
            contact
        }
    }

    override suspend fun getOrCreateChat(contact: Contact): String {
        try {
            val request = RoomRequest(context, this.authentication)
            val rooms = request.getRooms().firstOrNull() ?: listOf()
            var fRooms = rooms.filter {
                it.type == Type.OneToOne.value &&
                        it.name == contact.familyName

            }
            if(fRooms.isNotEmpty()) {
                return fRooms[0].token
            } else {
                val roomInput = RoomInput(
                    roomType = Types.User.value,
                    invite = contact.familyName ?: "",
                    roomName = contact.familyName
                )
                request.addRoom(roomInput)
                fRooms = request.getRooms().firstOrNull()?.filter {
                    it.type == Types.toInt(Types.User) &&
                            it.name == contact.familyName

                } ?: listOf()
                return if(fRooms.isNotEmpty()) {
                    fRooms[0].token
                } else {
                    ""
                }
            }
        } catch (_: Exception) {
            return ""
        }
    }

    override fun insertOrUpdateContact(contact: Contact) {
        contact.authId = authentication!!.id
        contact.lastUpdatedContactApp = Date().time

        var id = contact.id
        try {
            if(this.authentication != null && id != 0L) {
                val tmp = this.contactDAO.getAll(this.authentication!!.id, id.toInt())
                if(tmp != null) {
                    contact.contactId = tmp.contactId
                    contact.lastUpdatedContactPhone = tmp.lastUpdatedContactPhone
                }
                contactDAO.deleteAddresses(id.toInt())
                contactDAO.deleteEmails(id.toInt())
                contactDAO.deletePhones(id.toInt())
                contactDAO.deleteContact(id)
            }
        } catch (_: Exception) {}

        id = this.insertOrUpdate(contact)

        for(i in contact.addresses.indices) {
            contact.addresses[i].contactId = id
            contact.addresses[i].id = contactDAO.insertAddress(contact.addresses[i])
        }
        for(i in contact.phoneNumbers.indices) {
            contact.phoneNumbers[i].contactId = id
            contact.phoneNumbers[i].id = contactDAO.insertPhone(contact.phoneNumbers[i])
        }
        for(i in contact.emailAddresses.indices) {
            contact.emailAddresses[i].contactId = id
            contact.emailAddresses[i].id = contactDAO.insertEmail(contact.emailAddresses[i])
        }
    }

    private fun insertOrUpdate(contact: Contact): Long {
        if(contact.id > 0L) {
            val group = groups?.find { it.id == contact.groupId }
            if(group != null) {
                if(contact.path != null) {
                    if(!contact.path!!.startsWith(group.path) && contact.path!!.isNotEmpty()) {
                        val tmpContact = contact.copy(
                            id = 0L,
                            uid = "",
                            path = "",
                            contactId = "",
                            lastUpdatedContactServer = -1L
                        )
                        this.contactDAO.deleteContact(contact.id)
                        return this.contactDAO.insertContact(tmpContact)
                    }
                }
            }
            this.contactDAO.updateContact(contact)
            return contact.id
        } else {
            return this.contactDAO.insertContact(contact)
        }
    }

    override fun copyContact(contact: Contact): Contact {
        val item = contact.copy()
        item.id = 0L
        item.uid = ""
        item.contactId = null
        item.path = ""
        item.lastUpdatedContactPhone = -1L
        item.lastUpdatedContactApp = System.currentTimeMillis()
        item.lastUpdatedContactServer = -1L
        item.emailAddresses = contact.emailAddresses.map {
            it.id = 0L
            it.contactId = 0L
            it.uid = ""
            it
        }
        item.addresses = contact.addresses.map {
            it.id = 0L
            it.contactId = 0L
            it.uid = ""
            it
        }
        item.phoneNumbers = contact.phoneNumbers.map {
            it.id = 0L
            it.contactId = 0L
            it.uid = ""
            it
        }
        return item
    }

    override fun deleteContact(contact: Contact) {
        this.contactDAO.deleteContact(contact.id)
    }
}