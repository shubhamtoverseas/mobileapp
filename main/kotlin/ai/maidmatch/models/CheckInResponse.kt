package ai.maidmatch.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CheckInResponse(

    @SerialName("worker_id")
    val workerId: Int,

    @SerialName("user_id")
    val userId: Int,

    @SerialName("branch_id")
    val branchId: Int,

    @SerialName("qr_id")
    val qrId: Int,

    @SerialName("checkin_at")
    val checkInAt: String,

    val status: String,

    @SerialName("valid_until")
    val validUntil: String,

    val id: Int,

    // 🔹 OPTIONAL FIELDS (fixes crash)
    @SerialName("branch_name")
    val branchName: String? = null,

    @SerialName("branch_address")
    val branchAddress: String? = null,

    @SerialName("agency_name")
    val agencyName: String? = null
)
