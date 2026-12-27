/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests

import de.domjos.cloudapp2.core.rest.base.BasicRequest
import de.domjos.cloudapp2.core.rest.model.holiday.HolidayLocalizedItem
import de.domjos.cloudapp2.core.rest.model.holiday.PublicHolidayItem

class HolidayRequest : BasicRequest(null, "https://openholidaysapi.org/") {


    fun getCountries(): List<HolidayLocalizedItem> {
        val request = buildRequest(
            endPoint = "Countries",
            method = "GET",
            body = null,
            headers = mapOf("accept" to "text/json")
        )

        try {
            if(request != null) {
                val response = super.client.newCall(request).execute()
                if(response.code == 200) {
                    val array = super.json.decodeFromString<Array<HolidayLocalizedItem>>(
                        response.body.string()
                    )
                    return array.toList()
                }
            }
        } catch (_: Exception) {}
        return emptyList()
    }

    fun getLanguages(): List<HolidayLocalizedItem> {
        val request = buildRequest(
            endPoint = "Languages",
            method = "GET",
            body = null,
            headers = mapOf("accept" to "text/json")
        )

        try {
            if(request != null) {
                val response = super.client.newCall(request).execute()
                if(response.code == 200) {
                    val array = super.json.decodeFromString<Array<HolidayLocalizedItem>>(
                        response.body.string()
                    )
                    return array.toList()
                }
            }
        } catch (_: Exception) {}
        return emptyList()
    }

    fun getSubdivisions(countryIsoCode: String): List<HolidayLocalizedItem> {
        val request = buildRequest(
            endPoint = "Subdivisions?countryIsoCode=$countryIsoCode",
            method = "GET",
            body = null,
            headers = mapOf("accept" to "text/json")
        )

        try {
            if(request != null) {
                val response = super.client.newCall(request).execute()
                if(response.code == 200) {
                    val array = super.json.decodeFromString<Array<HolidayLocalizedItem>>(
                        response.body.string()
                    )
                    return array.toList()
                }
            }
        } catch (_: Exception) {}
        return emptyList()
    }

    fun getPublicHolidays(countryIsoCode: String, languageIsoCode: String, validFrom: String, validTo: String): List<PublicHolidayItem> {
        val request = buildRequest(
            endPoint = "PublicHolidays?countryIsoCode=$countryIsoCode&languageIsoCode=$languageIsoCode&validFrom=$validFrom&validTo=$validTo",
            method = "GET",
            body = null,
            headers = mapOf("accept" to "text/json")
        )

        try {
            if(request != null) {
                val response = super.client.newCall(request).execute()
                if(response.code == 200) {
                    val array = super.json.decodeFromString<Array<PublicHolidayItem>>(
                        response.body.string()
                    )
                    return array.toList()
                }
            }
        } catch (_: Exception) {}
        return emptyList()
    }

    fun getHolidays(countryIsoCode: String, subDivisionCode: String, languageIsoCode: String, validFrom: String, validTo: String): List<PublicHolidayItem> {
        val request = buildRequest(
            endPoint = "PublicHolidays?countryIsoCode=$countryIsoCode&subdivisionCode=$subDivisionCode&languageIsoCode=$languageIsoCode&validFrom=$validFrom&validTo=$validTo",
            method = "GET",
            body = null,
            headers = mapOf("accept" to "text/json")
        )

        try {
            if(request != null) {
                val response = super.client.newCall(request).execute()
                if(response.code == 200) {
                    val array = super.json.decodeFromString<Array<PublicHolidayItem>>(
                        response.body.string()
                    )
                    return array.toList()
                }
            }
        } catch (_: Exception) {}
        return emptyList()
    }
}