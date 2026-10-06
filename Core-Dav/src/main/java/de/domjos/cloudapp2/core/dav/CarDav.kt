/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.dav

import android.os.Build
import android.util.Log
import com.thegrizzlylabs.sardineandroid.impl.OkHttpSardine
import de.domjos.cloudapp2.core.dav.model.Group
import de.domjos.cloudapp2.core.dav.model.car.Address
import de.domjos.cloudapp2.core.dav.model.car.AddressType
import de.domjos.cloudapp2.core.dav.model.car.EmailAddress
import de.domjos.cloudapp2.core.dav.model.car.Person
import de.domjos.cloudapp2.core.dav.model.car.PhoneNumber
import de.domjos.cloudapp2.core.dav.model.car.PhoneNumberType
import de.domjos.cloudapp2.core.dav.utils.Converter
import ezvcard.Ezvcard
import ezvcard.VCard
import ezvcard.parameter.ImageType
import ezvcard.parameter.TelephoneType
import ezvcard.property.Birthday
import ezvcard.property.Categories
import ezvcard.property.Email
import ezvcard.property.Organization
import ezvcard.property.Photo
import ezvcard.property.Revision
import ezvcard.property.StructuredName
import ezvcard.property.Telephone
import ezvcard.property.Uid
import okhttp3.Headers
import java.io.ByteArrayInputStream
import java.time.LocalDate
import java.time.ZoneId
import java.util.Base64
import java.util.Calendar
import java.util.Date
import java.util.LinkedList
import java.util.UUID

class CarDav(url: String, private val userName: String, private val password: String) : CalDav(url, userName, password, V_CONTACT) {
    private var sardine: OkHttpSardine? = null
    private var basePath = ""

    init {
        this.sardine = OkHttpSardine(this.buildClient())
        this.sardine?.setCredentials(userName, password)
        this.basePath = "${url}/remote.php/dav/addressbooks/users/${userName}"
    }

    @Throws(Exception::class)
    fun getContacts(group: Group): LinkedList<Person> {
        val lst = LinkedList<Person>()

        if(this.sardine != null) {
            try {
                if(this.sardine?.exists(group.path) == true) {
                    this.sardine?.list(group.path)?.drop(1)?.forEach { davResource ->
                        try {
                            val cardPath = "${group.path}/${davResource.name}"

                            val inputStream = this.sardine?.get(cardPath, getHeader())
                            val modified = this.sardine?.list(cardPath, 0)?.firstOrNull()?.modified?.time ?: -1L
                            val tmp = Ezvcard.parse(inputStream).all()
                            tmp.forEach { vCard ->
                                lst.add(this.vcardToContact(vCard, cardPath, group.name, modified))
                            }
                        } catch (ex: Exception) {
                            println(ex.message)
                        }
                    }
                }

            } catch (ex: Exception) {
                Log.e("Error", ex.message, ex)
            }
        }

        return lst
    }

    @Throws(Exception::class)
    fun insertContact(group: Group, person: Person): Person? {
        if(group.writeContent) {
            val uid = UUID.randomUUID().toString()
            person.uid = uid
            val cardPath = "${basePath}/${person.addressBook}/${uid}.vcf"
            this.uploadData(cardPath, person)
            return this.getPersonByPath(
                path = cardPath,
                uid = uid,
                addressBook = person.addressBook ?: ""
            )
        }
        return null
    }

    @Throws(Exception::class)
    fun updateContact(group: Group, person: Person): Person? {
        if(group.writeContent) {
            this.uploadData(person.path!!, person)
            return this.getPersonByPath(
                path = person.path!!,
                uid = person.uid,
                addressBook = person.addressBook ?: ""
            )
        }
        return null
    }

    @Throws(Exception::class)
    fun checkContact(person: Person): Boolean {
        if(person.path?.isEmpty() == true) {
            return false
        }

        val serverPerson = this.getPersonByPath(
            path = person.path ?: "",
            uid = person.uid,
            addressBook = person.addressBook ?: ""
        )
        return if(serverPerson == null) {
            false
        } else {
            serverPerson == person
        }
    }

    @Throws(Exception::class)
    fun deleteContact(group: Group, person: Person) {
        if(this.sardine != null && group.writeContent) {
            this.sardine?.delete(person.path)
        }
    }

    fun fileToModels(data: ByteArray, cm: Group): List<Person> {
        val persons = mutableListOf<Person>()
        val baStream = ByteArrayInputStream(data)
        var vCards: List<VCard>
        baStream.use { stream ->
            vCards = Ezvcard.parse(stream).all()
        }
        vCards.forEach { vCard ->
            persons.add(vcardToContact(vCard, "", cm.name, -1L))
        }
        return persons
    }

