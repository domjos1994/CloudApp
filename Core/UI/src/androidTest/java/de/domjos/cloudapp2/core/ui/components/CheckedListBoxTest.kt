/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import junit.framework.TestCase.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CheckedListBoxTest {
    private val item1 = "Test 1"
    private val item2 = "Test 2"
    private val item3 = "Test 3"

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testInitialCheckedListBox() {
        val all = mutableListOf(item1, item2, item3)
        var selected = mutableListOf(item2, item3)

        composeTestRule.setContent {
            this.BuildComponent(
                all,
                selected
            ) { selected = it.toMutableList() }
        }

        this.composeTestRule
            .onNodeWithTag("Check $item2")
            .assertIsOn()

        this.composeTestRule
            .onNodeWithTag("Check $item3")
            .assertIsOn()

        this.composeTestRule
            .onNodeWithTag("Check $item1")
            .assertIsOff()
    }

    @Test
    fun testCheckCheckedListBox() {
        val all = mutableListOf(item1, item2, item3)
        var selected = mutableListOf(item2, item3)

        composeTestRule.setContent {
            this.BuildComponent(
                all,
                selected
            ) { selected = it.toMutableList() }

            assertEquals(2, selected.count())
        }

        this.composeTestRule
            .onNodeWithTag("Check $item1")
            .performClick()

        assertEquals(3, selected.count())
    }

    @Test
    fun testUnCheckCheckedListBox() {
        val all = mutableListOf(item1, item2, item3)
        var selected = mutableListOf(item2, item3)

        composeTestRule.setContent {
            this.BuildComponent(
                all,
                selected
            ) { selected = it.toMutableList() }
        }

        assertEquals(2, selected.count())

        this.composeTestRule
            .onNodeWithTag("Check $item2")
            .performClick()

        assertEquals(1, selected.count())
    }

    @Composable
    private fun BuildComponent(itemList: MutableList<String>, selectedItemList: MutableList<String>, onCheckedChange: (List<String>) -> Unit) {
        CloudAppTheme {
            CACheckedListBox(
                items = itemList,
                checkedItems = selectedItemList,
                onCheckedChange = onCheckedChange,
                onPrint = { it },
                colorForeground = Color.White,
                colorBackground = Color.Blue
            )
        }
    }
}