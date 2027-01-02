/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.sync

import android.util.Log
import de.domjos.cloudapp2.core.data.repository.Type
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.dav.model.Group as DavGroup
import de.domjos.cloudapp2.core.data.sync.ASyncRepository.SyncState
import de.domjos.cloudapp2.core.data.sync.ASyncRepository.SyncItem
import de.domjos.cloudapp2.core.data.sync.ASyncRepository.StateSyncItem
import de.domjos.cloudapp2.core.dav.CarDav
import de.domjos.cloudapp2.core.dav.model.car.EmailAddress
import de.domjos.cloudapp2.core.dav.model.car.Person
import de.domjos.cloudapp2.core.dav.model.car.PhoneNumber
import de.domjos.cloudapp2.core.dav.model.car.PhoneNumberType
import de.domjos.cloudapp2.core.db.dao.ContactDAO
import de.domjos.cloudapp2.core.db.model.contacts.Address
import de.domjos.cloudapp2.core.dav.model.car.Address as CarAddress
import de.domjos.cloudapp2.core.dav.model.car.AddressType as CarAddressType
import de.domjos.cloudapp2.core.db.model.contacts.AddressType
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.core.db.model.contacts.Email
import de.domjos.cloudapp2.core.db.model.contacts.Phone
import de.domjos.cloudapp2.core.db.model.contacts.PhoneType
import javax.inject.Inject

