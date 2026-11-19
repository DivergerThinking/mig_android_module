package com.diverger.mig_android_sdk.data

import com.diverger.mig_android_sdk.auth.SessionProfile
import com.google.gson.annotations.SerializedName

class DuplicateDocumentException : Exception("Document already linked to another user")

data class UserDNIRequest(
    val dni: String,
)

data class SingleUserResponse(val data: UserResponseModel?)

data class UserResponseModel(
    val id: String?,
    val dni: String?,
)

data class TeamResponse(val data: List<Team>)

data class User(
    val id: String,
    val status: String,
    var username: String,
    var email: String,
    var dni: String?,
    @SerializedName("first_name") var firstName: String?,
    @SerializedName("last_name") var lastName: String?,
    val avatar: String?,
    @SerializedName("reserves_allowed") val reservesAllowed: Int = 0,
    var phone: String?,
    var teams: List<Team> = emptyList(),
) {
    companion object {
        /** The web session is the only source of the member identity. */
        fun from(profile: SessionProfile) = User(
            id = profile.id,
            status = profile.status.orEmpty(),
            username = profile.username.orEmpty(),
            email = profile.email.orEmpty(),
            dni = profile.dni,
            firstName = profile.firstName,
            lastName = profile.lastName,
            avatar = profile.avatarId,
            reservesAllowed = profile.reservesAllowed ?: 0,
            phone = profile.phone,
        )
    }
}

data class Team(
    val id: String,
    val name: String?,
    val description: String?,
    val picture: String?,
    @SerializedName("apply_membership") val applyMembership: Boolean?,
    val status: String?,
    val discord: String?,
    @SerializedName("date_edited") val dateEdited: String?,
    val users: List<TeamUser>?,
    val competitions: List<TeamCompetition>?,
)

data class TeamUser(
    @SerializedName("roles") val role: Role?,
    @SerializedName("users_id") val userId: UserId,
)

data class Role(
    val id: String,
    val name: String,
)

data class UserId(
    val id: String,
    val username: String,
    val avatar: String?,
    val email: String?,
)

data class TeamCompetition(
    @SerializedName("competitions_id") val id: String,
)
