/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest

/**
 * This is a wrapper for the Exception Object in the REST-API.
 * @param msg Message to show
 * @param status HTTP-Status
 * @param name Name of Exception
 */
data class RESTException(val msg: String, val status: Int, val name: String): Exception(msg)
