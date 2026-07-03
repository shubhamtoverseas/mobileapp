package ai.maidmatch.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class OverseasDetailsResponse : BaseModel() {

    @SerialName("id")
    val id: Int? = null

    @SerialName("eregistration_status")
    val eRegistrationStatus: String? = null

    @SerialName("eregistration_file")
    val eRegistrationFile: String? = null

    @SerialName("peos_certification_file")
    val peosCertificationFile: String? = null

    @SerialName("tesda_file")
    val tesdaFile: String? = null

    @SerialName("peos_certification_status")
    val pEOSCertificationStatus: String? = null

    @SerialName("tesda_status")
    val tESDAStatus: String? = null

    @SerialName("eregistration_display_status")
    val eregistrationDisplayStatus: String? = null

    @SerialName("peos_certification_display_status")
    val peosCertificationDisplayStatus: String? = null

    @SerialName("tesda_display_status")
    val tesdaDisplayStatus: String? = null


    /* Indonesian */

    @SerialName("passport_lost_reason")
    val passport_lost_reason: Int? = null

    @SerialName("birth_certificate_status")
    val birth_certificate_status: String? = null

    @SerialName("indonesian_id_status")
    val indonesian_id_status: String? = null

    @SerialName("family_certificate_status")
    val family_certificate_status: String? = null

    @SerialName("education_certificate_status")
    val education_certificate_status: String? = null

    @SerialName("passport_file")
    val passport_file: String? = null

    @SerialName("indonesian_id_file")
    val indonesian_id_file: String? = null

    @SerialName("birth_certificate_file")
    val birth_certificate_file: String? = null

    @SerialName("family_certificate_file")
    val family_certificate_file: String? = null

    @SerialName("education_certificate_file")
    val education_certificate_file: String? = null

    @SerialName("passport_status")
    var passport_status: String? = null

    @SerialName("passport_display_status")
    var passport_display_status: String? = null

    @SerialName("indonesian_id_display_status")
    val indonesian_id_display_status: String? = null

    @SerialName("birth_certificate_display_status")
    val birth_certificate_display_status: String? = null

    @SerialName("family_certificate_display_status")
    val family_certificate_display_status: String? = null

    @SerialName("education_certificate_display_status")
    val education_certificate_display_status: String? = null

    /* Partner Flow*/
    @SerialName("pt_assign_status")
    val pt_assign_status: String? = null

    @SerialName("update_mobile")
    val updateMobile: Int? = null

    @SerialName("medical_status")
    val medical_status: String? = null

    @SerialName("submit_document_status")
    val submit_document_status: String? = null

    @SerialName("submit_document_status_verification")
    val submit_document_status_verification: String? = null

    @SerialName("training_certificate_status")
    val training_certificate_status: String? = null

    @SerialName("training_certificate_status_verification")
    val training_certificate_status_verification: String? = null

    @SerialName("labour_id_status")
    val labour_id_status: String? = null

    @SerialName("labour_id_status_verification")
    val labour_id_status_verification: String? = null

    @SerialName("medical_status_verification")
    val medical_status_verification: String? = null

    @SerialName("nbi_clearance_status_verification")
    val nbi_clearance_status_verification: String? = null

    @SerialName("th_membership_status_verification")
    val th_membership_status_verification: String? = null

    @SerialName("pag_ibig_status_verification")
    val pag_ibig_status_verification: String? = null

    @SerialName("owwa_status_verification")
    val owwa_status_verification: String? = null

    @SerialName("pdos_status_verification")
    val pdos_status_verification: String? = null

    @SerialName("oec_status_verification")
    val oec_status_verification: String? = null

}
