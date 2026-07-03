package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep2Binding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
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
class Step2Activity : BaseActivity(), OnItemClickListener<BaseModel> {

    lateinit var binding: ActivityStep2Binding

    private var weightID = "1"
    private var chiCount = ""
    lateinit var userModel: UserViewModel
    lateinit var viewModel: ApiViewModel
    internal lateinit var maritalStatusList: ArrayList<RolesResponse>
    internal lateinit var childAgeList: ArrayList<RolesResponse>
    internal lateinit var heightList: ArrayList<RolesResponse>
    private lateinit var weightList: ArrayList<RolesResponse>
    internal lateinit var religionList: ArrayList<RolesResponse>
    internal lateinit var languageList: ArrayList<RolesResponse>
    internal lateinit var courseList: ArrayList<RolesResponse>
    internal lateinit var educationList: ArrayList<RolesResponse>
    internal lateinit var experienceList: ArrayList<RolesResponse>
    private var maritalId = 0
    internal var childAgeId = 0
    internal var heightId = 0
    private var religionId = 0
    internal var languageId = ""
    internal var courseId = ""
    private var educationId = 0
    private var lastMarital = 0
    internal var lastChildAge = 0
    internal var lastHeight = 0
    private var lastReligion = 0
    private var lastLanguage = 0
    private var lastEducation = 0
    internal var lastExperience = 0
    internal var expId = 2
    var openDialog = ""
    private var weight ="0"
    internal lateinit var childAgeDialog: androidx.appcompat.app.AlertDialog
    internal lateinit var childAgeDialogBuilder: androidx.appcompat.app.AlertDialog.Builder
    // Exposed for Step2Dialogs.kt: a lateinit `this::foo.isInitialized` check can't run from an
    // extension in another file (AN-27).
    internal val isChildAgeDialogBuilderInitialized get() = this::childAgeDialogBuilder.isInitialized
    lateinit var adapterDialog: RecyclerViewAdapter<BaseModel>
    var linearLayoutManagerDialog: LinearLayoutManager? = null
    internal val languageMap: HashMap<Int, String> = HashMap()
    internal val courseMap: HashMap<Int, String> = HashMap()
    private var loginModel = LoginResponse()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_step2)
        FontManager.applyLocalizedFont(binding.root,this)
        setupToolbar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    private fun setupToolbar() {
        binding.toolBar.tvTitle.text = getString(R.string.step_2_of_5)
        binding.toolBar.ivBack.visibility = View.VISIBLE
        statusBarColor(R.color.white)
    }

    private fun init() {
        maritalStatusList = arrayListOf()
        childAgeList = arrayListOf()
        heightList = arrayListOf()
        weightList = arrayListOf()
        religionList = arrayListOf()
        languageList = arrayListOf()
        courseList = arrayListOf()
        educationList = arrayListOf()
        experienceList = arrayListOf()
        binding.toolBar.ivRightStep.setBackgroundRes(R.drawable.ic_step_2)
        binding.toolBar.ivRightStep.visibility = View.VISIBLE
        setToolBarTitleCenter( binding.toolBar.tvTitle)
        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 2)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        binding.txtWorkExp.text = getString(R.string._2_years)
        binding.txtOldestChild.isClickable = false
        Utils.focusCardViewColorChange(binding.addWeightLayout.cardWeight,binding.addWeightLayout.txtWeight,this)


        binding.addWeightLayout.txtWeight.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                 weight = s.toString().trim()
                if (weight.isEmpty() || (weight.isNotEmpty() && weight.toInt() == 0)) {
                    binding.addWeightLayout.txtErrorWeight.visibility = View.VISIBLE
                    binding.addWeightLayout.txtErrorWeight.text =
                        getString(R.string.please_enter_weight)
                } else if(s.toString().toInt()>149) {
                    binding.addWeightLayout.txtErrorWeight.visibility = View.VISIBLE
                    binding.addWeightLayout.txtErrorWeight.text =
                        getString(R.string.the_weight_should_be_less_than_150)
                    binding.addWeightLayout.cardWeight.strokeColor = ContextCompat.getColor(this@Step2Activity, R.color.red)
                    binding.addWeightLayout.cardWeight.strokeWidth =resources.getDimension(R.dimen._1sdp).toInt()

                }else{
                    binding.addWeightLayout.txtErrorWeight.visibility = View.GONE
                    binding.addWeightLayout.cardWeight.strokeColor = ContextCompat.getColor(this@Step2Activity, R.color._009AFA)
                    binding.addWeightLayout.cardWeight.strokeWidth =resources.getDimension(R.dimen._2sdp).toInt()
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
                binding.addWeightLayout.txtErrorWeight.visibility = View.GONE
                binding.addWeightLayout.cardWeight.strokeColor = ContextCompat.getColor(this@Step2Activity, R.color._EAEAEA)

            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            }
        })
        getMaritalStatus()

    }

    override fun onResume() {
        super.onResume()
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            internetDialogDismiss()
        } else {
            internetDialogShow()
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                startActivity(Intent(this@Step2Activity, Step1Activity::class.java))
                endAct(this)
                finish()
            }
            R.id.btnBroMin -> {
                val broCount = binding.txtBroCount.text.toString().toInt()
                if (broCount != 0) {
                    val count = broCount - 1
                    binding.txtBroCount.text = "$count"
               }
            }
            R.id.btnBroPlus -> {
                val broCount = binding.txtBroCount.text.toString().toInt()
                if (broCount != 15) {
                    val count = broCount + 1
                    binding.txtBroCount.text = "$count"

                }
            }
            R.id.btnChiMin -> {
                val sisCount = binding.txtChiCount.text.toString().toInt()
                if (sisCount != 0) {
                    val count = sisCount - 1
                    binding.txtChiCount.text = "$count"

                    if (count == 0) {
                        childAgeId = 0
                        lastChildAge = 0
                        binding.txtChild.visibility = View.GONE
                        binding.txtOldestChild.visibility = View.GONE
                        binding.txtOldestChild.setHint(R.string.please_select)
                        binding.txtOldestChild.text = ""
                        binding.txtOldestChild.isClickable = false
                        binding.txtErrorChild.visibility = View.GONE
                    }
                }
            }
            R.id.btnChiPlus -> {
                val sisCount: String = binding.txtChiCount.text.toString()
                if (sisCount.toInt() != 15) {
                    val count = sisCount.toInt() + 1
                    binding.txtChiCount.text ="$count"
                    if (count > 0) {
                        binding.txtChild.visibility = View.VISIBLE
                        binding.txtOldestChild.visibility = View.VISIBLE
                        binding.txtOldestChild.isClickable = true
                    }
                }
            }
            R.id.txtMaritalStatus -> {
                if (maritalStatusList.isNotEmpty()) {
                    openDialog = "MaritalStatus"
                    childAgeDialog(
                        resources.getString(R.string.marital_status),
                        maritalStatusList, binding.txtMaritalStatus
                    )
                }
            }

            R.id.txtOldestChild -> {
                if (childAgeList.isNotEmpty()) {
                    openDialog = "ChildAge"
                    childAgeDialog(
                        resources.getString(R.string.age_of_my_oldest_child),
                        childAgeList, binding.txtOldestChild
                    )
                }else{
                    binding.txtErrorChild.visibility = View.VISIBLE
                    binding.txtErrorNext.visibility = View.VISIBLE
                    binding.txtOldestChild.setBackgroundRes(R.drawable.drawable_border_red_white_25)
                }
            }
            R.id.txtHeight -> {
                if (heightList.isNotEmpty()) {
                    openDialog = "Height"
                    childAgeDialog(
                        resources.getString(R.string.my_height),
                        heightList, binding.txtHeight
                    )
                }
            }
            R.id.txtReligion -> {
                if (religionList.isNotEmpty()) {
                    openDialog = "Religion"
                    childAgeDialog(
                        resources.getString(R.string.religion),
                        religionList, binding.txtReligion
                    )

                }
            }
            R.id.txtLanguage -> {
                if (languageList.isNotEmpty()) {
                    openDialog = "Language"
                    childAgeDialog(
                        resources.getString(R.string.language),
                        languageList, binding.txtLanguage
                    )
                }
            }
            R.id.txtCourse -> {
                if (courseList.isNotEmpty()) {
                    openDialog = "Course"
                    childAgeDialog(
                        resources.getString(R.string.special_course),
                        courseList, binding.txtCourse
                    )
                }
            }
            R.id.txtEducation -> {
                if (educationList.isNotEmpty()) {
                    openDialog = "Education"
                    childAgeDialog(
                        resources.getString(R.string.education),
                        educationList, binding.txtEducation
                    )
                }
            }
            R.id.txtWorkExp -> {
                if (experienceList.isNotEmpty()) {
                    openDialog = "Experience"
                    childAgeDialog(
                        resources.getString(R.string.experience),
                        experienceList, binding.txtWorkExp
                    )
                }
            }
            R.id.txtKg -> {
                weightID = "1"
            }
            R.id.btnNext -> {
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                   if(checkBasicFields()){
                       binding.txtErrorNext.visibility = View.GONE
                       val requestBuilder = ProfileRequest()
                       val siblingCount: String = binding.txtBroCount.text.toString()
                       requestBuilder.step = 3
                       requestBuilder.work_experience = expId
                       if (courseMap.isNotEmpty()) {
                           requestBuilder.special_course = courseId
                       }
                       requestBuilder.weight_measurement = weightID
                       requestBuilder.siblings_count = siblingCount.toInt()
                       requestBuilder.religion = religionId
                       requestBuilder.children_count = chiCount.toInt()
                       if (chiCount.toInt() > 0) {
                           requestBuilder.oldest_child_age = childAgeId
                       }
                       requestBuilder.education = educationId
                       requestBuilder.marital_status = maritalId
                       requestBuilder.spoken_language = languageId
                       requestBuilder.height = heightId

                       requestBuilder.weight = binding.addWeightLayout.txtWeight.text.toString().toInt()
                       if (educationId == 4) {
                           startActivity(Intent(this@Step2Activity, CollegeActivity::class.java)
                           .withSerialized(Constants.INTENT_KEY_DATA, requestBuilder)
                           .withSerialized(Constants.INTENT_KEY_DATA_TWO, loginModel))
                           startAct(this)
                       } else {
                           if (Utils.isNetworkAvailableWithoutMessage(this)) {
                               apiUpdateStep2(requestBuilder)
                           } else {
                               internetDialogShow()
                           }
                       }
                   }
                } else {
                    internetDialogShow()
                }
            }
        }
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            startActivity(
                Intent(
                    this@Step2Activity,
                    Step1Activity::class.java
                )
            )
            endAct(this@Step2Activity)
            finish()
        }
    }


    private fun checkBasicFields():Boolean {
        var isValidated = true

        if (binding.txtWorkExp.text.toString().trim().isEmpty()) {
            binding.txtErrorExp.text = resources.getText(R.string.please_enter_work_experience)
            binding.txtErrorExp.visibility = View.VISIBLE
            binding.txtErrorNext.visibility = View.VISIBLE
             isValidated = false
        }
        if (educationId == 0) {
            binding.txtErrorEducation.visibility = View.VISIBLE
            binding.txtErrorNext.visibility = View.VISIBLE
            binding.txtEducation.setBackgroundRes(R.drawable.drawable_border_red_white_25)
            scrollToPosition(binding.txtTitleCourse, binding.scrollView)
            isValidated = false
        }
        if (languageId.isEmpty()) {
            binding.txtErrorLanguage.visibility = View.VISIBLE
            binding.txtErrorNext.visibility = View.VISIBLE
            binding.txtLanguage.setBackgroundRes(R.drawable.drawable_border_red_white_25)
            scrollToPosition(binding.txtTitleLanguage, binding.scrollView)
            isValidated = false
        }
        if (religionId == 0) {
            binding.txtErrorReligion.visibility = View.VISIBLE
            binding.txtErrorNext.visibility = View.VISIBLE
            binding.txtReligion.setBackgroundRes(R.drawable.drawable_border_red_white_25)
            scrollToPosition(binding.txtTitleReligion, binding.scrollView)
            isValidated = false
        }
        if (binding.addWeightLayout.txtWeight.text.toString() == "" || weight=="0") {
            binding.addWeightLayout.txtErrorWeight.text = getString(R.string.please_enter_weight)
            binding.addWeightLayout.txtErrorWeight.visibility = View.VISIBLE
            binding.addWeightLayout.cardWeight.strokeColor = ContextCompat.getColor(this@Step2Activity, R.color.red)
            binding.addWeightLayout.cardWeight.strokeWidth =resources.getDimension(R.dimen._1sdp).toInt()
            binding.txtErrorNext.visibility = View.VISIBLE
            scrollToPosition(binding.addWeightLayout.txtTitleWeight, binding.scrollView)
            isValidated = false
        }
        if(weight!="" && weightID.toInt() > 149){
            binding.addWeightLayout.txtErrorWeight.visibility = View.VISIBLE
            binding.addWeightLayout.txtErrorWeight.text = getString(R.string.the_weight_should_be_less_than_150)
            binding.addWeightLayout.cardWeight.strokeColor = ContextCompat.getColor(this@Step2Activity, R.color.red)
            binding.addWeightLayout.cardWeight.strokeWidth =resources.getDimension(R.dimen._1sdp).toInt()
            scrollToPosition(binding.addWeightLayout.txtTitleWeight, binding.scrollView)
            isValidated = false
        }
        if (heightId == 0) {
            binding.txtErrorHeight.visibility = View.VISIBLE
            binding.txtErrorNext.visibility = View.VISIBLE
            binding.txtHeight.setBackgroundRes(R.drawable.drawable_border_red_white_25)
            scrollToPosition(binding.txtTitleHeight, binding.scrollView)
            isValidated = false
        }
        chiCount = binding.txtChiCount.text.toString()
        if (chiCount.toInt() != 0) {
            if (childAgeId == 0) {
                binding.txtErrorChild.visibility = View.VISIBLE
                binding.txtErrorNext.visibility = View.VISIBLE
                binding.txtOldestChild.setBackgroundRes(R.drawable.drawable_border_red_white_25)
                scrollToPosition(binding.txtChild, binding.scrollView)
                isValidated = false
            }
        }
        if (maritalId == 0) {
            binding.txtErrorMarital.visibility = View.VISIBLE
            binding.txtErrorNext.visibility = View.VISIBLE
            binding.txtMaritalStatus.setBackgroundRes(R.drawable.drawable_border_red_white_25)
            isValidated = false
        }
//        if (courseId == "") {
//            binding.txtErrorCourse.visibility = View.VISIBLE
//            binding.txtErrorNext.visibility = View.VISIBLE
//            binding.txtCourse.background =
//                ContextCompat.getDrawable(
//                    this@Step2Activity,
//                    R.drawable.drawable_border_red_white_25
//                )
//            isValidated = false
//        }
      return isValidated
    }



    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is RolesResponse) {
            when (view.id) {
                R.id.containerMain -> {
                    when (openDialog) {
                        "MaritalStatus" -> {
                            maritalId = `object`.id
                            if (lastMarital != -1) {
                                maritalStatusList[lastMarital].isSelect = false
                                adapterDialog.notifyItemChanged(lastMarital)
                            }
                            maritalStatusList[maritalStatusList.indexOf(`object`)].isSelect = true
                            lastMarital = maritalStatusList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastMarital)
                            if (lastMarital != -1) {
                                maritalId = maritalStatusList[lastMarital].id
                                binding.txtErrorMarital.visibility = View.GONE
                                binding.txtErrorNext.visibility = View.GONE
                                binding.txtMaritalStatus.text = maritalStatusList[lastMarital].name
                                binding.txtMaritalStatus.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                            }
                            if (this::childAgeDialogBuilder.isInitialized && childAgeDialog.isShowing) {
                                childAgeDialog.dismiss()
                            }
                        }
                        "ChildAge" -> {
                            if (lastChildAge != -1) {
                                childAgeList[lastChildAge].isSelect = false
                                adapterDialog.notifyItemChanged(lastChildAge)
                            }
                            childAgeList[childAgeList.indexOf(`object`)].isSelect = true
                            lastChildAge = childAgeList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastChildAge)
                        }
                        "Height" -> {
                            if (lastHeight != -1) {
                                heightList[lastHeight].isSelect = false
                                adapterDialog.notifyItemChanged(lastHeight)
                            }
                            heightList[heightList.indexOf(`object`)].isSelect = true
                            lastHeight = heightList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastHeight)
                        }
                        "Religion" -> {
                            if (lastReligion != -1) {
                                religionList[lastReligion].isSelect = false
                                adapterDialog.notifyItemChanged(lastReligion)
                            }
                            religionList[religionList.indexOf(`object`)].isSelect = true
                            lastReligion = religionList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastReligion)
                            religionId = religionList[lastReligion].id
                            binding.txtErrorReligion.visibility = View.GONE
                            if (lastReligion != -1) {
                                religionId = religionList[lastReligion].id
                                binding.txtErrorReligion.visibility = View.GONE
                                binding.txtErrorNext.visibility = View.GONE
                                binding.txtReligion.text = religionList[lastReligion].name
                                binding.txtReligion.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                                if (this::childAgeDialogBuilder.isInitialized && childAgeDialog.isShowing) {
                                    childAgeDialog.dismiss()
                                }
                            }
                        }
                        "Language" -> {
                 /*           if (lastLanguage != -1) {
                                languageList[lastLanguage].isSelect = false
                                adapterDialog.notifyItemChanged(lastLanguage)
                            }
                            languageList[languageList.indexOf(`object`)].isSelect = true
                            lastLanguage = languageList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastLanguage)
                            languageId = languageList[lastLanguage].id.toString()
                            binding.txtErrorLanguage.visibility = View.GONE
                            if (lastLanguage != -1) {
                                languageId = languageList[lastLanguage].id.toString()
                                binding.txtErrorLanguage.visibility = View.GONE
                                binding.txtErrorNext.visibility = View.GONE
                                binding.txtLanguage.text = languageList[lastLanguage].name
                                binding.txtLanguage.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                                if (this::childAgeDialogBuilder.isInitialized && childAgeDialog.isShowing) {
                                    childAgeDialog.dismiss()
                                }
                            }*/
                            if (!languageList[languageList.indexOf(`object`)].isSelect) {
                                languageList[languageList.indexOf(`object`)].isSelect = true
                                languageMap[`object`.id] = `object`.name
                            } else {
                                languageList[languageList.indexOf(`object`)].isSelect = false
                                languageMap.remove(`object`.id)
                            }
                            adapterDialog.notifyItemChanged(languageList.indexOf(`object`))

                        }
                        "Course" -> {
                            if (`object`.id == 0) {
                                courseMap.clear()
                                if (!courseList[courseList.indexOf(`object`)].isSelect) {
                                    for (item in courseList) {
                                        item.isSelect = false
                                    }
                                    courseList[courseList.indexOf(`object`)].isSelect = true
                                    courseMap[`object`.id] = `object`.name
                                } else {
                                    courseList[courseList.indexOf(`object`)].isSelect = false
                                    courseMap.remove(`object`.id)
                                }
                                //noinspection NotifyDataSetChanged
                                adapterDialog.notifyDataSetChanged()

                            } else {
                                if (courseList[5].isSelect) {
                                    courseList[5].isSelect =
                                        false
                                    courseMap.clear()
                                }

                                if (!courseList[courseList.indexOf(`object`)].isSelect) {
                                    courseList[courseList.indexOf(`object`)].isSelect =
                                        true
                                    courseMap[`object`.id] = `object`.name
                                } else {
                                    courseList[courseList.indexOf(`object`)].isSelect =
                                        false
                                    courseMap.remove(`object`.id)
                                }

                                courseMap.remove(0)
                                adapterDialog.notifyItemChanged(5)
                                adapterDialog.notifyItemChanged(courseList.indexOf(`object`))
                            }
                        }
                        "Education" -> {
                            if (lastEducation != -1) {
                                educationList[lastEducation].isSelect = false
                                adapterDialog.notifyItemChanged(lastEducation)
                            }
                            educationList[educationList.indexOf(`object`)].isSelect = true
                            lastEducation = educationList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastEducation)
                            if (lastEducation != -1) {
                                educationId = educationList[lastEducation].id
                                binding.txtErrorEducation.visibility = View.GONE
                                binding.txtErrorNext.visibility = View.GONE
                                educationList[lastEducation].name
                                    .also { binding.txtEducation.text = it }
                                binding.txtEducation.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                                if (this::childAgeDialogBuilder.isInitialized && childAgeDialog.isShowing) {
                                    childAgeDialog.dismiss()
                                }
                            }
                        }
                        "Experience" -> {
                            if (lastExperience != -1) {
                                experienceList[lastExperience].isSelect = false
                                adapterDialog.notifyItemChanged(lastExperience)
                            }
                            experienceList[experienceList.indexOf(`object`)].isSelect = true
                            lastExperience = experienceList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastExperience)
                        }
                    }
                }
            }
        }
    }



    private fun apiUpdateStep2(requestBuilder: ProfileRequest) {
        viewModel.updateProfile(requestBuilder, this).observeResource(this) {
            if (it.data?.status != null) {
                if (it.data.status!!) {
                    goToNextScreen(it.data.dataObject)
                } else {
                    onInfo(it.data.message)
                }
            }
        }
    }

    private fun goToNextScreen(response: LoginResponse?) {
        if (response != null /*&& response.step == 3*/) {
            startActivity(
                Intent(
                    this@Step2Activity,
                    Step3Activity::class.java
                )

            )
        }
        startAct(this)
    }

    internal fun getProfile() {
        viewModel.getProfileData(this@Step2Activity)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        loginModel = it.data.dataObject!!
                        setProfileData(it.data.dataObject)
                    } else {
                        onInfo(it.data.message!!)
                    }
                }
            }
    }

    private fun setProfileData(dataObject: LoginResponse?) {
        if (dataObject!!.worker != null) {

            if (dataObject.worker.maritalStatus != null && dataObject.worker.maritalStatus != 0) {
                maritalId = dataObject.worker.maritalStatus
                lastMarital = maritalId - 1
                for (role in maritalStatusList) {
                    role.isSelect = role.id == maritalId
                }
                binding.txtMaritalStatus.text = maritalStatusList[lastMarital].name
                binding.txtMaritalStatus.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            }
            dataObject.worker.siblingsCount!!.toString().also { binding.txtBroCount.text = it }
            dataObject.worker.childrenCount!!.toString().also { binding.txtChiCount.text = it }
            val child = binding.txtChiCount.text.toString().toInt()
            if (child != 0) {
                childAgeId = dataObject.worker.oldestChildAge!!
                lastChildAge = childAgeId - 1
                for (role in childAgeList) {
                    role.isSelect = role.id == childAgeId
                }
                if(lastChildAge>21){
                    lastChildAge = 20
                }
                binding.txtOldestChild.text = childAgeList[lastChildAge].name
                binding.txtChild.visibility = View.VISIBLE
                binding.txtOldestChild.visibility = View.VISIBLE
                binding.txtOldestChild.isClickable = true
                binding.txtOldestChild.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            } else {
                childAgeId = 0
                lastChildAge = 0
                binding.txtOldestChild.setHint(R.string.please_select)
                binding.txtOldestChild.text = ""
                binding.txtOldestChild.isClickable = false
                binding.txtErrorChild.visibility = View.GONE
            }
            if (dataObject.worker.height != null && dataObject.worker.height != 0) {
                heightId = dataObject.worker.height
                lastHeight = heightId - 1
                for (role in heightList) {
                    role.isSelect = role.id == heightId
                }
                binding.txtHeight.text = heightList[lastHeight].name
                binding.txtHeight.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            }
            if (dataObject.worker.weight != null && dataObject.worker.weight != 0) {
                binding.addWeightLayout.txtWeight.setText(with(dataObject) { worker!!.weight.toString() })
            }

                weightID = "1"

            if (dataObject.worker.religion != null && dataObject.worker.religion != 0) {
                religionId = dataObject.worker.religion
                lastReligion = religionId - 1
                for (role in religionList) {
                    role.isSelect = role.id == religionId
                }
                binding.txtReligion.text = religionList[lastReligion].name
                binding.txtReligion.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            }
            if (dataObject.worker.spokenLanguage != null) {
                languageId = dataObject.worker.spokenLanguage

                if (languageId.isNotEmpty()) {
                    if(!languageId.contains(",")){
                        lastLanguage = languageId.toInt() - 1
                    }
                    val ids = languageId.split(",")
                    var names = ""
                    for (role in languageList) {
                        for (id in ids) {
                            if (role.id == id.toInt()) {
                                role.isSelect = true
                                languageMap[role.id] = role.name
                                names = names + role.name + ", "
                            }
                        }
                    }
                    if (names.isNotEmpty()) {
                        names = names.dropLast(2)
                    }
                    binding.txtLanguage.text = names
                    binding.txtLanguage.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                }
            }


            if (dataObject.worker.specialCourse != null) {
                courseId = dataObject.worker.specialCourse
            }
            var names1 = ""

            if (courseId.isNotEmpty() && courseId != "None") {

                val ids1 = courseId.split(",")

                for (role in courseList) {
                    for (id in ids1) {

                        val courseIdInt = id.toIntOrNull() ?: continue

                        if (role.id == courseIdInt) {
                            role.isSelect = true
                            courseMap[role.id] = role.name
                            names1 += role.name + ", "
                        }
                    }
                }
            }

            if (names1.isNotEmpty()) {
                names1 = names1.dropLast(2)
            }

            binding.txtCourse.text = names1
            if (names1.trim().isNotEmpty()) {
                binding.txtCourse.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            }
            if (dataObject.worker.education != null && dataObject.worker.education != 0) {
                educationId = dataObject.worker.education
                lastEducation = educationId - 1
                for (role in educationList) {
                    role.isSelect = role.id == educationId
                }
                binding.txtEducation.text = educationList[lastEducation].name
                binding.txtEducation.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            }
            if (dataObject.worker.workExperience != null ) {
                if(dataObject.worker.workExperience==0){
                    dataObject.worker.workExperience = 2
                }else{
                    lastExperience =  dataObject.worker.workExperience!! -2
                }
                binding.txtWorkExp.text = buildString {
                    append(dataObject.worker.workExperience.toString())
                    append(" "+getString(R.string.years))
                }
                binding.txtWorkExp.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            }
        }
    }
}
