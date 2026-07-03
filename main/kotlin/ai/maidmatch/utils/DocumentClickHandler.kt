package ai.maidmatch.utils

import ai.maidmatch.R
import ai.maidmatch.models.DocumentItem
import ai.maidmatch.models.OverseasDetailsResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DocumentColorUtil
import ai.maidmatch.ui.worker.activities.ThankYouOrNextStepActivity
import ai.maidmatch.ui.worker.overseas.MyApplicationActivity
import ai.maidmatch.ui.worker.overseas.OverseasUploadPTActivity
import android.content.Context
import android.content.Intent
import androidx.activity.result.ActivityResultLauncher

class DocumentClickHandler(
    private val context: Context,
    private val resultLauncher: ActivityResultLauncher<Intent>,
    private val overseasObj: OverseasDetailsResponse?,
    private val preDeparture: Boolean,
    private val preDepartureID: Int
) {

    fun handleClick(item: DocumentItem) {
        when (item.title) {
            // Filipino
            context.getString(R.string.e_registration),"E-Registration" -> {
                launch(createIntentForDocument(item, context.getString(R.string.e_registration), Constants.PATH_E_REGISTRATION, Constants.IMAGE_E_REGISTRATION, R.string.e_registration_step))
            }

            context.getString(R.string.peos_certificate),"PEOS Certification" -> {
                launch(createIntentForDocument(item, context.getString(R.string.peos_certificate), Constants.PATH_PEOS, Constants.IMAGE_PEOS, R.string.peos_steps))
            }

            Constants.TITLE_TESDA -> {
                launch(createIntentForDocument(item, context.getString(R.string.tesda), Constants.PATH_TESDA, Constants.IMAGE_TESDA, R.string.tesda_info))
            }

            // Indonesian
            context.getString(R.string.passport) -> {
                when (item.status) {
//                    context.getString(R.string.never_applied_before) -> {
//                        Toast.makeText(context, context.getString(R.string.i_ve_never_applied_for_a_passport_before), Toast.LENGTH_SHORT).show()
//                    }
                    in listOf(
                        context.getString(R.string.never_applied_before),
                        "In Complete",
                        context.getString(R.string.not_uploaded),
                        context.getString(R.string.lost_stolen),
                        context.getString(R.string.expired)
                    ) -> {
                        val intent = Intent(context, MyApplicationActivity::class.java)
                            .putExtra(
                                Constants.INTENT_KEY_DATA,
                                context.getString(R.string.do_you_have_a_valid_passport)
                            )
                        context.startActivity(intent)
                    }
                    else -> {
                        launch(
                            createIntentForDocument(
                                item,
                                context.getString(R.string.passport),
                                Constants.PATH_PASSPORT,
                                Constants.IMAGE_INDONESIAN_PASSPORT,
                                R.string.passport_upload_steps
                            )
                        )
                    }
                }
            }

            context.getString(R.string.indonesian_id) -> {
                launch(createIntentForDocument(item, context.getString(R.string.indonesian_id), Constants.PATH_INDONESIAN_ID, Constants.IMAGE_INDONESIAN_ID, R.string.indonesian_id_upload_steps))
            }

            context.getString(R.string.birth_certificate) -> {
                launch(createIntentForDocument(item, context.getString(R.string.birth_certificate), Constants.PATH_BIRTH_CERTIFICATE, Constants.IMAGE_BIRTH_CERTIFICATE, R.string.indonesian_id_upload_steps))
            }

            context.getString(R.string.family_certificate) -> {
                launch(createIntentForDocument(item, context.getString(R.string.family_certificate), Constants.PATH_FAMILY_CERTIFICATE, Constants.IMAGE_FAMILY_CERTIFICATE, R.string.indonesian_id_upload_steps))
            }

            context.getString(R.string.education_certificate) -> {
                launch(createIntentForDocument(item, context.getString(R.string.education_certificate), Constants.PATH_EDUCATION_CERTIFICATE, Constants.IMAGE_EDUCATION_CERTIFICATE, R.string.indonesian_id_upload_steps))
            }

            // Partner Flow (common)
            context.getString(R.string.medical) -> {
                val step = if (preDeparture) R.string.medical_pre_departure else R.string.medical_flow
                launch(createIntentForPreDeparture(item.ptDocumentStatus, context.getString(R.string.medical), step, context.getString(R.string.have_you_completed_your_medical_check_up), "medical"))
            }

            context.getString(R.string.submit_documents) -> {
                launch(createIntentForPreDeparture(item.ptDocumentStatus, context.getString(R.string.submit_documents), R.string.submit_documents_steps, context.getString(R.string.have_you_completed_your_medical_check_up), "submit_document"))
            }

            context.getString(R.string.training_certificate) -> {
                launch(createIntentForPreDeparture(item.ptDocumentStatus, context.getString(R.string.training_certificate), R.string.training_certificate_steps, context.getString(R.string.have_you_completed_your_training), "training_certificate"))
            }

            context.getString(R.string.labour_id) -> {
                launch(createIntentForPreDeparture(item.ptDocumentStatus, context.getString(R.string.labour_id), R.string.labour_id_steps, context.getString(R.string.has_your_pt_submitted_your_labour_id_application_yet), "labour_id"))
            }

            context.getString(R.string.title_nbi_clearance) -> {
                launch(createIntentForPreDeparture(item.ptDocumentStatus, context.getString(R.string.title_nbi_clearance), R.string.nbi_clearance_text, context.getString(R.string.have_you_completed_your_nbi_clearance), "nbi_clearance"))
            }

            context.getString(R.string.title_phil_health)-> {
                launch(createIntentForPreDeparture(item.ptDocumentStatus, context.getString(R.string.title_phil_health), R.string.phil_health_text, context.getString(R.string.have_you_completed_your_philhealth_membership_registration_or_renewal), "phil_health_membership"))
            }

            Constants.TITLE_PAG_IBIG -> {
                launch(createIntentForPreDeparture(item.ptDocumentStatus, Constants.TITLE_PAG_IBIG, R.string.pag_ibig_text, context.getString(R.string.have_you_completed_your_pag_ibig_enrollment), "pag_ibig"))
            }

            Constants.TITLE_PDOS -> {
                launch(createIntentForPreDeparture(item.ptDocumentStatus, Constants.TITLE_PDOS, R.string.pdos_text, context.getString(R.string.have_you_completed_your_pre_departure_orientation_seminar_pdos), "pdos"))
            }

            Constants.TITLE_OWWA -> {
                launch(createIntentForPreDeparture(item.ptDocumentStatus, Constants.TITLE_OWWA, R.string.owwa_text, context.getString(R.string.have_you_enrolled_in_owwa_or_is_your_membership_still_valid), "owwa"))
            }

            Constants.TITLE_OEC-> {
                launch(createIntentForPreDeparture(item.ptDocumentStatus, Constants.TITLE_OEC, R.string.oec_text, context.getString(R.string.have_you_secured_your_overseas_employment_certificate_oec), "oec"))
            }
        }
    }

    fun launchSingleDocumentFlow(
        title: String,
        status: String,
        ptDocumentStatus: Any
    ) {
        val item = DocumentItem(
            title = title,
            status = status,
            ptDocumentStatus = ptDocumentStatus,
            statusTextColor = DocumentColorUtil.getTextColor(context, status),
            statusBgColor = DocumentColorUtil.getBackgroundColor(context, status),
        )
        handleClick(item)
    }

    private fun launch(intent: Intent) {
        resultLauncher.launch(intent)
    }

    private fun createIntentForDocument(
        item: DocumentItem,
        title: String,
        path: String,
        defaultFile: String,
        stepStringId: Int
    ): Intent {
        val filePath = if (
            item.status.toString().equals( context.getString(R.string.in_review), ignoreCase = true) ||
            item.status.toString().equals(context.getString(R.string.uploaded), ignoreCase = true)
        ) {          when (title) {
                context.getString(R.string.e_registration) -> overseasObj?.eRegistrationFile
                context.getString(R.string.peos_certificate) -> overseasObj?.peosCertificationFile
                context.getString(R.string.tesda) -> overseasObj?.tesdaFile
                context.getString(R.string.passport) -> overseasObj?.passport_file
                context.getString(R.string.indonesian_id)-> overseasObj?.indonesian_id_file
                context.getString(R.string.birth_certificate) -> overseasObj?.birth_certificate_file
                context.getString(R.string.family_certificate) -> overseasObj?.family_certificate_file
                context.getString(R.string.education_certificate) -> overseasObj?.education_certificate_file
                else -> defaultFile
            }
        } else {
            defaultFile
        }

        val message = when (item.status.toString()) {
           context.getString(R.string.uploaded),  context.getString(R.string.in_review),
           "In Review", "Uploaded"-> {
               context.getString(R.string.thanks_upload_passport)
           }
           "Verified",context.getString(R.string.verified).lowercase() -> {
                if(title == Constants.TITLE_TESDA) {
                    context.getString(R.string.document_verified, context.getString(R.string.tesda_domestic_work_nc_ii_certificate))
                }else {
                    context.getString(R.string.document_verified, title)
                }
            }
            else -> context.getString(stepStringId, title)
        }

        return Intent(context, OverseasUploadPTActivity::class.java).apply {
            putExtra(Constants.INTENT_KEY_DATA, title)
            putExtra(Constants.INTENT_KEY_DATA_TWO, path)
            putExtra(Constants.INTENT_KEY_DATA_THREE, message)
            putExtra(Constants.INTENT_KEY_DATA_FOUR, item.status.toString())
            putExtra(Constants.INTENT_KEY_DATA_FIVE, filePath)
        }
    }

    private fun createIntentForPreDeparture(
        ptStatus: Any,
        title: String,
        stepStringId: Int,
        indonesianPTSteps: String,
        ptType: String
    ): Intent {
        return if (ptStatus == 1 || ptStatus == 1.0 || ptStatus =="verified") {
            Intent(context, ThankYouOrNextStepActivity::class.java).apply {
                putExtra(Constants.INTENT_KEY_DATA_TWO, context.getString(R.string.got_it))
                putExtra(Constants.INTENT_KEY_DATA_THREE, preDeparture)
                putExtra(Constants.INTENT_KEY_DATA, context.getString(R.string.for_now_please_continue_with_the_other_steps_in_your_application))
            }
        } else {
            Intent(context, OverseasUploadPTActivity::class.java).apply {
                putExtra(Constants.INTENT_KEY_DATA, title)
                putExtra(Constants.INTENT_KEY_DATA_FOUR, ptStatus.toString())
                putExtra(Constants.INTENT_KEY_DATA_THREE, context.getString(stepStringId))
                putExtra(Constants.INTENT_KEY_DATA_SEVEN, indonesianPTSteps)
                putExtra(Constants.INTENT_KEY_DATA_EIGHT, ptType)
                putExtra(Constants.INTENT_KEY_DATA_NINE, preDeparture)
                if (preDeparture) {
                    putExtra(Constants.INTENT_KEY_DATA_TEN, preDepartureID)
                }
            }
        }
    }
}
