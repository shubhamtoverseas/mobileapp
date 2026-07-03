package ai.maidmatch.models

import kotlinx.serialization.SerialName

import kotlinx.serialization.Serializable

@Serializable
class RolesResponse : BaseModel() {

    var passportNeverApplied: Int? = null

     @SerialName("name")
     var name: String = ""

     @SerialName("description")
     var description: String = ""

     @SerialName("item")
     val item: String? = null

     @SerialName("id")
     var id: Int = 0

     @SerialName("location_id")
     var locationId: String? = null

     @SerialName("job_id")
     var jobId: Int? = null

     @SerialName("image")
     var image: String? = null

     @SerialName("code")
     val code: String? = null

     // ISO-style country code name (e.g. "HK", "MO") sent by the country list; used for the
     // work_country_code_name request field instead of the numeric id.
     @SerialName("country_code_name")
     var countryCodeName: String? = null

     @SerialName("color_image")
     var color_image: String? = null

     @SerialName("selectedId")
     var selectedId: Int? = null

     @SerialName("selectedValue")
     var selectedValue: String? = null

     @SerialName("selectedId2")
     var selectedId2: Int? = null

     @SerialName("errorMessage")
     var errorMessage: String? = null

     @SerialName("branch_name")
     var branchName: String? = null

     @SerialName("branch_display_name")
     var branchDisplayName: String? = null

     @SerialName("branch_address")
     var branchAddress: String? = null

     var itemsSelected: Boolean? = false

    override fun areItemsTheSame(other: BaseModel): Boolean =
        other is RolesResponse && other.id == id

    override fun areContentsTheSame(other: BaseModel): Boolean =
        other is RolesResponse && other.id == id && other.name == name &&
            other.isSelect == isSelect && other.image == image && other.description == description

    fun showName(): String {
//        return if (name.contains("|")) {
//            name.split("|")[0]
//        } else {
           return name
  //      }
    }

    fun showAge(): String {
        return if (name.contains("|")) {
            name.split("|")[1]
        } else {
            ""
        }
    }
    fun getPassportLostReason():Boolean {
        return passportNeverApplied != null && passportNeverApplied == 3
    }
    fun showHideCard(): Boolean {
        return selectedId2 != null && selectedId2 == 5
    }

}
