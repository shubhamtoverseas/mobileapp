package ai.maidmatch.ui.worker.overseas


import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.PreDepartureBuilder
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityNewPassportBinding
import ai.maidmatch.enums.Nationality
import ai.maidmatch.enums.Role
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.PREFERENCE_KEY_NATIONALITY
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.ui.worker.activities.ThankYouOrNextStepActivity
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableString
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.util.Log
import android.view.View
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager

/** Intent-extra navigation handlers extracted from [PassportActivity] (AN-27). Verbatim internal extensions. */
internal fun PassportActivity.handleIntentKeyDataTwo() {
        val passportText = binding.txtPassport.text.toString()

        when (passportText) {
            getString(R.string.do_you_have_a_valid_passport) -> {
                if (isWorkedAbroad == 1) {
                    val intent = Intent(this, OverseasUploadPTActivity::class.java).apply {
                        putExtra(Constants.INTENT_KEY_DATA, getString(R.string.passport))
                        putExtra(Constants.INTENT_KEY_DATA_TWO, Constants.PATH_PASSPORT)
                        putExtra(Constants.INTENT_KEY_DATA_FIVE, Constants.IMAGE_INDONESIAN_PASSPORT)
                        putExtra(Constants.INTENT_KEY_DATA_FOUR, getString(R.string.not_uploaded))
                        putExtra(Constants.INTENT_KEY_DATA_THREE, getString(R.string.passport_upload_steps))
                    }
                    switchActivity(intent)
                }
                else {
                    startActivity(Intent(this, PassportActivity::class.java)
                        .putExtra(Constants.INTENT_KEY_DATA_THREE,  getString(R.string.i_don_t_have_my_passport_because)))
                    startAct(this)
                }
            }
            getString(R.string.do_you_have_a_birth_certificate) -> {
                populateBirthCertificateOptions()
            }
            getString(R.string.have_you_completed_your_medical_check_up),
            getString(R.string.have_you_completed_your_training),
            getString(R.string.has_your_pt_submitted_your_labour_id_application_yet),
            getString(R.string.have_you_completed_your_nbi_clearance),
            getString(R.string.have_you_completed_your_philhealth_membership_registration_or_renewal),
            getString(R.string.have_you_completed_your_pag_ibig_enrollment),
            getString(R.string.have_you_completed_your_pre_departure_orientation_seminar_pdos),
            getString(R.string.have_you_enrolled_in_owwa_or_is_your_membership_still_valid),
            getString(R.string.have_you_secured_your_overseas_employment_certificate_oec)-> {
            if(isPreDeparture){
                val preDeparture = PreDepartureBuilder().apply {
                    id = preDepartureId
                    completeStatus = preDepartureCompleteStatus
                    type = indonesianPTDocType
                }
                apiSaveIndonesianPT(preDeparture, isPreDeparture)
            }
            else {
                val indonesianPT = PreDepartureBuilder().apply {
                     type = indonesianPTDocType
                     status = isWorkedAbroad
                 }
                apiSaveIndonesianPT(indonesianPT, isPreDeparture)
             }
            }
            else -> {
                binding.llPassportValue.visibility = View.GONE
                binding.txtPassport.text = getString(R.string.i_don_t_have_my_passport_because)
                binding.recyclerView.visibility = View.VISIBLE
            }
        }
    }

internal fun PassportActivity.handleIntentKeyDataThree() {
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            if(selectedPassportOptions!=0 && binding.txtPassport.text.toString()==getString(R.string.i_don_t_have_my_passport_because)) {
                yesNoOnInfo(
                    getString(R.string.are_you_sure),
                    getString(R.string.incorrect_information_can_impact_the_success_of_your_application),
                    resources.getString(R.string.no),
                    resources.getString(R.string.yes),
                    this,
                    1003
                )
            } else if(selectedPassportOptions!=0){
                val request = RequestBuilder()
                request.birthCertificateAvailable = 0
                request.birth_certificate_lost_reason = selectedPassportOptions
                isBirthCertificate = true
                apiSavePassportBirthAvailability(false, request)
            } else{
                binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
                binding.layoutNext.tvErrorMain.text = getString(R.string.please_select_one_of_them)
            }
        } else {
            internetDialogShow()
        }
    }

internal fun PassportActivity.handleIntentKeyDataFour() {
        startActivity(Intent(this, MyApplicationActivity::class.java)
            .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true))
        startAct(this)
    }