    private fun getPersonByPath(path: String, uid: String, addressBook: String): Person? {
        try {
            val serverData = this.sardine?.get(path, getHeader()) ?: return null
            val modified = this.sardine?.list(path, 0)?.firstOrNull()?.modified?.time ?: -1L

            val vCard = Ezvcard.parse(serverData.reader()).all().find { item ->
                item.uid.value == uid
            }
            if (vCard == null) {
                return null
            }
            return this.vcardToContact(
                vCard = vCard,
                path = path,
                addressBook = addressBook,
                modified = modified
            )
        } catch(ex: Exception) {
            Log.e("Error", ex.message, ex)
            return null
        }
    }

    @Throws(Exception::class)
    private fun uploadData(path: String, person: Person) {
        if(this.sardine != null) {
            val data = Ezvcard.write(this.contactToVCard(person)).go().toByteArray()
            this.sardine?.put(path, data)
        }
    }

    private fun vcardToContact(vCard: VCard, path: String, addressBook: String, modified: Long): Person {
        val addresses = LinkedList<Address>()
        if(vCard.addresses != null) {
            vCard.addresses.forEach { address ->
                addresses.add(this.propertyToAddress(address))
            }
        }

        val mails = LinkedList<EmailAddress>()
        if(vCard.emails != null) {
            vCard.emails.forEach { mail ->
                mails.add(this.propertyToMail(mail))
            }
        }

        val phones = LinkedList<PhoneNumber>()
        if(vCard.telephoneNumbers != null) {
            vCard.telephoneNumbers.forEach { phone ->
                phones.add(this.propertyToPhone(phone))
            }
        }

        val birthday = if(vCard.birthday != null ) Converter.temporalToDate(vCard.birthday.date) else null

        val lst = LinkedList<String>()
        vCard.categoriesList.forEach { item ->
            val data = item.values.joinToString(",")
            if(data != "") {
                lst.add(data)
            }
        }

        var photo: ByteArray? = null
        if(vCard.photos.isNotEmpty()) {
            photo = vCard.photos[0].data
        }

        var suffix = ""
        var prefix = ""
        var additional = ""
        var given = ""
        var family = ""
        if(vCard.structuredName != null) {
            suffix =
                if(vCard.structuredName.suffixes!=null) vCard.structuredName.suffixes.joinToString(",") else ""
            prefix =
                if(vCard.structuredName.prefixes!=null) vCard.structuredName.prefixes.joinToString(",") else ""
            additional =
                if(vCard.structuredName.additionalNames!=null) vCard.structuredName.additionalNames.joinToString(",") else ""
            given =
                vCard.structuredName.given ?: ""
            family =
                vCard.structuredName.family ?: ""
        } else if(vCard.formattedName != null) {
            val value = vCard.formattedName.value
            if(value.contains(" ")) {
                given = value.split(" ")[0].trim()
                family = value.replace(given, "").trim()
            } else {
                given = value
            }
        }

        var uid = vCard.uid.value
        if(uid.trim().lowercase().startsWith("http")) {
            val lastPart = uid.split("/")[uid.split("/").size - 1]
            uid = lastPart.replace(".vcf", "")
        }

        val contact = Person(
            uid = uid,
            suffix = suffix,
            firstName = given,
            lastName = family,
            prefix = prefix,
            additional = additional,
            birthDate = birthday,
            photo = photo,
            addressBook = addressBook,
            path = path
        )
        contact.categories = lst
        contact.addresses = addresses
        contact.phoneNumbers = phones
        contact.emailAddresses = mails
        contact.organisations = vCard.organization?.values ?: mutableListOf()
        contact.lastUpdated = if(vCard.revision != null) {
            val rev = Converter.temporalToDate(vCard.revision.value)
            rev?.time ?: modified
        } else {
            modified
        }
        return contact
    }

    private fun contactToVCard(person: Person): VCard {
        val addresses = LinkedList<ezvcard.property.Address>()
        person.addresses.forEach { address ->
            addresses.add(this.addressToProperty(address))
        }

        val mails = LinkedList<Email>()
        person.emailAddresses.forEach { mail ->
            mails.add(this.mailToProperty(mail))
        }

        val phones = LinkedList<Telephone>()
        person.phoneNumbers.forEach { phone ->
            phones.add(this.phoneToProperty(phone))
        }

        val category = Categories()
        person.categories.forEach {
            category.values.add(it)
        }

        val organisation = Organization()
        person.organisations.forEach {
            organisation.values.add(it)
        }

        var birthday: Birthday? = null
        if(person.birthDate!=null) {
            birthday = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                Birthday(
                    LocalDate.ofInstant(
                        person.birthDate!!.toInstant(),
                        ZoneId.systemDefault()
                    )
                )
            } else {
                val cal = Calendar.Builder().setInstant(person.birthDate!!).build()
                Birthday(
                    Converter.calendarToLocalDate(cal)
                )
            }
        }

