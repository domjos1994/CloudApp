/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.polls

import de.domjos.cloudapp2.core.rest.model.ocs.Meta
import kotlinx.serialization.Serializable
import lombok.Generated

@Generated
@Serializable
data class OCSPollResponse(
    var ocs: PollResponse
)

@Generated
@Serializable
data class OCSPollsResponse(
    var ocs: PollsResponse
)

@Generated
@Serializable
data class OCSTransferResponse(
    var ocs: TransferResponse
)

@Generated
@Serializable
data class OCSTransfersResponse(
    var ocs: TransfersResponse
)

@Generated
@Serializable
data class TransferResponse(
    var meta: Meta? = null,
    var data: Transfer
)

@Generated
@Serializable
data class TransfersResponse(
    var meta: Meta? = null,
    var data: Transfers
)

@Generated
@Serializable
data class Transfers(
    val transferred: Array<PollData>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Transfers

        if (!transferred.contentEquals(other.transferred)) return false

        return true
    }

    override fun hashCode(): Int {
        return transferred.contentHashCode()
    }
}

@Generated
@Serializable
data class Transfer(
    val transferred: PollData?
)

@Generated
@Serializable
data class PollResponse(
    var meta: Meta? = null,
    var data: PollData
)

@Generated
@Serializable
data class PollsResponse(
    var meta: Meta? = null,
    var data: PollsData
)

@Generated
@Serializable
data class PollsData(
    var polls: Array<Poll>
) {

    @Generated
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as PollsData

        if (!polls.contentEquals(other.polls)) return false

        return true
    }

    @Generated
    override fun hashCode(): Int {
        return polls.contentHashCode()
    }
}

@Generated
@Serializable
data class PollData(
    var poll: Poll,
    var options: Array<Option>?,
    var votes: Array<Vote>?,
    var comments: Array<Comment>?,
    var shares: Array<Share>?
) {

    @Generated
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as PollData

        if (poll != other.poll) return false
        if (!options.contentEquals(other.options)) return false
        if (!votes.contentEquals(other.votes)) return false
        if (!comments.contentEquals(other.comments)) return false
        if (!shares.contentEquals(other.shares)) return false

        return true
    }

    @Generated
    override fun hashCode(): Int {
        var result = poll.hashCode()
        result = 31 * result + options.contentHashCode()
        result = 31 * result + votes.contentHashCode()
        result = 31 * result + comments.contentHashCode()
        result = 31 * result + shares.contentHashCode()
        return result
    }
}

@Generated
@Serializable
data class Poll(
    var id: Long,
    var type: String,
    var votingVariant: String? = "",
    var configuration: Configuration,
    var descriptionSafe: String,
    var owner: Owner,
    var status: Status,
    var currentUserStatus: CurrentUserStatus,
    var permissions: Permissions,
    var pollGroups: Array<String> = arrayOf()
) {
    @Generated
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Poll

        if (id != other.id) return false
        if (type != other.type) return false
        if (votingVariant != other.votingVariant) return false
        if (configuration != other.configuration) return false
        if (descriptionSafe != other.descriptionSafe) return false
        if (owner != other.owner) return false
        if (status != other.status) return false
        if (currentUserStatus != other.currentUserStatus) return false
        if (permissions != other.permissions) return false
        if (!pollGroups.contentEquals(other.pollGroups)) return false

        return true
    }

    @Generated
    override fun hashCode(): Int {
        var result = id.toInt()
        result = 31 * result + type.hashCode()
        result = 31 * result + votingVariant.hashCode()
        result = 31 * result + configuration.hashCode()
        result = 31 * result + descriptionSafe.hashCode()
        result = 31 * result + owner.hashCode()
        result = 31 * result + status.hashCode()
        result = 31 * result + currentUserStatus.hashCode()
        result = 31 * result + permissions.hashCode()
        result = 31 * result + pollGroups.contentHashCode()
        return result
    }
}

@Generated
@Serializable
data class Configuration(
    /**
     * Access: private or open possible
     * private: only the user can access the poll in nextCloud
     * open: all users can access the poll in nextCloud
     */
    var access: String,
    var allowComment: Boolean,
    /**
     * Comments only visible for me and author
     */
    var forceConfidentialComments: Boolean? = false,
    var allowMayBe: Boolean?,
    /**
     * Explicit for no
     */
    var useNo: Boolean,
    var anonymous: Boolean,
    /**
     * allow suggestions
     * allow, disallow
     */
    var allowProposals: String,
    var proposalsExpire: Int,
    var collapseDescription: Boolean? = false,
    var description: String,
    /**
     * End of poll (timestamp)
     */
    var expire: Int,
    /**
     * Activate reminder if end is set
     */
    var autoReminder: Boolean,
    /**
     * user-pref, table-view, list-view
     */
    var forcedDisplayMode: String?,
    var maxVotesPerOption: Int,
    /**
     * If maxVotesPerOption
     * hide not available options
     */
    var hideBookedUp: Boolean,
    /**
     * Type: textPoll
     */
    var maxVotesPerUser: Int,
    /**
     * always, closed, never
     */
    var showResults: String,
    var title: String,
    /**
     * Name of Timezone
     * Type: datePoll
     */
    var timeZoneName: String?
)

