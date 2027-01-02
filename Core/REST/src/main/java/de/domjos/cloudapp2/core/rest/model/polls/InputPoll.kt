/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.polls

import kotlinx.serialization.Serializable

/**
 * type: datePoll, textPoll
 */
@Serializable
data class InputPoll(var title: String, var type: String)