class ContactSyncRepository @Inject constructor(
    private val authenticationDAO: AuthenticationDAO,
    private val groupDAO: GroupDAO,
    private val contactDAO: ContactDAO
): ASyncRepository {
    private var auth: Authentication? = null
    private var groups: MutableList<Group> = mutableListOf()
    private var deletedGroups: List<Group> = listOf()
    private val contacts: MutableList<Contact> = mutableListOf()
    private val deletedContacts: MutableList<Contact> = mutableListOf()
    private val davGroups: MutableList<DavGroup> = mutableListOf()
    private val people: MutableList<Person> = mutableListOf()

    private lateinit var carDav: CarDav

    override suspend fun loadDatabase(
        onStart: suspend () -> Unit,
        onEnd: suspend () -> Unit,
        onError: suspend (Exception) -> Unit
    ) {
        try {
            onStart()

            this.auth = authenticationDAO.getSelectedItem()

            // load data from database

            if(this.auth != null) {
                val id = this.auth?.id ?: 0L

                this.groups.clear()

                var groups = this.groupDAO.getGroups(id, Type.Contact.toString())
                val contacts = this.contactDAO.getAll(id)
                val groupsToDelete = mutableListOf<Group>()
                groups.forEach { group ->
                    val count = contacts.count { it.groupId == group.id }
                    if(count == 0) {
                        groupsToDelete.add(group)
                    }
                }
                groupsToDelete.forEach {
                    try {
                        groupDAO.delete(it)
                    } catch (_: Exception) {
                        it.deleted = 1
                        groupDAO.update(it)
                    }
                }
                deletedGroups = this.groupDAO.getDeletedGroups(id, Type.Contact.toString())
                groups = this.groupDAO.getGroups(id, Type.Contact.toString())

                this.groups.addAll(groups)
                this.contacts.clear()
                val tmpEmails = contactDAO.getAllWithEmails(id)
                val tmpAddr = contactDAO.getAllWithAddresses(id)
                val tmpPhne = contactDAO.getAllWithPhones(id)
                this.contacts.addAll(contactDAO.getAll(id).map { c ->
                    c.emailAddresses =
                        tmpEmails.filter { it.contact.id == c.id }.flatMap { it.emails }
                    c.addresses = tmpAddr.filter { it.contact.id == c.id }.flatMap { it.addresses }
                    c.phoneNumbers = tmpPhne.filter { it.contact.id == c.id }.flatMap { it.phones }
                    c
                })
                this.deletedContacts.clear()
                this.deletedContacts.addAll(contactDAO.getDeletedItems(id))
            }
            onEnd()
        } catch (ex: Exception) {
            onError(ex)
        }
    }

    override suspend  fun loadServer(
        onStart: suspend () -> Unit,
        onEnd: suspend () -> Unit,
        onUpdate: suspend (Int, Int, String) -> Unit,
        onError: suspend (Exception) -> Unit
    ) {
        try {
            onStart()

            if(this.auth != null) {
                val url = this.auth?.url ?: ""
                val user = this.auth?.userName ?: ""
                val password = this.auth?.password ?: ""

                // initialize cardav-class
                this.carDav = CarDav(url, user, password)

                // load data from server
                this.davGroups.clear()
                this.davGroups.addAll(this.carDav.getGroups())

                this.people.clear()
                var count = 0
                this.davGroups.forEach { addressBook ->
                    val groups = addOrUpdateGroup(
                        addressBook,
                        this.groups,
                        this.groupDAO,
                        replace = {oldId, newId ->
                            this.contactDAO.getAll(this.auth?.id!!).filter { it.groupId == oldId }.forEach {
                                it.groupId = newId
                                this.contactDAO.updateContact(it)
                            }
                        },
                        Type.Contact.toString(),
                        auth?.id ?: 0L
                    )

                    this.groups.clear()
                    this.groups.addAll(groups)

                    val tmp = this.carDav.getContacts(addressBook)
                    tmp.forEach {this.people.add(it)}

                    count++
                    onUpdate(this.davGroups.size, count, addressBook.label)
                }
            }
        } catch (ex: Exception) {
            onError(ex)
        }
    }

    private fun findName(items: List<Group>, c: Contact?): String? {
        return items.find { it.id == c?.groupId }?.name
    }

    override suspend fun sync(
        onStart: suspend () -> Unit,
        onEnd: suspend () -> Unit,
        onState: suspend (SyncState, StateSyncItem, Long) -> Unit,
        onError: suspend (Exception) -> Unit
    ) {
        try {
            onStart()

            if(this.auth == null) {
                onEnd()
                return
            }

            val id = this.auth?.id ?: 0L

            // analyse data
            val items: MutableMap<SyncState, MutableList<SyncItem<Contact, Person>>> = mutableMapOf()
            this.contacts.forEach { contact ->

                val name = this.groups.find { it.id == contact.groupId }?.name ?: ""
                val list = this.davGroups.find { it.name == name }
                if(list == null) {
                    printLog("No group found!")
                    this.addOrAppend(items, SyncState.DeleteOnPhone, SyncItem(contact))
                    return@forEach
                }

                val person = this.people.find { person -> person.uid == contact.uid && contact.uid != "" }
                if(person == null) {

                    // contact is connected by uid
                    if((contact.uid ?: "" ).isEmpty()) {
                        if(list.writeContent) {
                            this.addOrAppend(items, SyncState.InsertOnServer, SyncItem(contact))
                        } else {
                            this.addOrAppend(items, SyncState.NothingToChange, SyncItem(contact))
                        }
                    } else {
                        this.addOrAppend(items, SyncState.DeleteOnPhone, SyncItem(contact))
                    }
                } else {

                    // both exists then check timestamp and data
                    val n = this.groups.find { it.id == (contact.groupId) }?.name ?: ""
                    if((contact.lastUpdatedContactApp ?: -1L) > person.lastUpdated) {
                        if(!this.carDav.checkContact(contactToPerson(contact, n))) {
                            if(list.writeContent) {
                                this.addOrAppend(items, SyncState.UpdateOnServer, SyncItem(contact, person))
                            } else {
                                this.addOrAppend(items, SyncState.NothingToChange, SyncItem(contact, person))
                            }
                        } else {
                            this.addOrAppend(items, SyncState.NothingToChange, SyncItem(contact, person))
                        }
                    } else if((contact.lastUpdatedContactApp ?: -1L) < person.lastUpdated) {
                        if(!this.carDav.checkContact(contactToPerson(contact, n))) {
                            this.addOrAppend(items, SyncState.UpdateOnPhone, SyncItem(contact, person))
                        } else {
                            this.addOrAppend(items, SyncState.NothingToChange, SyncItem(contact, person))
                        }
                    } else {
                        this.addOrAppend(items, SyncState.NothingToChange, SyncItem(contact, person))
                    }
                }
            }

            // insert item if not exists
            this.people.forEach { person ->
                if(person.uid != "") {
                    val contact = this.contacts.find { contact -> person.uid == contact.uid }
                    if(contact == null && this.deletedContacts.find { it.uid == person.uid }==null) {
                        this.addOrAppend(items, SyncState.InsertOnPhone, SyncItem(server = person))
                    }
                }
            }

            // delete on server
            this.deletedContacts.forEach { deletedContact ->
                val name = this.findName(groups, deletedContact) ?: this.findName(deletedGroups, deletedContact)?: ""
                val list = this.davGroups.find { it.name == name }
                if(list != null) {
                    if(list.writeContent) {
                        this.addOrAppend(items, SyncState.DeleteOnServer, SyncItem(deletedContact))
                    } else {
                        this.addOrAppend(items, SyncState.NothingToChange, SyncItem(deletedContact))
                    }
                }
            }

            var text = ""
            items.forEach { (state, items) ->
                text += "=====\n$state:\n=====\n"
                items.forEach { item ->
                    if(item.server != null) {
                        text += "Server: ${item.server?.uid} (${item.server?.firstName} ${item.server?.lastName}), "
                    }
                    text += if(item.database != null) {
                        "Database: ${item.database?.uid} (${item.database?.givenName} ${item.database?.familyName})\n"
                    } else {
                        "\n"
                    }
                }
            }
            printLog(text)

            // now analyzing is finish
            var max = 0L
            items.forEach { (_, entries) -> max += entries.size}
            items.forEach { (key, entries) ->
                entries.forEach { entry ->
                    try {
                        onState(
                            key,
                            StateSyncItem(
                                if(entry.database != null) "${entry.database?.givenName} ${entry.database?.familyName}" else "",
                                if(entry.server != null) "${entry.server?.firstName} ${entry.server?.lastName}" else "",
                            ),
                            max
                        )
                        val name = this.findName(groups, entry.database) ?:
                            this.findName(deletedGroups, entry.database) ?: ""
                        val list = this.davGroups.find { it.name == name || it.name == entry.server?.addressBook }
                        if(list == null) {
                            if(key == SyncState.DeleteOnPhone) {
                                this.contactDAO.deleteContact(entry.database!!)
                                return@forEach
                            }
                            throw Exception("No List found!")
                        }

                        when(key) {
                            SyncState.InsertOnServer -> {
                                if(entry.database != null) {
                                    val n = this.groups.find { it.id == (entry.database?.groupId ?: 0L) }?.name ?: ""
                                    val person = this.carDav.insertContact(list, contactToPerson(entry.database!!, n))
                                    if(person != null) {
                                        entry.database?.uid = person.uid
                                        entry.database?.path = person.path
                                        entry.database?.lastUpdatedContactServer = person.lastUpdated
                                        contactDAO.updateContact(entry.database!!)
                                    }
                                }
                            }
                            SyncState.UpdateOnServer -> {
                                if(entry.database != null) {
                                    val n = this.groups.find { it.id == (entry.database?.groupId ?: 0L) }?.name ?: ""
                                    val person = this.carDav.updateContact(list, contactToPerson(entry.database!!, n))
                                    if(person != null) {
                                        entry.database?.lastUpdatedContactServer = person.lastUpdated
                                        contactDAO.updateContact(entry.database!!)
                                    }
                                }
                            }
                            SyncState.DeleteOnServer -> {
                                if(entry.database != null) {
                                    val contact = entry.database!!
                                    val found = this.people.filter { it.firstName==contact.givenName && it.lastName==contact.familyName }

                                    if(found.count()==1) {
                                        val n = this.groups.find { it.id == (entry.database?.groupId ?: 0L) }?.name ?: ""
                                        val p = contactToPerson(contact, n)
                                        p.path = found[0].path
                                        this.carDav.deleteContact(list, p)
                                    }
                                    this.contactDAO.deleteContact(contact)
                                }
                            }
                            SyncState.InsertOnPhone -> {
                                if(entry.server != null) {
                                    val contact = personToContact(entry.server!!, groups)
                                    contact.authId = id

                                    val found = contacts.find { it.uid == contact.uid }
                                    if(found != null) {
                                        contact.id = found.id
                                        this.contactDAO.updateContact(contact)
                                    } else {
                                        contact.id = this.contactDAO.insertContact(contact)
                                    }
                                    this.updateData(contact)
                                }
                            }
                            SyncState.UpdateOnPhone -> {
                                if(entry.server != null) {
                                    val contact = personToContact(entry.server!!, groups)
                                    contact.id = entry.database?.id ?: 0L
                                    contact.authId = id
                                    this.contactDAO.updateContact(contact)
                                    this.updateData(contact)
                                }
                            }
                            SyncState.DeleteOnPhone -> {
                                this.contactDAO.deleteContact(entry.database!!)
                            }
                            else -> {}
                        }
                    } catch (ex: Exception) {
                        onError(ex)
                    }
                }
            }
        } catch (ex: Exception) {
            onError(ex)
        } finally {
            onEnd()
        }
    }

    private fun updateData(contact: Contact) {
        try {
            contactDAO.deleteAddresses(contact.id.toInt())
            contact.addresses.forEach { address ->
                address.contactId = contact.id
                if(address.id != 0L) {
                    this.contactDAO.updateAddress(address)
                } else {
                    this.contactDAO.insertAddress(address)
                }
            }

            contactDAO.deletePhones(contact.id.toInt())
            contact.phoneNumbers.forEach { phoneNumber ->
                phoneNumber.contactId = contact.id
                if(phoneNumber.id != 0L) {
                    this.contactDAO.updatePhone(phoneNumber)
                } else {
                    this.contactDAO.insertPhone(phoneNumber)
                }
            }

            contactDAO.deleteEmails(contact.id.toInt())
            contact.emailAddresses.forEach { emailAddress ->
                emailAddress.contactId = contact.id
                if(emailAddress.id != 0L) {
                    this.contactDAO.updateEmail(emailAddress)
                } else {
                    this.contactDAO.insertEmail(emailAddress)
                }
            }
        } catch (_: Exception) {}
    }

    private fun addOrAppend(map: MutableMap<SyncState, MutableList<SyncItem<Contact, Person>>>, syncState: SyncState, syncItem: SyncItem<Contact, Person>) {
        if(map.containsKey(syncState)) {
            map[syncState]?.add(syncItem)
        } else {
            map[syncState] = mutableListOf(syncItem)
        }
    }

    companion object {
        fun contactToPerson(contact: Contact, addressBook: String): Person {
            val person = Person(
                uid = contact.uid ?: "",
                prefix = contact.prefix ?: "",
                firstName = contact.givenName,
                lastName = contact.familyName ?: "",
                suffix = contact.suffix ?: "",
                additional = contact.additional ?: "",
                birthDate = contact.birthDay,
                photo = contact.photo,
                path = contact.path ?: "",
                addressBook = addressBook,
            ).apply { categories = contact.categories.toMutableList() }
            contact.addresses.forEach { addr ->
                val address = CarAddress(
                    locality = addr.locality ?: "",
                    postalCode = addr.postalCode ?: "",
                    street = addr.street,
                    region = addr.region ?: "",
                    country = addr.country ?: "",
                    extended = addr.extendedAddress ?: "",
                    postBox = addr.postOfficeAddress ?: ""
                )
                address.addressTypes =
                    addr.types.map { CarAddressType.valueOf(it.name) }
                        .toMutableList()
                person.addresses.add(address)
            }
            contact.emailAddresses.forEach { mail ->
                val email = EmailAddress(
                    mail = mail.value
                )
                person.emailAddresses.add(email)
            }
            contact.phoneNumbers.forEach { phone ->
                val number = PhoneNumber(
                    number = phone.value
                )
                number.phoneNumberTypes =
                    phone.types.map { PhoneNumberType.valueOf(it.name) }
                        .toMutableList()
                person.phoneNumbers.add(number)
            }
            person.organisations = if(contact.organization?.isEmpty() == true)
                mutableListOf()
            else
                contact.organization?.split(",")?.toMutableList() ?: mutableListOf()


            return person
        }

        fun personToContact(person: Person, groups: List<Group>): Contact {
            val id = groups.find { it.name == person.addressBook }?.id ?: 0L
            val contact = Contact(
                id = 0L,
                uid = person.uid,
                path = person.path,
                suffix = person.suffix,
                prefix = person.prefix,
                familyName = person.lastName,
                givenName = person.firstName,
                categories = person.categories,
                additional = person.additional,
                birthDay = person.birthDate,
                organization = person.organisations.joinToString(","),
                photo = person.photo,
                groupId = id,
                contactId = "",
                lastUpdatedContactPhone = -1L,
                lastUpdatedContactServer = person.lastUpdated,
                authId = 0L,
                deleted = 0
            )
            contact.addresses = person.addresses.map { addr ->
                val address = Address(
                    contactId = 0L,
                    uid = person.uid,
                    locality = addr.locality,
                    postalCode = addr.postalCode,
                    street = addr.street,
                    region = addr.region,
                    country = addr.country,
                    extendedAddress = addr.extended,
                    postOfficeAddress = addr.postBox
                )
                addr.addressTypes.forEach { type ->
                    address.types.add(
                        when(type) {
                            CarAddressType.home -> AddressType.home
                            CarAddressType.work -> AddressType.work
                            CarAddressType.parcel -> AddressType.parcel
                            CarAddressType.postal -> AddressType.postal
                            CarAddressType.domestic -> AddressType.domestic
                            CarAddressType.international -> AddressType.international
                        }
                    )
                }
                address
            }
            contact.emailAddresses = person.emailAddresses.map { mail ->
                Email(
                    uid = person.uid,
                    value = mail.mail,
                    contactId = 0L,
                )
            }
            contact.phoneNumbers = person.phoneNumbers.map { phone ->
                val number = Phone(
                    uid = person.uid,
                    value = phone.number,
                    contactId = 0L,
                )
                phone.phoneNumberTypes.forEach { type ->
                    number.types.add(
                        when(type) {
                            PhoneNumberType.FAX -> PhoneType.FAX
                            PhoneNumberType.MSG -> PhoneType.MSG
                            PhoneNumberType.CELL -> PhoneType.CELL
                            PhoneNumberType.HOME -> PhoneType.HOME
                            PhoneNumberType.PREF -> PhoneType.PREF
                            PhoneNumberType.WORK -> PhoneType.WORK
                            PhoneNumberType.VOICE -> PhoneType.VOICE
                        }
                    )
                }
                number
            }
            return contact
        }

        fun uploadContactByFile(data: ByteArray, addressBook: String, authentication: Authentication, groups: List<Group>): List<Contact> {
            // initialize cardav-class
            val auth = authentication
            val carDav = CarDav(
                url = auth.url,
                userName = auth.userName,
                password = auth.password
            )
            val item = carDav
                .getGroups()
                .find { it.label == addressBook }
            if(item != null) {
                val persons = carDav.fileToModels(data, item)
                return persons.map { personToContact(it, groups) }
            }
            return listOf()
        }
    }

    private fun printLog(text: String) {
        Log.d("de.domjos.cloudapp2.sync.4201", text)
    }
}