@Generated
@Serializable
data class Owner(
    var array: String? = "",
    var categories: Array<String>,
    var desc: String,
    var displayName: String,
    var emailAddress: String,
    var id: String,
    var user: String,
    var isAdmin: Boolean? = false,
    var isGuest: Boolean? = false,
    var isNoUser: Boolean,
    var isUnrestrictedOwner: Boolean? = false,
    var languageCode: String,
    var languageCodeIntl: String? = "",
    var localeCode: String,
    var localeCodeIntl: String? = "",
    var organisation: String,
    var subname: String,
    var subtitle: String,
    var timeZone: String,
    var type: String,
    var userId: String
) {

    @Generated
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Owner

        if (isAdmin != other.isAdmin) return false
        if (isGuest != other.isGuest) return false
        if (isNoUser != other.isNoUser) return false
        if (isUnrestrictedOwner != other.isUnrestrictedOwner) return false
        if (array != other.array) return false
        if (!categories.contentEquals(other.categories)) return false
        if (desc != other.desc) return false
        if (displayName != other.displayName) return false
        if (emailAddress != other.emailAddress) return false
        if (id != other.id) return false
        if (user != other.user) return false
        if (languageCode != other.languageCode) return false
        if (languageCodeIntl != other.languageCodeIntl) return false
        if (localeCode != other.localeCode) return false
        if (localeCodeIntl != other.localeCodeIntl) return false
        if (organisation != other.organisation) return false
        if (subname != other.subname) return false
        if (subtitle != other.subtitle) return false
        if (timeZone != other.timeZone) return false
        if (type != other.type) return false
        if (userId != other.userId) return false

        return true
    }

    @Generated
    override fun hashCode(): Int {
        var result = isAdmin.hashCode()
        result = 31 * result + isGuest.hashCode()
        result = 31 * result + isNoUser.hashCode()
        result = 31 * result + isUnrestrictedOwner.hashCode()
        result = 31 * result + array.hashCode()
        result = 31 * result + categories.contentHashCode()
        result = 31 * result + desc.hashCode()
        result = 31 * result + displayName.hashCode()
        result = 31 * result + emailAddress.hashCode()
        result = 31 * result + id.hashCode()
        result = 31 * result + user.hashCode()
        result = 31 * result + languageCode.hashCode()
        result = 31 * result + languageCodeIntl.hashCode()
        result = 31 * result + localeCode.hashCode()
        result = 31 * result + localeCodeIntl.hashCode()
        result = 31 * result + organisation.hashCode()
        result = 31 * result + subname.hashCode()
        result = 31 * result + subtitle.hashCode()
        result = 31 * result + timeZone.hashCode()
        result = 31 * result + type.hashCode()
        result = 31 * result + userId.hashCode()
        return result
    }
}

@Generated
@Serializable
data class Status(
    var lastInteraction: Long,
    var created: Long,
    var isAnonymous: Boolean? = false,
    var isArchived: Boolean? = false,
    var isExpired: Boolean? = false,
    var isRealAnonymous: Boolean? = false,
    var relevantThreshold: Long,
    var deletionDate: Long? = 0L,
    var archivedDate: Long? = 0L,
    var countParticipants: Int? = 0,
    var maxVotes: Int? = 0,
    var maxOptionVotes: Int? = 0
)

@Serializable
data class CurrentUserStatus(
    var groupInvitations: Array<String>,
    var isInvolved: Boolean,
    var isLocked: Boolean,
    var isLoggedIn: Boolean,
    var isNoUser: Boolean,
    var isOwner: Boolean,
    var orphanedVotes: Int,
    var shareToken: String,
    var userId: String,
    var userRole: String,
    var countVotes: Int,
    var yesVotes: Int,
    var noVotes: Int = 0,
    var maybeVotes: Int = 0,
    var pollGroupUserShares: Array<String> = arrayOf()
) {

    @Generated
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as CurrentUserStatus

        if (isInvolved != other.isInvolved) return false
        if (isLocked != other.isLocked) return false
        if (isLoggedIn != other.isLoggedIn) return false
        if (isNoUser != other.isNoUser) return false
        if (isOwner != other.isOwner) return false
        if (orphanedVotes != other.orphanedVotes) return false
        if (countVotes != other.countVotes) return false
        if (yesVotes != other.yesVotes) return false
        if (noVotes != other.noVotes) return false
        if (maybeVotes != other.maybeVotes) return false
        if (!groupInvitations.contentEquals(other.groupInvitations)) return false
        if (shareToken != other.shareToken) return false
        if (userId != other.userId) return false
        if (userRole != other.userRole) return false
        if (!pollGroupUserShares.contentEquals(other.pollGroupUserShares)) return false

        return true
    }

    @Generated
    override fun hashCode(): Int {
        var result = isInvolved.hashCode()
        result = 31 * result + isLocked.hashCode()
        result = 31 * result + isLoggedIn.hashCode()
        result = 31 * result + isNoUser.hashCode()
        result = 31 * result + isOwner.hashCode()
        result = 31 * result + orphanedVotes
        result = 31 * result + countVotes
        result = 31 * result + yesVotes
        result = 31 * result + noVotes
        result = 31 * result + maybeVotes
        result = 31 * result + groupInvitations.contentHashCode()
        result = 31 * result + shareToken.hashCode()
        result = 31 * result + userId.hashCode()
        result = 31 * result + userRole.hashCode()
        result = 31 * result + pollGroupUserShares.contentHashCode()
        return result
    }
}

@Generated
@Serializable
data class Permissions(
    var addOptions: Boolean,
    var addShares: Boolean? = false,
    var addSharesExternal: Boolean? = false,
    var archive: Boolean,
    var changeForeignVotes: Boolean? = false,
    var changeOwner: Boolean? = false,
    var clone: Boolean? = false,
    var comment: Boolean,
    var confirmOptions: Boolean? = false,
    var deanonymize: Boolean? = false,
    var delete: Boolean,
    var edit: Boolean,
    var reorderOptions: Boolean? = false,
    var seeResults: Boolean,
    var seeUsernames: Boolean,
    var subscribe: Boolean,
    var takeOver: Boolean? = false,
    var view: Boolean,
    var vote: Boolean
)