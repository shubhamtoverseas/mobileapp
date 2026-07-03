package ai.maidmatch.ui.worker.overseas
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.DocumentAdapter
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityMyApplicationBinding
import ai.maidmatch.enums.Nationality
import ai.maidmatch.enums.Role
import ai.maidmatch.models.DocumentItem
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.PREFERENCE_KEY_NATIONALITY
import ai.maidmatch.`object`.DocumentColorUtil
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.main.activities.EditMobileActivity
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.utils.DocumentClickHandler
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager


@AndroidEntryPoint
class MyApplicationActivity:BaseActivity() {

    lateinit var binding: ActivityMyApplicationBinding
    private var isSelected = 1
    lateinit var adapter: RecyclerViewAdapter<RolesResponse>
    private var documentsList: List<DocumentItem> = listOf()
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    private var preDepartureID = 0
    companion object {
        var indonesianPT = false
        var preDeparture = false
    }
    var allVerifiedStatus = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_my_application)
        FontManager.applyLocalizedFont(binding.root,this)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        setUpToolBar()
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            // If extra data exists, update the UI accordingly
            binding.apply {
                toolBar.tvTitle.visibility = View.GONE
                nestedScroll.visibility = View.GONE
                txtPassport.apply {
                    text = intent.getStringExtra(Constants.INTENT_KEY_DATA)
                    visibility = View.VISIBLE
                }
                llPassportValue.visibility = View.VISIBLE
                layoutNext.root.visibility = View.VISIBLE
                layoutNext.btnNext.apply {
                    background = ContextCompat.getDrawable(this@MyApplicationActivity, R.drawable.drawable_button_bg)
                    text = getString(R.string.next)
                }
            }
        }
        else {
       //   Fallback logic to fetch and display overseas details
            getOverseasDetails(preDeparture)
        }
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            onBackPressEvents()
        }
    }

    override fun onResume() {
        super.onResume()
        if (isNavigatingAway) return   // ⭐⭐⭐ IMPORTANT

        if (!intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            getOverseasDetails(preDeparture)
        }
    }
    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
               onBackPressEvents()
            }
            R.id.txtYes -> {
                selectRole(Role.YES)
            }
            R.id.txtNo -> {
                selectRole(Role.NO)
            }
            R.id.btnNext -> {
                if(binding.layoutNext.btnNext.text.toString() == getString(R.string.home)){
                    isNavigatingAway = true
                    startActivity(
                        Intent(this@MyApplicationActivity, HomeActivity::class.java)
                            .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                    )
                    startAct(this@MyApplicationActivity)
                    finish()
                }
                else if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
                    if (isSelected == 1) {
                        handleDocumentUpload()
                    } else if (isSelected == 0) {
                        handleNoSelection()
                    }
                } else {
                    navigateToEditMobile()
                }
            }
        }
    }
    private fun onBackPressEvents() {
        isNavigatingAway = true

        if(intent.getStringExtra(Constants.INTENT_KEY_DATA).toString() == getString(R.string.do_you_have_a_valid_passport)||
            intent.getStringExtra(Constants.INTENT_KEY_DATA).toString() == getString(R.string.do_you_have_a_birth_certificate)){
            startActivity(Intent(this@MyApplicationActivity, MyApplicationActivity::class.java))
            startAct(this@MyApplicationActivity)
            finish()
        }else {
            startActivity(
                Intent(this@MyApplicationActivity, HomeActivity::class.java)
                    .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
            )
            startAct(this@MyApplicationActivity)
            finish()
        }
    }

    @SuppressLint("StringFormatInvalid")
    private fun handleDocumentUpload() {
        val passportText = binding.txtPassport.text.toString()
        when (passportText) {
           getString(R.string.do_you_have_a_valid_passport) -> {
                launchOverseasUploadActivity(
                    data = getString(R.string.passport),
                    path = Constants.PATH_PASSPORT,
                    image = Constants.IMAGE_INDONESIAN_PASSPORT,
                    steps = getString(R.string.passport_upload_steps)
                )
            }
            getString(R.string.do_you_have_a_birth_certificate) -> {
                // Format the string with the dynamic value
                val stringResId = R.string.indonesian_id_upload_steps
                launchOverseasUploadActivity(
                    data = getString(R.string.birth_certificate),
                    path = Constants.PATH_BIRTH_CERTIFICATE,
                    image = Constants.IMAGE_BIRTH_CERTIFICATE,
                    steps =  getString(stringResId, getString(R.string.birth_certificate))
                )
            }
        }
    }

    private fun handleNoSelection() {
        val passportText = binding.txtPassport.text.toString()
        val dataThree = if (passportText == getString(R.string.do_you_have_a_valid_passport)) {
           getString(R.string.i_don_t_have_my_passport_because)
        } else {
            passportText
        }
        launchPassportActivity(dataThree)
    }

    private fun launchOverseasUploadActivity(
        data: String,
        path: String,
        image: String,
        steps: String
    ) {
        val intent = Intent(this, OverseasUploadPTActivity::class.java).apply {
            putExtra(Constants.INTENT_KEY_DATA, data)
            putExtra(Constants.INTENT_KEY_DATA_TWO, path)
            putExtra(Constants.INTENT_KEY_DATA_FIVE, image)
            putExtra(Constants.INTENT_KEY_DATA_FOUR, getString(R.string.not_uploaded))
            putExtra(Constants.INTENT_KEY_DATA_THREE, steps)
        }
        switchActivity(intent)
    }

    private fun launchPassportActivity(dataThree: String) {
        val intent = Intent(this, PassportActivity::class.java).apply {
            putExtra(Constants.INTENT_KEY_DATA_THREE, dataThree)
        }
        switchActivity(intent)
    }

    private fun navigateToEditMobile() {
        var numberPart: String
        val mobileNumber = getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_MOBILE)
        // Example stored format: "+62 null" or "+62 987654321"
        val parts = mobileNumber.split(" ")
        numberPart = parts.getOrNull(1) ?: ""
