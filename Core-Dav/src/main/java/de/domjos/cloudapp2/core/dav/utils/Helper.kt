@file:Suppress("HttpUrlsUsage")

package de.domjos.cloudapp2.core.dav.utils

import android.util.Log
import net.fortuna.ical4j.data.CalendarOutputter
import net.fortuna.ical4j.model.Calendar
import net.fortuna.ical4j.model.Component
import net.fortuna.ical4j.model.DateTime
import net.fortuna.ical4j.model.Property
import net.fortuna.ical4j.model.property.DateProperty
import okhttp3.Headers
import java.io.ByteArrayOutputStream
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.Date
import java.util.Locale

class Helper {

    companion object {
        private val formats = listOf("yyyyMMdd'T'HHmmss'Z'", "yyyyMMdd'T'HHmmss", "yyyyMMdd'T'", "yyyyMMdd")

        fun decode(url: String): String {
            return URLDecoder.decode(url.replace("+", " "), StandardCharsets.UTF_8.name())
        }

        fun encode(url: String): String {
            return URLEncoder.encode(url, StandardCharsets.UTF_8.name()).replace("+", " ")
        }

        fun getString(date: Date?): String {
            try {
                if(date == null) {
                    return ""
                }

                return format(formats, date)
            } catch (ex: Exception) {
                Log.e("Error", ex.message, ex)
                return ""
            }
        }

        inline fun <reified T: Property> readPropertyToString(component: Component): String {
            try {
                val name = T::class.simpleName?.uppercase()
                val item = component.getProperty<T>(name)
                if(item != null) {
                    return (item.value)
                }
            } catch (ex: Exception) {
                Log.e("Error", ex.message, ex)
            }
            return ""
        }

        inline fun <reified T: Property> readPropertyToInt(component: Component): Int {
            try {
                val name = T::class.simpleName?.uppercase()
                val item = component.getProperty<T>(name)
                if(item != null) {
                    return item.value.toInt()
                }
            } catch (ex: Exception) {
                Log.e("Error", ex.message, ex)
            }
            return -1
        }

        inline fun <reified  T: Property> readPropertyToDate(
            component: Component,
            noinline onAllDayResolved: ((Boolean) -> Unit)? = null
        ): Date? {
            try {
                val name = T::class.simpleName?.uppercase()
                val item = component.getProperty<DateProperty>(name)
                if (item != null) {
                    val rawDate = item.date ?: return null
                    val hasNoTimeInValue = item.value?.contains("T", ignoreCase = true) == false
                    val isAllDay = rawDate !is DateTime || hasNoTimeInValue

                    onAllDayResolved?.invoke(isAllDay)

                    return if (isAllDay) {
                        val deviceZone = ZoneId.systemDefault()
                        item.value?.let { parseAllDayToDeviceMidnight(it, deviceZone) }
                            ?: utcInstantToDeviceMidnight(rawDate.time, deviceZone)
                    } else {
                        Date(rawDate.time)
                    }
                }
            } catch (ex: Exception) {
                Log.e("Error", ex.message, ex)
            }
            return null
        }

        fun parseAllDayToDeviceMidnight(icalValue: String, zoneId: ZoneId): Date? {
            val datePart = icalValue.trim().take(8)
            if (datePart.length != 8 || !datePart.all { it.isDigit() }) {
                return null
            }
            val localDate = LocalDate.parse(datePart, DateTimeFormatter.BASIC_ISO_DATE)
            return Date.from(localDate.atStartOfDay(zoneId).toInstant())
        }

        fun utcInstantToDeviceMidnight(utcMillis: Long, zoneId: ZoneId): Date {
            val localDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
            return Date.from(localDate.atStartOfDay(zoneId).toInstant())
        }

        inline fun <reified T : Property> readPropertyToDate(
            component: Component,
            key: String? = null,
            noinline onAllDayResolved: ((Boolean) -> Unit)? = null
        ): Date? {
            try {
                val name = key ?: T::class.simpleName?.uppercase()
                val item = component.getProperty<DateProperty>(name)
                if (item != null) {
                    val rawDate = item.date ?: return null
                    val hasNoTimeInValue = item.value?.contains("T", ignoreCase = true) == false
                    val isAllDay = rawDate !is DateTime || hasNoTimeInValue

                    onAllDayResolved?.invoke(isAllDay)

                    return if (isAllDay) {
                        val deviceZone = ZoneId.systemDefault()
                        item.value?.let { parseAllDayToDeviceMidnight(it, deviceZone) }
                            ?: utcInstantToDeviceMidnight(rawDate.time, deviceZone)
                    } else {
                        Date(rawDate.time)
                    }
                }
            } catch (ex: Exception) {
                Log.e("Error", ex.message, ex)
            }
            return null
        }


        fun buildHeaders(userName: String, password: String): Headers {
            val builder = Headers.Builder()
            builder.add("Authorization",
                "Basic " + Base64.getEncoder().encodeToString(
                    "${userName}:${password}".toByteArray()
                )
            )
            return builder.build()
        }

        fun getData(calendar: Calendar): ByteArray {
            val fOut = ByteArrayOutputStream()
            val output = CalendarOutputter()
            output.isValidating = false
            output.output(calendar, fOut)
            val result = fOut.toByteArray()
            fOut.close()
            return result
        }

        fun format(formats: List<String>, value: String): Date? {
            var result: Date? = null
            try {
                if(value.endsWith("Z") && value.contains("T")) {
                    val format = SimpleDateFormat(formats[0], Locale.getDefault())
                    result = format.parse(value)
                } else if(value.contains("T") && value.endsWith("T")) {
                    val format = SimpleDateFormat(formats[2], Locale.getDefault())
                    result = format.parse(value)
                } else if(value.contains("T")) {
                    val format = SimpleDateFormat(formats[1], Locale.getDefault())
                    result = format.parse(value)
                } else {
                    val format = SimpleDateFormat(formats[3], Locale.getDefault())
                    result = format.parse(value)
                }
            } catch (ex: Exception) {
                Log.e("Error", ex.message, ex)
            }
            return result
        }

        fun format(formats: List<String>, value: Date): String {
            var result = ""
            var i = 0
            while (result.isEmpty()) {
                try {
                    if(i < formats.size) {
                        val format = SimpleDateFormat(formats[i], Locale.getDefault())
                        result = format.format(value)
                    } else {
                        return ""
                    }
                } catch (ex: Exception) {
                    Log.e("Error", ex.message, ex)
                }
                i++
            }
            return result
        }
    }
}

fun String.toBaseUrl(): String {
    var http = false
    var https = false
    var withOutProtocol = this

    if(this.startsWith("http://")) {
        http = true
        withOutProtocol = withOutProtocol.replace("http://", "")
    }
    if(this.startsWith("https://")) {
        https = true
        withOutProtocol = withOutProtocol.replace("https://", "")
    }

    val baseUrl = withOutProtocol.split("/")[0]

    if(http) {
        return "http://$baseUrl"
    }
    if(https) {
        return "https://$baseUrl"
    }
    return baseUrl
}