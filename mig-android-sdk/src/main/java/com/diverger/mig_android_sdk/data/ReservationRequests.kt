package com.diverger.mig_android_sdk.data

import com.google.gson.annotations.SerializedName

/**
 * Body of `POST gaming_space_reserves`. The web gateway accepts exactly these fields
 * (date, user, slot, team, training, times, companion_of); status, QR and loans are set by the server.
 * Null fields are omitted by Gson.
 */
data class NewReservationRequest(
    val date: String,
    val user: String,
    val slot: Int,
    val team: String? = null,
    val training: String? = null,
    val times: List<Map<String, GamingSpaceTimeId>>,
    /** Main reservation when booking the simulator/gaming-zone pair in the same flow. */
    @SerializedName("companion_of") val companionOf: Int? = null,
) {
    companion object {
        fun times(ids: List<Int>) = ids.map { mapOf("gaming_space_times_id" to GamingSpaceTimeId(id = it)) }
    }
}

/** Body of `PATCH gaming_space_reserves/{id}`: the gateway only accepts `qrImage` and `status = cancelled`. */
data class ReservationQrPatch(val qrImage: String)
