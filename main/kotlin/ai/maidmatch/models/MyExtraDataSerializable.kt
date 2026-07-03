package ai.maidmatch.models

import kotlinx.serialization.Serializable

@Serializable
data class MyExtraDataSerializable(
    val type: String? = null,
    val roleModel: RolesResponse? = null,
    val listRoles: List<RolesResponse>? = null,
    val data: String = "",
    val valueInt: Int? = null,
    val layout: Int = 0,
    val orientation: Int = 0,
    val layout1: Int = 0,
    val layout2: Int = 0,
    val orientation1: Int = 0,
    val chatType: String = "",    val mediaType: String = "",    val message: String = "",    val fileExtension: String = "",
    val previewUrl: String = "",
    val signedUrl: String = "",
    val contactPath: String = ""
)
