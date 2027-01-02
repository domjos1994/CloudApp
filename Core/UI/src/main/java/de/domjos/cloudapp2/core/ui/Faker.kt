/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

@file:Suppress("unused")

package de.domjos.cloudapp2.core.ui

import androidx.compose.ui.tooling.preview.datasource.LoremIpsum
import kotlin.random.Random

class Faker {

    companion object {
        private const val MAX = 200
        private val random = Random(MAX)

        fun fake(words: Int): String {
            val li = LoremIpsum(words)
            return li.values.toList().firstOrNull() ?: ""
        }

        fun rndInt(): Int {
            return random.nextInt(MAX)
        }

        fun rndLong(): Long {
            return random.nextLong(MAX.toLong())
        }
    }
}