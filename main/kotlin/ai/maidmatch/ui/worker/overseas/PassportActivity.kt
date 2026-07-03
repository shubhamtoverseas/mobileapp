package ai.maidmatch.ui.worker.overseas

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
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
import android.view.View
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import dagger.hilt.android.AndroidEntryPoint


@AndroidEntryPoint
class PassportActivity : BaseActivity(), OnItemClickListener<RolesResponse> {
    lateinit var binding: ActivityNewPassportBinding
    lateinit var list: ArrayList<RolesResponse> // For passport options (single-select)

    lateinit var adapter: RecyclerViewAdapter<RolesResponse>

    var request = RequestBuilder()
    lateinit var userModel: UserViewModel
    lateinit var viewModel: ApiViewModel

    internal var isWorkedAbroad = 1
    internal var selectedPassportOptions= 0
    private var title=""
    internal var indonesianPTDocType =""
    internal var isPreDeparture = false
    internal var preDepartureId = 0
    internal var preDepartureCompleteStatus = "y"
    internal var isBirthCertificate = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            window.decorView.setOnApplyWindowInsetsListener { v, insets ->
                v.setPadding(0, 0, 0,0)
                insets
            }
        }
        binding = DataBindingUtil.setContentView(this, R.layout.activity_new_passport)
        FontManager.applyLocalizedFont(binding.root,this)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        statusBarColor(R.color.white)
        // Initialize lists and RecyclerView
        list = arrayListOf()
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = RecyclerViewAdapter(list, this, R.layout.item_likes_to)
        binding.recyclerView.adapter = adapter

        // Check for Intent Extras and handle accordingly
        handleIntentData()

        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    private fun handleIntentData() {
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_SIX)){
              isBirthCertificate = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_SIX, false)
        }
        when {
            intent.hasExtra(Constants.INTENT_KEY_DATA) -> {
                handlePassportData()
            }
            intent.hasExtra(Constants.INTENT_KEY_DATA_TWO) -> {
                handleTitleData()
            }
            intent.hasExtra(Constants.INTENT_KEY_DATA_THREE) -> {
                handlePassportOrBirthCertificateOptions()
            }
            intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR) -> {
                handleApplicationData()
            }
            intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE) -> {
                handleApplicationNotAppliedData()
            }
            else -> {
                // Fallback case
                updateNextStepText()
            }
        }
    }

    private fun handlePassportData() {
        // Handle case where INTENT_KEY_DATA is present
        request = intent.serializedExtra<RequestBuilder>(Constants.INTENT_KEY_DATA)!!
        binding.txtPassport.text = getString(R.string.have_you_worked_abroad_before)
        binding.txtPassport.visibility = View.VISIBLE
        binding.llPassportValue.visibility = View.VISIBLE
    }

    private fun handleTitleData() {
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            title = intent.getStringExtra(Constants.INTENT_KEY_DATA_THREE)!!
        }
        val rawTitle = intent.getStringExtra(Constants.INTENT_KEY_DATA_TWO).orEmpty()
        indonesianPTDocType = intent.getStringExtra(Constants.INTENT_KEY_DATA_FIVE).orEmpty()

        val (finalTitle, shouldShowNotYet) = resolveQuestionAndStatus(rawTitle)

        binding.txtPassport.text = finalTitle
        if (shouldShowNotYet) {
            binding.txtNo.text = getString(R.string.not_yet)
        }
        // Handle pre-departure
        if (intent.getBooleanExtra(Constants.INTENT_KEY_DATA_NINE, false)) {
            isPreDeparture = true
            preDepartureId = intent.getStringExtra(Constants.INTENT_KEY_DATA_SIX)?.toIntOrNull() ?: 0
        }
    }
    private fun resolveQuestionAndStatus(rawTitle: String): Pair<String, Boolean> {
        val normalized = rawTitle.trim()
        return when (normalized) {
            getString(R.string.medical) ->
                getString(R.string.have_you_completed_your_medical_check_up) to true

            getString(R.string.training_certificate) ->
                getString(R.string.have_you_completed_your_training) to true

            getString(R.string.labour_id) ->
                getString(R.string.has_your_pt_submitted_your_labour_id_application_yet) to true

            getString(R.string.title_nbi_clearance) ->
                getString(R.string.have_you_completed_your_nbi_clearance) to true

            getString(R.string.title_phil_health) ->
                getString(R.string.have_you_completed_your_philhealth_membership_registration_or_renewal) to true

            getString(R.string.title_pag_ibig) ->
                getString(R.string.have_you_completed_your_pag_ibig_enrollment) to true

            getString(R.string.title_pdos) ->
                getString(R.string.have_you_completed_your_pre_departure_orientation_seminar_pdos) to true

            getString(R.string.title_owwa) ->
                getString(R.string.have_you_enrolled_in_owwa_or_is_your_membership_still_valid) to true

            getString(R.string.title_oec) ->
                getString(R.string.have_you_secured_your_overseas_employment_certificate_oec) to true

            else -> rawTitle to false
        }
    }

    private fun handlePassportOrBirthCertificateOptions() {
        binding.llPassportValue.visibility = View.GONE
        binding.recyclerView.visibility = View.VISIBLE
        title = intent.getStringExtra(Constants.INTENT_KEY_DATA_THREE)!!

        binding.txtPassport.text = title

        if (title == getString(R.string.i_don_t_have_my_passport_because)) {
            val textSize = R.dimen._12sdp.toSp(resources)
            val typeface = ResourcesCompat.getFont(this, R.font.mabry_pro)
            binding.toolBar.tvRight.apply {
                this.textSize = textSize       // Set text size in sp
                this.typeface = typeface       // Set font family
                visibility = View.VISIBLE      // Change visibility to visible
                text = context.getString(R.string.i_have_my_passport) // Set text dynamically
            }
            populatePassportOptions()
        } else {
            val textSize = R.dimen._12sdp.toSp(resources)
            val typeface = ResourcesCompat.getFont(this, R.font.mabry_pro)
            binding.toolBar.tvRight.apply {
                this.textSize = textSize       // Set text size in sp
                this.typeface = typeface       // Set font family
                visibility = View.VISIBLE      // Change visibility to visible
                text = context.getString(R.string.i_have_my_birth_certificate) // Set text dynamically
            }
            populateBirthCertificateOptions()
        }
    }

    private fun handleApplicationData() {
        binding.layoutNext.btnNext.text = getString(R.string.my_application)
        binding.passportOptionsLayout.visibility = View.GONE
        binding.neverAppliedPassportLayout.constraintOverseas.visibility = View.VISIBLE
    }

    private fun handleApplicationNotAppliedData() {

        binding.layoutNext.btnNext.text = getString(R.string.my_application)
        binding.passportOptionsLayout.visibility = View.GONE
        binding.passportBirthCertificateNotAppliedLayout.constraint.visibility = View.VISIBLE
        var fullText = getString(
            R.string.please_check_your_chat_messages_for_detailed_instructions_on_how_you_can_apply_for_a_new_passport
        )
        if(isBirthCertificate){
            fullText = getString(
                R.string.please_check_your_chat_messages_for_detailed_instructions_on_how_you_can_apply_for_a_new_birth_certificate
            )
        }

        val spannable = SpannableString(fullText)
        val target = "chat messages"
        val start = fullText.indexOf(target)

        // ✅ SAFETY CHECK (VERY IMPORTANT)
        if (start >= 0) {

            val end = start + target.length

            val clickableSpan = object : ClickableSpan() {

                override fun onClick(widget: View) {
                    startActivity(
                        Intent(this@PassportActivity, HomeActivity::class.java)
                            .putExtra(Constants.INTENT_KEY_DATA_THREE, 1)
                    )
                    startAct(this@PassportActivity)                }

                override fun updateDrawState(ds: TextPaint) {
                    super.updateDrawState(ds)

                    // ❌ remove underline
                    ds.isUnderlineText = false

                   // ✅ optional color (recommended)
                    ds.color = Color.parseColor("#009AFA")                }
            }
            spannable.setSpan(
              clickableSpan,
              start,                end,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )        }

        binding.passportBirthCertificateNotAppliedLayout.tvDescription.text = spannable

        // 🔥 REQUIRED for click
        binding.passportBirthCertificateNotAppliedLayout.tvDescription.movementMethod =
            LinkMovementMethod.getInstance()


    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if(binding.neverAppliedPassportLayout.constraintOverseas.isVisible){
                startActivity(Intent(this@PassportActivity, MyApplicationActivity::class.java))
                startAct(this@PassportActivity)
            }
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
        isWorkedAbroad = if (role == Role.YES) 1 else 0
    }

    // Extension function for reusability
    private fun TextView.applyViewStyle(textColor: Int, backgroundRes: Int) {
        setTextColor(ContextCompat.getColor(context, textColor))
        setBackgroundResource(backgroundRes)
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.tvRight -> {
                if (title == getString(R.string.i_don_t_have_my_passport_because)) {
                    val intent =
                        Intent(this@PassportActivity, OverseasUploadPTActivity::class.java).apply {
                            putExtra(Constants.INTENT_KEY_DATA, getString(R.string.passport))
                            putExtra(Constants.INTENT_KEY_DATA_TWO, Constants.PATH_PASSPORT)
                            putExtra(Constants.INTENT_KEY_DATA_FIVE, Constants.IMAGE_INDONESIAN_PASSPORT)
                            putExtra(Constants.INTENT_KEY_DATA_FOUR, getString(R.string.not_uploaded))
                            putExtra(Constants.INTENT_KEY_DATA_THREE, getString(R.string.passport_upload_steps))
                        }
                    switchActivity(intent)
                }else {
                    finish()
                }
            }
            R.id.txtYes -> {
                preDepartureCompleteStatus = "y"
                selectRole(Role.YES)
            }
            R.id.txtNo -> {
                preDepartureCompleteStatus = "n"
                selectRole(Role.NO)
            }
            R.id.ivBack ->{
                if(binding.neverAppliedPassportLayout.constraintOverseas.isVisible){
                    startActivity(Intent(this@PassportActivity, MyApplicationActivity::class.java))
                    startAct(this)
                }
                finish()
            }
            R.id.btnNext -> {
                // Intent extra checking logic can be extracted into its own function for clarity
                when {
                    intent.hasExtra(Constants.INTENT_KEY_DATA_TWO) -> handleIntentKeyDataTwo()
                    intent.hasExtra(Constants.INTENT_KEY_DATA_THREE) -> handleIntentKeyDataThree()
                    intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR) -> handleIntentKeyDataFour()
                    intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE) -> handleIntentKeyDataFour()
                    binding.nextStep.isVisible -> handleNextStepVisibility()
                    else -> handleDefaultAction()
                }
            }
         }
    }


    private fun handleNextStepVisibility() {
        startActivity(Intent(this@PassportActivity,PassportActivity::class.java)
            .withSerialized(Constants.INTENT_KEY_DATA, request))
    }

    fun handleDefaultAction() {
        request.worked_abroad = isWorkedAbroad
        if (isWorkedAbroad == 1) {
            startActivity(Intent(this@PassportActivity,
                OverseasWorkedInActivity::class.java)
                .withSerialized(Constants.INTENT_KEY_DATA, request))
            startAct(this)
        } else {
            val targetActivity = if (getIntDataFromPreferences(PREFERENCE_KEY_NATIONALITY) == Nationality.Indonesian.id) {
                Intent(this@PassportActivity, PassportActivity::class.java)
                    .putExtra(Constants.INTENT_KEY_DATA_TWO, getString(R.string.do_you_have_a_valid_passport))
            } else {
                Intent(this@PassportActivity, HomeActivity::class.java)
                    .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                    .putExtra(Constants.INTENT_KEY_SUPPRESS_WORKER_POPUP, true)
            }
            startActivity(targetActivity)
            startAct(this)

        }
    }

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk && tag == 1003) {
                val request = RequestBuilder()
                request.passport_lost_reason = selectedPassportOptions
                isBirthCertificate = false
                apiSavePassportBirthAvailability(true, request)
        }

    }
    private fun populatePassportOptions() {
        list.clear()
        list.addAll(
            listOf(
                1 to getString(R.string.it_s_lost_stolen),
                2 to getString(R.string.i_have_my_passport_but_it_s_expired),
                3 to getString(R.string.i_ve_never_applied_for_a_passport_before)).map { (id, name) ->
                RolesResponse().apply {
                    this.id = id
                    this.name = name
                }
            }
        )
      //noinspection NotifyDataSetChanged
      adapter.notifyDataSetChanged()
    }
    internal fun populateBirthCertificateOptions() {
        list.clear()
        list.addAll(
            listOf(
                1 to getString(R.string.it_s_lost_stolen),
                2 to getString(R.string.i_have_my_birth_certificate_but_the_date_of_birth_doesn_t_match_what_s_shown_on_my_passport)
            ).map { (id, name) ->
                RolesResponse().apply {
                    this.id = id
                    this.name = name
                }
            }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = RecyclerViewAdapter(list, this, R.layout.item_likes_to)
        binding.recyclerView.adapter = adapter
    }


    private fun updateNextStepText() {
        binding.llPassportValue.visibility = View.GONE
        binding.txtPassport.visibility = View.GONE
        binding.imageView12.visibility = View.INVISIBLE
        binding.nextStep.visibility = View.VISIBLE
        binding.toComplete.visibility = View.VISIBLE
        binding.toolBar.ivBack.visibility = View.GONE
        when (getIntDataFromPreferences(PREFERENCE_KEY_NATIONALITY)) {
            71 -> binding.toComplete.text = getString(R.string.next_step_filipino)
            95 -> {
                binding.toComplete.text = getString(R.string.next_step_indo)
            }
        }
    }


    override fun onItemClick(view: View, `object`: RolesResponse) {
        binding.layoutNext.tvErrorMain.visibility = View.GONE
        val validIds = list.map { it.id }
        if (`object`.id in validIds) {
            toggleLocationSelection(`object`)
        }
    }

    private fun toggleLocationSelection(item: RolesResponse) {
        // Deselect all items
        list.forEach { it.isSelect = false }

        // Select the clicked item
        item.isSelect = true
        selectedPassportOptions = item.id

        // noinspection NotifyDataSetChanged
        adapter.notifyDataSetChanged()
    }

}