// If mobile number is empty, "null", or only country code -> go to EditMobileActivity
        if (numberPart.isEmpty() || numberPart.equals("null", ignoreCase = true)) {
            isNavigatingAway = true
            val intent = Intent(this, EditMobileActivity::class.java).apply {
                putExtra(Constants.INTENT_KEY_DATA, Constants.OVERSEAS)
            }
            resultLauncher.launch(intent)
            startAct(this)
            return
        }

        val nationalityId = getIntDataFromPreferences(PREFERENCE_KEY_NATIONALITY)
        val nationality = Nationality.fromId(nationalityId)

        nationality?.loginCode?.let { loginCode ->
            isNavigatingAway = true
            startActivity(
                OverseasSuccessActivity.newIntent(
                    this,
                    loginCode,
                    resources.getString(R.string.overseas_login_popup)
                )
            )
            startAct(this)
            finish()
        }
    }
    private fun selectRole(role: Role) {
        // Resources for states
        val roles = mapOf(
            Role.YES to binding.txtYes,
            Role.NO to binding.txtNo
        )

        roles.forEach { (key, textView) ->
            if (role == key) {
                // Highlight selected role
                textView.applyViewStyle(
                    textColor = R.color.black,
                    backgroundRes = R.drawable.drawable_edit_text_bg_round
                )
            } else {
               // Reset other roles
                textView.applyViewStyle(
                    textColor = R.color._898989,
                    backgroundRes = 0
                )
            }
        }
        // Update `isSelected` for business logic
        isSelected = if (role == Role.YES) 1 else 0
    }

    // Extension function for reusability
    private fun TextView.applyViewStyle(textColor: Int, backgroundRes: Int) {
        setTextColor(ContextCompat.getColor(context, textColor))
        setBackgroundResource(backgroundRes)
    }
    private fun setUpToolBar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.ivRight.visibility = View.INVISIBLE
        binding.toolBar.tvTitle.text = resources.getText(R.string.my_application)
        statusBarColor(R.color.white)

    }

    private fun getOverseasDetails(isPreDeparture:Boolean) {
        viewModel.getOverseasDetails(this@MyApplicationActivity,isPreDeparture)
            .observeResource(this, onError = {
                        Log.e(TAG, "load overseas error"+it.exception)
                        processError(it.errorMessage, it.exception, it.statusCode)
            }) {
                        if (it.data?.status != null) {
                           if (it.data.status!!) {
                                if (it.data.dataObject!=null) {
                                             try{
                                                 val overseasObj = it.data.dataObject!!
                                                 if(overseasObj.updateMobile==1) {
                                                     navigateToEditMobile()
                                                 }
                                                 else if(isPreDeparture && getIntDataFromPreferences(PREFERENCE_KEY_NATIONALITY)== Nationality.Filipino.id){
                                                     preDepartureID = overseasObj.id!!
                                                     binding.textView6.text =
                                                         getString(R.string.pre_departure_requirements)
                                                     binding.textView5.text =
                                                         getString(R.string.please_work_with_your_philippines_agency_to_complete_the_steps_below_all_steps_must_be_completed_before_you_can_deploy_abroad)
                                                     binding.textView7.text = getString(R.string.click_on_the_steps_below_to_update_your_progress)
                                                     documentsList = listOf(
                                                         DocumentItem(
                                                             getString(R.string.medical),
                                                             overseasObj.medical_status_verification!!,
                                                             if (overseasObj.medical_status_verification.equals("verified", ignoreCase = true)) 1 else 0,
                                                             DocumentColorUtil.getTextColor(this, overseasObj.medical_status_verification),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.medical_status_verification)
                                                         ),
                                                         DocumentItem(
                                                             Constants.TITLE_NBI_CLEARANCE,
                                                            overseasObj.nbi_clearance_status_verification!!,
                                                            if (overseasObj.nbi_clearance_status_verification.equals("verified", ignoreCase = true)) 1 else 0,
                                                             DocumentColorUtil.getTextColor(this, overseasObj.nbi_clearance_status_verification),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.nbi_clearance_status_verification)
                                                         ),
                                                         DocumentItem(
                                                             Constants.TITLE_PHIL_HEALTH,
                                                             overseasObj.th_membership_status_verification!!,
                                                             if (overseasObj.th_membership_status_verification.equals("verified", ignoreCase = true)) 1 else 0,
                                                             DocumentColorUtil.getTextColor(this, overseasObj.th_membership_status_verification),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.th_membership_status_verification)
                                                         ),
                                                         DocumentItem(
                                                             Constants.TITLE_PAG_IBIG,
                                                             overseasObj.pag_ibig_status_verification!!,
                                                             if (overseasObj.pag_ibig_status_verification.equals("verified", ignoreCase = true)) 1 else 0,
                                                             DocumentColorUtil.getTextColor(this, overseasObj.pag_ibig_status_verification),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.pag_ibig_status_verification)
                                                         ),
                                                         DocumentItem(
                                                             Constants.TITLE_PDOS,
                                                             overseasObj.pdos_status_verification!!,
                                                             if (overseasObj.pdos_status_verification.equals("verified", ignoreCase = true)) 1 else 0,
                                                             DocumentColorUtil.getTextColor(this, overseasObj.pdos_status_verification),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.pdos_status_verification)
                                                         ),
                                                         DocumentItem(
                                                             Constants.TITLE_OWWA,
                                                             overseasObj.owwa_status_verification!!,
                                                             if (overseasObj.owwa_status_verification.equals("verified", ignoreCase = true)) 1 else 0,
                                                             DocumentColorUtil.getTextColor(this, overseasObj.owwa_status_verification),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.owwa_status_verification)
                                                         ),
                                                         DocumentItem(
                                                             Constants.TITLE_OEC,
                                                             overseasObj.oec_status_verification!!,
                                                             if (overseasObj.oec_status_verification.equals("verified", ignoreCase = true)) 1 else 0,
                                                             DocumentColorUtil.getTextColor(this, overseasObj.oec_status_verification),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.oec_status_verification)
                                                         )
                                                     )
                                                 }
                                                 else if(overseasObj.pt_assign_status!=null && overseasObj.pt_assign_status == "verified" && getIntDataFromPreferences(PREFERENCE_KEY_NATIONALITY)== Nationality.Indonesian.id) {
                                                     indonesianPT = true
                                                     binding.textView6.text = getString(R.string.application_requirements)
                                                     binding.textView5.text = getString(R.string.indonesian_pt_requirements)
                                                     binding.textView7.text = getString(R.string.click_on_the_steps_below_to_update_your_progress)

                                                     documentsList = listOf(
                                                         DocumentItem(
                                                             getString(R.string.medical),
                                                             overseasObj.medical_status_verification.toString(),
                                                             overseasObj.medical_status_verification ?: "",
                                                             DocumentColorUtil.getTextColor(this, overseasObj.medical_status ?: ""),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.medical_status ?: "")
                                                         ),
                                                         DocumentItem(
                                                             getString(R.string.submit_documents),
                                                             overseasObj.submit_document_status_verification.toString(),
                                                             overseasObj.submit_document_status_verification ?: "",
                                                             DocumentColorUtil.getTextColor(this, overseasObj.submit_document_status ?: ""),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.submit_document_status ?: "")
                                                         ),
                                                         DocumentItem(
                                                             getString(R.string.training_certificate),
                                                             overseasObj.training_certificate_status_verification.toString(),
                                                             overseasObj.training_certificate_status_verification ?: "",
                                                             DocumentColorUtil.getTextColor(this, overseasObj.training_certificate_status ?: ""),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.training_certificate_status ?: "")
                                                         ),
                                                         DocumentItem(
                                                             getString(R.string.labour_id),
                                                             overseasObj.labour_id_status_verification.toString(),
                                                             overseasObj.labour_id_status_verification ?: "",
                                                             DocumentColorUtil.getTextColor(this, overseasObj.labour_id_status ?: ""),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.labour_id_status ?: "")
                                                         )
                                                     )
                                                 }
                                                 else if(getIntDataFromPreferences(PREFERENCE_KEY_NATIONALITY)==Nationality.Filipino.id) {
                                                     binding.textView6.text = getString(R.string.application_requirements)
                                                     binding.textView5.text = getString(R.string.filipino_sub_text)
                                                     documentsList = listOf(
                                                         DocumentItem(
                                                             getString(R.string.e_registration),
                                                             overseasObj.eregistrationDisplayStatus!!,
                                                             0,
                                                             DocumentColorUtil.getTextColor(this, overseasObj.eRegistrationStatus!!),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.eRegistrationStatus)
                                                         ),
                                                         DocumentItem(
                                                             getString(R.string.peos_certificate),
                                                             overseasObj.peosCertificationDisplayStatus!!,
                                                             0,
                                                             DocumentColorUtil.getTextColor(this, overseasObj.pEOSCertificationStatus!!),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.pEOSCertificationStatus)
                                                         ),
                                                         DocumentItem(
                                                             getString(R.string.tesda),
                                                             overseasObj.tesdaDisplayStatus!!,
                                                             0,
                                                             DocumentColorUtil.getTextColor(this, overseasObj.tESDAStatus!!),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.tESDAStatus)
                                                         )
                                                     )

                                                 }
                                                 else if(getIntDataFromPreferences(PREFERENCE_KEY_NATIONALITY)==Nationality.Indonesian.id) {
                                                     binding.textView6.text = getString(R.string.identity_verification)
                                                     binding.textView5.text = getString(R.string.before_we_can_process_your_application_we_first_need_to_verify_your_identity)
                                                     if(overseasObj.pt_assign_status!=null){
//                                                         if(overseasObj.pt_assign_status =="in_complete")
//                                                             allVerifiedStatus = false

                                                         if( overseasObj.pt_assign_status == "verified") {
                                                             for (item in documentsList) {
                                                                 if(item.ptDocumentStatus ==0){
                                                                     binding.layoutNext.btnNext.text = getString(R.string.complete)
                                                                     binding.layoutNext.btnNext.isClickable = false
                                                                     binding.layoutNext.btnNext.isEnabled = false
                                                                     binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_button_gray)
                                                                     binding.layoutNext.btnNext.setTextColor(
                                                                         getColor(
                                                                             R.color.white
                                                                         )
                                                                     )
                                                                     return@observeResource
                                                                 }
                                                                 else{
                                                                     binding.layoutNext.btnNext.isClickable = true
                                                                     binding.layoutNext.btnNext.isEnabled = true
                                                                     binding.layoutNext.btnNext.text = getString(R.string.complete)
                                                                     return@observeResource
                                                                 }
                                                             }
                                                         }
                                                     }
                                                         /*  overseasObj.pt_assign_status == getString(R.string.verified) ||*/

                                                     if(overseasObj.passport_lost_reason!=null) {
                                                         putIntDataInPreferences(
                                                             Constants.PASSPORT_LOST_REASON,
                                                             overseasObj.passport_lost_reason
                                                         )
                                                     }
                                                     when (overseasObj.passport_lost_reason) {
                                                         3 -> {
                                                             overseasObj.passport_display_status =
                                                                 getString(R.string.never_applied_before)
                                                             overseasObj.passport_status =getString(R.string.never_applied_before)
                                                         }
                                                         2 -> {
                                                             overseasObj.passport_display_status =  getString(R.string.action_required)
                                                             overseasObj.passport_status = getString(R.string.action_required)
                                                         }
                                                         1 -> {
                                                             overseasObj.passport_display_status = getString(R.string.action_required)
                                                             overseasObj.passport_status = getString(R.string.action_required)
                                                         }
                                                     }
                                                     documentsList = listOf(
                                                         DocumentItem(
                                                             getString(R.string.passport),
                                                             overseasObj.passport_display_status!!,
                                                             0,
                                                             DocumentColorUtil.getTextColor(this, overseasObj.passport_status!!),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.passport_status!!)
                                                         ),
                                                         DocumentItem(
                                                             getString(R.string.indonesian_id),
                                                             overseasObj.indonesian_id_display_status!!,
                                                             0,
                                                             DocumentColorUtil.getTextColor(this, overseasObj.indonesian_id_status!!),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.indonesian_id_status)
                                                         ),
                                                         DocumentItem(
                                                             getString(R.string.birth_certificate),
                                                             overseasObj.birth_certificate_display_status!!,
                                                             0,
                                                             DocumentColorUtil.getTextColor(this, overseasObj.birth_certificate_status!!),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.birth_certificate_status)
                                                         ),
                                                         DocumentItem(
                                                             getString(R.string.family_certificate),
                                                             overseasObj.family_certificate_display_status!!,
                                                             0,
                                                             DocumentColorUtil.getTextColor(this, overseasObj.family_certificate_status!!),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.family_certificate_status)
                                                         ),
                                                         DocumentItem(
                                                             getString(R.string.education_certificate),
                                                             overseasObj.education_certificate_display_status!!,
                                                             0,
                                                             DocumentColorUtil.getTextColor(this, overseasObj.education_certificate_status!!),
                                                             DocumentColorUtil.getBackgroundColor(this, overseasObj.education_certificate_status)
                                                         )
                                                     )
                                                 }
                                                 val clickHandler = DocumentClickHandler(
                                                     context = this,
                                                     resultLauncher = resultLauncher,
                                                     overseasObj = overseasObj,
                                                     preDeparture = preDeparture,
                                                     preDepartureID = preDepartureID
                                                 )
                                                 val adapter = DocumentAdapter(documentsList) { item, _ ->
                                                     clickHandler.handleClick(item)
                                                 }

                                                 binding.identifyVerifyListView.layoutManager = LinearLayoutManager(this)
                                                 binding.identifyVerifyListView.adapter = adapter
                                             }catch(ex:Exception){
                                                 Log.e("bala indo ",ex.toString())
                                             }

                                    allVerifiedStatus = true

                                    for (item in documentsList) {

                                        val status = item.status.toString().trim().lowercase()
                                        Log.e(TAG, "status >> $status")

                                        when (status) {

                                            "verified", "1" -> {
                                                // continue
                                            }

                                            else -> {
                                                allVerifiedStatus = false
                                                break
                                            }
                                        }
                                    }

                                    if (allVerifiedStatus) {
                                        binding.nestedScroll.visibility = View.GONE
                                        binding.toolBar.tvTitle.visibility = View.GONE
                                        val nationalityId = getIntDataFromPreferences(PREFERENCE_KEY_NATIONALITY)
                                        val nationality = Nationality.fromId(nationalityId)

                                        nationality?.loginCode?.let { loginCode ->
                                            isNavigatingAway = true
                                            if (isPreDeparture) {
                                                startActivity(
                                                    OverseasSuccessActivity.newIntent(
                                                        this,
                                                        loginCode,
                                                        getString(R.string.overseas_login_popup)
                                                    )
                                                )
                                            } else {
                                                startActivity(
                                                    OverseasSuccessActivity.newIntent(
                                                        this,
                                                        9,
                                                        getString(R.string.filipino_completed_steps)
                                                    )
                                                )
                                            }
                                            startAct(this)
                                            finish()
                                        }
                                    } else {
                                        binding.nestedScroll.visibility = View.VISIBLE
                                    }

                                }
                                else{
                                    onInfo(
                                        resources.getString(R.string.something_went_wrong)
                                    )
                                }

                            } else {
                                when (it.statusCode) {
                                    Constants.UNAUTHORIZED -> {
                                        suspendOnInfo(
                                            resources.getString(R.string.app_name_display),it.data.message!!
                                        )
                                    }

                                    else -> {
                                        onInfo(it.data.message!!)
                                    }
                                }
                            }
                        }
            }
    }

    var resultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
    }

}