        val photo = Photo(
            person.photo,
            ImageType.PNG
        )

        val vCard = VCard()
        vCard.uid = Uid(person.uid)
        vCard.birthday = birthday
        vCard.addresses.addAll(addresses)
        vCard.telephoneNumbers.addAll(phones)
        vCard.emails.addAll(mails)
        vCard.categories = category
        vCard.photos.add(photo)
        vCard.structuredName = StructuredName()
        vCard.structuredName.suffixes.addAll(person.suffix.split(" ").toList())
        vCard.structuredName.prefixes.addAll(person.prefix.split(" ").toList())
        vCard.structuredName.family = person.lastName
        vCard.structuredName.given = person.firstName
        vCard.structuredName.additionalNames.addAll(person.additional.split(" ").toList())
        vCard.organization = organisation
        vCard.revision = Revision(Date().toInstant())
        return vCard
    }

    private fun propertyToAddress(property: ezvcard.property.Address) : Address {
        val lst = LinkedList<AddressType>()
        property.types.forEach { type ->
            lst.add(when(type) {
                ezvcard.parameter.AddressType.DOM -> AddressType.domestic
                ezvcard.parameter.AddressType.PARCEL -> AddressType.parcel
                ezvcard.parameter.AddressType.WORK -> AddressType.work
                ezvcard.parameter.AddressType.POSTAL -> AddressType.postal
                ezvcard.parameter.AddressType.INTL -> AddressType.international
                else -> AddressType.home
            })
        }

        val address = Address(
            postBox = property.poBox ?: "",
            extended = property.extendedAddress ?: "",
            street = property.streetAddress ?: "",
            locality = property.locality ?: "",
            region = property.region ?: "",
            postalCode = property.postalCode ?: "",
            country = property.country ?: ""
        )
        address.addressTypes.addAll(lst)
        return address
    }

    private fun addressToProperty(address: Address) : ezvcard.property.Address {
        val lst = LinkedList<ezvcard.parameter.AddressType>()
        address.addressTypes.forEach { type ->
            lst.add(when(type) {
                AddressType.domestic -> ezvcard.parameter.AddressType.DOM
                AddressType.parcel -> ezvcard.parameter.AddressType.PARCEL
                AddressType.work -> ezvcard.parameter.AddressType.WORK
                AddressType.postal -> ezvcard.parameter.AddressType.POSTAL
                AddressType.international -> ezvcard.parameter.AddressType.INTL
                else -> ezvcard.parameter.AddressType.HOME
            })
        }


        val property = ezvcard.property.Address()
        property.poBox = address.postBox
        property.extendedAddress = address.extended
        property.streetAddress = address.street
        property.locality = address.locality
        property.region = address.region
        property.postalCode = address.postalCode
        property.country = address.country
        return property
    }

    private fun propertyToMail(property: Email): EmailAddress {
        return EmailAddress(property.value ?: "")
    }

    private fun mailToProperty(emailAddress: EmailAddress): Email {
        return Email(emailAddress.mail)
    }

    private fun propertyToPhone(property: Telephone): PhoneNumber {
        val lst = LinkedList<PhoneNumberType>()
        property.types.forEach { type ->
            lst.add(when(type.value) {
                TelephoneType.CELL.toString() -> PhoneNumberType.CELL
                TelephoneType.FAX.toString() -> PhoneNumberType.FAX
                TelephoneType.VOICE.toString() -> PhoneNumberType.VOICE
                TelephoneType.WORK.toString() -> PhoneNumberType.WORK
                TelephoneType.MSG.toString() -> PhoneNumberType.MSG
                TelephoneType.PREF.toString() -> PhoneNumberType.PREF
                else -> PhoneNumberType.HOME
            })
        }

        val phoneNumber = PhoneNumber(property.text ?: "")
        phoneNumber.phoneNumberTypes.addAll(lst)
        return phoneNumber
    }

    private fun phoneToProperty(phone: PhoneNumber): Telephone {
        val lst = LinkedList<TelephoneType>()
        phone.phoneNumberTypes.forEach { type ->
            lst.add(when(type) {
                PhoneNumberType.CELL -> TelephoneType.CELL
                PhoneNumberType.FAX -> TelephoneType.FAX
                PhoneNumberType.VOICE -> TelephoneType.VOICE
                PhoneNumberType.WORK -> TelephoneType.WORK
                PhoneNumberType.MSG -> TelephoneType.MSG
                PhoneNumberType.PREF -> TelephoneType.PREF
                else -> TelephoneType.HOME
            })
        }

        return Telephone(phone.number)
    }

    private fun getHeader(): Headers {
        val builder = Headers.Builder()
        builder.add("Authorization",
            "Basic " + Base64.getEncoder().encodeToString(
                "${userName}:${password}".toByteArray()
            )
        )
        return builder.build()
    }
}