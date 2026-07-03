package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep5Binding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.shawnlin.numberpicker.NumberPicker

@AndroidEntryPoint
class Step5Activity : BaseActivity(), OnItemClickListener<BaseModel> {

    lateinit var binding: ActivityStep5Binding
    lateinit var userModel: UserViewModel
    lateinit var viewModel: ApiViewModel
    internal lateinit var dayOffList: ArrayList<RolesResponse>
    internal lateinit var interviewLocationList: ArrayList<RolesResponse>
    lateinit var interviewDay: ArrayList<RolesResponse>
    internal lateinit var alertDialog: androidx.appcompat.app.AlertDialog
    internal lateinit var dialogBuilder: androidx.appcompat.app.AlertDialog.Builder
    // Exposed for Step5Dialogs.kt: a lateinit `this::foo.isInitialized` check can't run from an
    // extension in another file (AN-27).
    internal val isDialogBuilderInitialized get() = this::dialogBuilder.isInitialized
    lateinit var adapterDialog: RecyclerViewAdapter<BaseModel>
    var linearLayoutManagerDialog: LinearLayoutManager? = null
    internal val locationKeysMap: HashMap<Int, String> = HashMap()
    internal val interviewMap: HashMap<Int, String> = HashMap()
    var openDialog = ""
    internal var isDomesticExp = false
    var referenceLetter = 1
    internal var newBornBaby = 1
    private var elderlyCare = 1
    internal var disability = 1
    internal var roomShare = 1
    var helper = 1
    var yes = 1
    var no = 2
    internal var bornBabyYes = 3
    internal var bornBabyNo = 4
    internal var bornBabyConsider = 5
    internal var divisibilityYes = 6
    internal var divisibilityNo = 7
    internal var divisibilityConsider = 8
    internal var roomYes = 9
    internal var roomNo = 10
    internal var roomConsider = 11
    internal var helperYes = 12
    internal var helperNo = 13
    internal var helperConsider = 14

    private var elderCareYes = 15
    private var elderCareNo = 16
    private var elderCareConsider = 17

