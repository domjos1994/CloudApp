/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.rest.model.polls.Configuration
import de.domjos.cloudapp2.core.rest.model.polls.CurrentUserStatus
import de.domjos.cloudapp2.core.rest.model.polls.Owner
import de.domjos.cloudapp2.core.rest.model.polls.Permissions
import de.domjos.cloudapp2.core.rest.model.polls.Poll
import de.domjos.cloudapp2.core.rest.model.polls.PollData
import de.domjos.cloudapp2.core.rest.model.polls.PollsData
import de.domjos.cloudapp2.core.rest.model.polls.Status
import junit.framework.TestCase.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ModelTest {

    @Test
    fun testPollModel() {
        val configuration1 = Configuration(
            access = "", allowComment = false, allowMayBe = false, allowProposals = "", anonymous = false, autoReminder = false,
            description = "", hideBookedUp = true, expire = 0, forcedDisplayMode = "", maxVotesPerUser = 0, maxVotesPerOption = 0,
            proposalsExpire = 0, showResults = "", title = "", useNo = false, timeZoneName = null
        )
        val configuration2 = configuration1.copy(hideBookedUp = false)
        assertFalse(configuration1 == configuration2)
        assertNotEquals(configuration1.hashCode(), configuration2.hashCode())

        val owner1 = Owner(
            categories = arrayOf(), desc = "", displayName = "", emailAddress = "", id = "", user = "", isNoUser = false,
            languageCode = "", localeCode = "", organisation = "", subname = "", subtitle = "", timeZone = "", type = "", userId = ""
        )
        val owner2 = owner1.copy(user = "1")
        assertFalse(owner1 == owner2)
        assertNotEquals(owner1.hashCode(), owner2.hashCode())

        val currentUserStatus1 = CurrentUserStatus(
            groupInvitations = arrayOf(), isInvolved = false, isLocked = false, isLoggedIn = false, isNoUser = false, isOwner = false,
            orphanedVotes = 0, shareToken = "", userId = "", userRole = "", countVotes = 0, yesVotes = 0
        )
        val currentUserStatus2 = currentUserStatus1.copy(yesVotes = 1)
        assertFalse(currentUserStatus1 == currentUserStatus2)
        assertNotEquals(currentUserStatus1.hashCode(), currentUserStatus2.hashCode())

        val permissions1 = Permissions(
            addOptions = false, addShares = false, addSharesExternal = false, archive = false, comment = false, delete = false, edit = false,
            seeResults = false, seeUsernames = false, subscribe = false, view = false, vote = false
        )
        val permissions2 = permissions1.copy(view = true)
        assertFalse(permissions1 == permissions2)
        assertNotEquals(permissions1.hashCode(), permissions2.hashCode())

        val poll = Poll(id = 0, type = "Text-Poll", descriptionSafe = "",
            configuration = configuration1, owner = owner1,
            status = Status(created = 0, lastInteraction = 0, relevantThreshold = 0),
            currentUserStatus = currentUserStatus1, permissions = permissions1
        )

        val poll2 = poll.copy(id = 1)
        assertFalse(poll == poll2)
        assertNotEquals(poll.hashCode(), poll2.hashCode())

        val pollData1 = PollData(poll = poll, options = arrayOf(), votes = arrayOf(), comments = arrayOf(), shares = arrayOf())
        val pollData2 = PollData(poll = poll2, options = arrayOf(), votes = arrayOf(), comments = arrayOf(), shares = arrayOf())
        assertFalse(pollData1 == pollData2)
        assertNotEquals(pollData1.hashCode(), pollData2.hashCode())

        val pollsData1 = PollsData(polls = arrayOf(poll))
        val pollsData2 = PollsData(polls = arrayOf(poll2))
        assertFalse(pollsData1 == pollsData2)
        assertNotEquals(pollsData1.hashCode(), pollsData2.hashCode())
    }
}