    internal var dayOffId = 0
    internal var lastDayOffId = -1
    var interviewId = ""
    internal var locationId = ""
    var role = 1
    internal var currentLocationId = 1


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_step5)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolbar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    private fun setUpToolbar() {
        binding.toolBar.tvTitle.text = getString(R.string.step_5_of_5)
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.clickListener = this
        statusBarColor(R.color.white)
        binding.toolBar.ivRightStep.setBackgroundRes(R.drawable.ic_step_5)
        binding.toolBar.ivRightStep.visibility = View.VISIBLE
        setToolBarTitleCenter( binding.toolBar.tvTitle)

    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
               onBackPressEvents()
            }
            R.id.txtDayOff -> {
                if (dayOffList.isNotEmpty()) {
                    openDialog = "DayOff"
                    step5Dialog(
                        resources.getString(R.string.day_off),
                        dayOffList, binding.txtDayOff
                    )
                }
            }
            R.id.txtLocation -> {
                if (interviewLocationList.isNotEmpty()) {
                    openDialog = "Location"
                    step5Dialog(
                        resources.getString(R.string.interview_location),
                        interviewLocationList, binding.txtLocation
                    )
                }
            }
            R.id.txtInterview -> {
                if (interviewDay.isNotEmpty()) {
                    openDialog = "InterviewDay"
                    step5Dialog(
                        resources.getString(R.string.i_can_interview_on),
                        interviewDay, binding.txtInterview
                    )
                }
            }
            R.id.txtRefYes -> {
                referenceLetter = 1
                select(yes)
            }
            R.id.txtRefNo -> {
                referenceLetter = 0
                select(no)
            }
            R.id.txtNewbornYes -> {
                newBornBaby = 1
                select(bornBabyYes)
            }
            R.id.txtNewbornNo -> {
                newBornBaby = 0
                select(bornBabyNo)
            }
            R.id.txtNewbornConsider -> {
                newBornBaby = 2
                select(bornBabyConsider)
            }
            R.id.txtElderlyCareYes -> {
                elderlyCare = 1
                select(elderCareYes)
            }
            R.id.txtElderlyCareNO -> {
                elderlyCare = 0
                select(elderCareNo)
            }
            R.id.txtElderlyCareConsider -> {
                elderlyCare = 2
                select(elderCareConsider)
            }
            R.id.txtDisabilityYes -> {
                disability = 1
                select(divisibilityYes)
            }
            R.id.txtDisabilityNO -> {
                disability = 0
                select(divisibilityNo)
            }
            R.id.txtDisabilityConsider -> {
                disability = 2
                select(divisibilityConsider)
            }
            R.id.txtRoomYes -> {
                roomShare = 1
                select(roomYes)
            }
            R.id.txtRoomNo -> {
                roomShare = 0
                select(roomNo)
            }
            R.id.txtRoomConsider -> {
                roomShare = 2
                select(roomConsider)
            }
            R.id.txtHelperYes -> {
                helper = 1
                select(helperYes)
            }
            R.id.txtHelperNo -> {
                helper = 0
                select(helperNo)
            }
            R.id.txtHelperConsider -> {
                helper = 2
                select(helperConsider)
            }
            R.id.btnNext -> {
               if(checkBasicFields()){
                   binding.txtErrorNext.visibility = View.GONE
                   val requestBuilder = ProfileRequest()
                   requestBuilder.step = 6
                   //   if (role == 1) {
                   requestBuilder.care_newborn = newBornBaby
                   requestBuilder.care_disability = disability
                   requestBuilder.care_elderly = elderlyCare
                   //   }
                   requestBuilder.share_room = roomShare
                   requestBuilder.share_work = helper
                   requestBuilder.day_off = dayOffId
                   requestBuilder.domesticExperience = isDomesticExp
                   if(getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)=="MO"){
                       requestBuilder.preferred_interview_locations = locationId
                   }
                   else if(isLocalWorker()) {
                       for (value in locationKeysMap) {
                           locationId = locationId + value.key + ","
                       }
                       if (locationId.isNotEmpty()) {
                           locationId = locationId.substring(0, locationId.length - 1)
                       }
                       requestBuilder.preferred_interview_locations = locationId
                   }
                   requestBuilder.interview_day = interviewId
                   requestBuilder.reference_letter = referenceLetter
                   if (binding.edtAnything.text.toString().trim().isNotEmpty()) {
                       requestBuilder.anything = binding.edtAnything.text.toString().trim()
                   }
                   if (Utils.isNetworkAvailableWithoutMessage(this)) {
                       apiUpdateStep5(requestBuilder)
                   } else {
                       internetDialogShow()
                   }
               }
            }
        }
    }


    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            isDomesticExp = intent.getBooleanExtra(Constants.INTENT_KEY_DATA, false)
        }
        dayOffList = arrayListOf()
        interviewLocationList = arrayListOf()
        interviewDay = arrayListOf()
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getDayOff()
        }
        binding.edtAnything.onFocusChangeListener =
            View.OnFocusChangeListener { _, hasFocus ->
                if (hasFocus) {
                    binding.edtAnything.setBackgroundRes(R.drawable.drawable_edit_text_bg)
                }else{
                    binding.edtAnything.setBackgroundRes(R.drawable.drawable_edittext_background)
                }
            }
        select(bornBabyYes)
        select(divisibilityYes)
        select(roomYes)
        select(helperYes)
        select(elderCareYes)
        if(!isLocalWorker()){
            binding.txtTitleLocation.visibility = View.GONE
            binding.txtLocation.visibility = View.GONE
        }
        setupAboutCounter()
    }
    private fun setupAboutCounter() {
        binding.edtAnything.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val count = s?.length ?: 0
                binding.tvAnythingCounter.text = buildString {
                    append(count)
                    append(" / 1000")
                }

                if (count == 1000) {
                    binding.tvAnythingCounter.setTextColor(ContextCompat.getColor(this@Step5Activity, R.color.red))
                } else {
                    binding.tvAnythingCounter.setTextColor(ContextCompat.getColor(this@Step5Activity, R.color.grey))
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }


    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
                    onBackPressEvents()
        }


    }
    private fun onBackPressEvents() {
        val savedExpCount = getIntDataFromPreferences("KEY_EXP_COUNT")
        expCount = if (savedExpCount > 0) savedExpCount else 1

        if (isLocalWorker()) {
            if (expCount > 1) {
                // Navigate back to the last added Work Experience (e.g., WE3)
                val intent = Intent(this, AddNewExperienceActivity::class.java)
                    .putExtra(Constants.INTENT_KEY_DATA_THREE, false)
                    .putExtra(Constants.INTENT_KEY_DATA_NINE, 4)
                    .putExtra(Constants.INTENT_KEY_EXP_NUMBER, expCount)
                startActivity(intent)
                endAct(this@Step5Activity)
            } else {
                // No extra WE added, go back to Step4 (Current Contract)
                startActivity(
                    Intent(this@Step5Activity, Step4Activity::class.java)
                )
                endAct(this@Step5Activity)
            }
        } else {
            val intent = Intent(this, AddNewExperienceActivity::class.java)
                .putExtra(Constants.INTENT_KEY_DATA_THREE, false)
                .putExtra(Constants.INTENT_KEY_DATA_NINE, 4)
                .putExtra(Constants.INTENT_KEY_EXP_NUMBER, expCount)
            startActivity(intent)
            endAct(this@Step5Activity)
        }
    }

    internal fun select(status: Int) {
        updateUI(status)
    }
    private fun updateUI(status: Int) {
        // Define mappings for the components related to each status
        val statusMapping = mapOf(
            yes to Triple(binding.txtRefYes, binding.txtRefNo, null),
            no to Triple(binding.txtRefNo, binding.txtRefYes, null),
            bornBabyYes to Triple(binding.txtNewbornYes, binding.txtNewbornNo, binding.txtNewbornConsider),
            bornBabyNo to Triple(binding.txtNewbornNo, binding.txtNewbornYes, binding.txtNewbornConsider),
            bornBabyConsider to Triple(binding.txtNewbornConsider, binding.txtNewbornNo, binding.txtNewbornYes),
            divisibilityYes to Triple(binding.txtDisabilityYes, binding.txtDisabilityNO, binding.txtDisabilityConsider),
            divisibilityNo to Triple(binding.txtDisabilityNO, binding.txtDisabilityYes, binding.txtDisabilityConsider),
            divisibilityConsider to Triple(binding.txtDisabilityConsider, binding.txtDisabilityNO, binding.txtDisabilityYes),
            roomYes to Triple(binding.txtRoomYes, binding.txtRoomNo, binding.txtRoomConsider),
            roomNo to Triple(binding.txtRoomNo, binding.txtRoomYes, binding.txtRoomConsider),
            roomConsider to Triple(binding.txtRoomConsider, binding.txtRoomNo, binding.txtRoomYes),
            helperYes to Triple(binding.txtHelperYes, binding.txtHelperNo, binding.txtHelperConsider),
            helperNo to Triple(binding.txtHelperNo, binding.txtHelperYes, binding.txtHelperConsider),
            helperConsider to Triple(binding.txtHelperConsider, binding.txtHelperNo, binding.txtHelperYes),
            elderCareYes to Triple(binding.txtElderlyCareYes, binding.txtElderlyCareNO, binding.txtElderlyCareConsider),
            elderCareNo to Triple(binding.txtElderlyCareNO, binding.txtElderlyCareYes, binding.txtElderlyCareConsider),
            elderCareConsider to Triple(binding.txtElderlyCareConsider, binding.txtElderlyCareNO, binding.txtElderlyCareYes)
        )

        // Retrieve the relevant components based on the status
        val components = statusMapping[status] ?: return

        // Update UI for the selected status
        updateComponentUI(
            selected = components.first,
            unselected1 = components.second,
            unselected2 = components.third
        )
    }
    private fun updateComponentUI(
        selected: TextView,
        unselected1: TextView,
        unselected2: TextView?
    ) {
        // Update selected component
        selected.setTextColor(ContextCompat.getColor(this, R.color.black))
        selected.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)

        // Update unselected components
        unselected1.setTextColor(ContextCompat.getColor(this, R.color._898989))
        unselected1.setBackgroundResource(0)
        unselected2?.let {
            it.setTextColor(ContextCompat.getColor(this, R.color._898989))
            it.setBackgroundResource(0)
        }
    }
    private fun checkBasicFields():Boolean {
        var isValidated = true

        if (interviewMap.isEmpty()) {
            binding.txtErrorInterview.visibility = View.VISIBLE
            binding.txtErrorNext.visibility = View.VISIBLE
            binding.txtInterview.setBackgroundRes(R.drawable.drawable_border_red_white_25)
            scrollToPosition(binding.txtTitleInterview, binding.scrollView)
            isValidated = false
        }

        if (isLocalWorker() && locationId.isEmpty()) {
            binding.txtErrorLocation.visibility = View.VISIBLE
            binding.txtErrorNext.visibility = View.VISIBLE
            binding.txtLocation.setBackgroundRes(R.drawable.drawable_border_red_white_25)
            scrollToPosition(binding.txtLocation, binding.scrollView)
            isValidated = false
        }

        if (dayOffId == 0) {
            binding.txtErrorDayOff.visibility = View.VISIBLE
            binding.txtErrorNext.visibility = View.VISIBLE
            binding.txtDayOff.setBackgroundRes(R.drawable.drawable_border_red_white_25)
            scrollToPosition(binding.txtTitleDayOff, binding.scrollView)
            isValidated = false
        }
       return isValidated
    }

    private fun apiUpdateStep5(requestBuilder: ProfileRequest) {
        viewModel.updateProfile(requestBuilder, this).observeResource(this) {
            if (it.data?.status != null) {
                if (it.data.status!!) {
                    goToNextScreen()
                } else {
                    onInfo(it.data.message)
                }
            }
        }
    }

    private fun goToNextScreen() {
        startActivity(
            Intent(
                this@Step5Activity,
                AlmostFinishedActivity::class.java
            )
        )
        startAct(this)
    }


    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is RolesResponse) {
            when (view.id) {
                R.id.containerMain -> {
                    when (openDialog) {
                        "DayOff" -> {
                            binding.txtErrorDayOff.visibility = View.GONE
                            binding.txtErrorNext.visibility = View.GONE
                            dayOffId = `object`.id
                            if (lastDayOffId != -1) {
                                dayOffList[lastDayOffId].isSelect = false
                                adapterDialog.notifyItemChanged(lastDayOffId)
                            }
                            dayOffList[dayOffList.indexOf(`object`)].isSelect = true
                            lastDayOffId = dayOffList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastDayOffId)
                            if(lastDayOffId != -1){
                                binding.txtDayOff.text =
                                    dayOffList[lastDayOffId].name
                                binding.txtDayOff.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                            }
                            if (this::dialogBuilder.isInitialized && alertDialog.isShowing) {
                                alertDialog.dismiss()
                            }
                        }
                        "Location" -> {
                            binding.txtErrorLocation.visibility = View.GONE
                            binding.txtErrorNext.visibility = View.GONE
                            if (`object`.id == 0) {
                                locationKeysMap.clear()
                                if (!interviewLocationList[interviewLocationList.indexOf(`object`)].isSelect) {
                                    for (item in interviewLocationList) {
                                        item.isSelect = false
                                    }
                                    interviewLocationList[interviewLocationList.indexOf(`object`)].isSelect =
                                        true
                                    locationKeysMap[`object`.id] = `object`.name
                                } else {
                                    interviewLocationList[interviewLocationList.indexOf(`object`)].isSelect =
                                        false
                                    locationKeysMap.remove(`object`.id)
                                    adapterDialog.notifyItemChanged(0)
                                    adapterDialog.notifyItemChanged(interviewLocationList.indexOf(`object`))
                                }
                                //noinspection NotifyDataSetChanged
                                adapterDialog.notifyDataSetChanged()
                            } else {
                                if (!interviewLocationList[interviewLocationList.indexOf(`object`)].isSelect) {
                                    interviewLocationList[interviewLocationList.indexOf(`object`)].isSelect =
                                        true
                                    locationKeysMap[`object`.id] = `object`.name
                                } else {
                                    interviewLocationList[interviewLocationList.indexOf(`object`)].isSelect =
                                        false
                                    locationKeysMap.remove(`object`.id)
                                }
                                interviewLocationList[0].isSelect =
                                    false
                                locationKeysMap.remove(0)
                             //   interviewMap.remove(1)
                                adapterDialog.notifyItemChanged(0)
                                adapterDialog.notifyItemChanged(interviewLocationList.indexOf(`object`))
                            }


                        }
                        "InterviewDay" -> {
                            binding.txtErrorInterview.visibility = View.GONE
                            binding.txtErrorNext.visibility = View.GONE
                            if (`object`.id == 8) {
                                interviewMap.clear()
                                if (!interviewDay[interviewDay.indexOf(`object`)].isSelect) {
                                    for (item in interviewDay) {
                                        item.isSelect = false
                                    }
                                    interviewDay[interviewDay.indexOf(`object`)].isSelect =
                                        true
                                    interviewMap[`object`.id] = `object`.name
                                } else {
                                    interviewDay[interviewDay.indexOf(`object`)].isSelect =
                                        false
                                    interviewMap.remove(`object`.id)
                                }
                                //noinspection NotifyDataSetChanged
                                adapterDialog.notifyDataSetChanged()

                            } else {
                                if (interviewDay[7].isSelect) {
                                    interviewDay[7].isSelect =
                                        false
                                    interviewMap.remove(8)
                                }
                                if (!interviewDay[interviewDay.indexOf(`object`)].isSelect) {
                                    interviewDay[interviewDay.indexOf(`object`)].isSelect =
                                        true
                                    interviewMap[`object`.id] = `object`.name
                                } else {
                                    interviewDay[interviewDay.indexOf(`object`)].isSelect =
                                        false
                                    interviewMap.remove(`object`.id)
                                }

                                interviewMap.remove(8)
                                adapterDialog.notifyItemChanged(7)
                                adapterDialog.notifyItemChanged(interviewDay.indexOf(`object`))
                            }
                        }
                    }
                }
            }
        }
    }


    internal fun getProfile() {
        viewModel.getProfileData(this@Step5Activity)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        setProfileData(it.data.dataObject)
                    } else {
                        onInfo(it.data.message!!)
                    }
                }
            }
    }

}
