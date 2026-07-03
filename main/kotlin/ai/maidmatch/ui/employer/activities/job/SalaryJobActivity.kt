package ai.maidmatch.ui.employer.activities.job
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.api.request.JobRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivitySalaryJobBinding
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.ui.dialogs.DialogSelection
import ai.maidmatch.ui.employer.activities.ExpectedSalaryActivity
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider

@AndroidEntryPoint
class SalaryJobActivity : BaseActivity() {

    lateinit var binding: ActivitySalaryJobBinding
    var anything: String = ""
    var request = JobRequest()
    private var requestTagSalary = 1003
    private lateinit var salaryList: java.util.ArrayList<RolesResponse>
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    private var selectedModelSalary: RolesResponse? = null
    private var minSalary: Int = 0
    private var maxSalary: Int = 0
    private var fixedSalary: Int = 0
    private var minSalaryForRole: Int =4990
    private var maxSalaryForRole: Int = 20000
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_salary_job)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolBar()
       // setDataToViews()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun setUpToolBar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvTitle.text = ""
        Utils.setUpNextButton(
            binding.layoutNext.btnNext,
            getString(R.string._continue),
            binding.layoutNext.tvErrorMain,
            ""
        )
        binding.onClick = this
        Utils.focusCardViewColorChange(binding.salaryRangeLayout.layoutSalaryMin.cv,binding.salaryRangeLayout.layoutSalaryMin.et,this)

        Utils.focusCardViewColorChange(binding.salaryRangeLayout.layoutSalaryMax.cv,binding.salaryRangeLayout.layoutSalaryMax.et,this)
        statusBarColor(R.color.white)
    }

    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            request = intent.serializedExtra<JobRequest>(Constants.INTENT_KEY_DATA)!!
        }
//        (if (request.roleId == 1) {
//            4990
//        }
//        else {
//            8000
//        }).also { minSalaryForRole = it }

        salaryList = arrayListOf()
        binding.layoutSalary.linearLayout.setOnClickListener(this)
        binding.txtTitle.setOnClickListener(this)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getSalaryList()
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
              finish()
            }
            R.id.txtTitle -> {
                switchActivity(
                    Intent(this@SalaryJobActivity, ExpectedSalaryActivity::class.java)
                )
            }
            R.id.layoutSalary -> {
                if (salaryList.isNotEmpty()) {
                    val dialog = DialogSelection(
                        this,
                        requestTagSalary,
                        salaryList,
                        getString(R.string.expected_salary)
                    )
                    dialog.show(supportFragmentManager, "")
                }
            }
            R.id.btnNext -> {
                checkBasicFields()
            }
        }
    }

    private fun checkBasicFields() {
        binding.layoutNext.tvErrorMain.visibility = View.GONE
        request.expectedSalary = selectedModelSalary!!.id
        if (selectedModelSalary!!.id == 2) {


            // var minSalary = 0
            if (!Utils.validateEditText(
                    binding.salaryRangeLayout.layoutSalaryMin.et,
                    binding.salaryRangeLayout.tvErrorRangeMinSalary,
                    binding.layoutNext.tvErrorMain,
                    true,
                    0,
                    0
                )) {
                binding.salaryRangeLayout.tvErrorRangeMinSalary.text=
                    getString(R.string.please_enter_minimum_salary)

               return
            }
            else {
                minSalary = binding.salaryRangeLayout.layoutSalaryMin.et.text.toString().toInt()
                if(minSalary>=minSalaryForRole) {
                   request.minSalary = minSalary
                    binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.GONE

                }
                else{

                    binding.salaryRangeLayout.tvErrorRangeMinSalary.text =
                        getString(
                            R.string.salary_must_be_greater_then_4990
                        )
                    binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.VISIBLE
                   return
                }

            }
            if (!Utils.validateEditText(
                    binding.salaryRangeLayout.layoutSalaryMax.et,
                    binding.salaryRangeLayout.tvErrorRangeMinSalary,
                    binding.layoutNext.tvErrorMain,
                    true,
                    0,
                    0
                )
            ) {
                binding.salaryRangeLayout.tvErrorRangeMinSalary.text=
                    getString(R.string.please_enter_maximum_salary)

               return
            }
            else {
                maxSalary = binding.salaryRangeLayout.layoutSalaryMax.et.text.toString().toInt()

                if(maxSalary<=maxSalaryForRole ) {

                    if(maxSalary>minSalary){
                        binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.GONE
                        request.maxSalary = maxSalary
                    }else{
                        binding.salaryRangeLayout.tvErrorRangeMinSalary.text =
                            getString(R.string.maximum_salary_should_be_greater_than_minimum_salary)
                        binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.VISIBLE
                      return
                    }

                }
                else{
                    binding.salaryRangeLayout.tvErrorRangeMinSalary.text =
                        getString(
                            R.string.maximum_salary_should_be_not_greater_than_hkd,
                            maxSalaryForRole
                        )
                    binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.VISIBLE

                   return
                }

            }
        }
        else if (selectedModelSalary!!.id == 3) {

            if(binding.salaryRangeLayout.layoutSalaryMin.et.text.toString() == "") {
                binding.salaryRangeLayout.tvErrorRangeMinSalary.text =
                    getString(R.string.please_enter_the_fixed_amount)

                binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.VISIBLE
                return
            }else if(binding.salaryRangeLayout.layoutSalaryMin.et.text.toString().toInt()<minSalaryForRole){
                binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.VISIBLE
                binding.salaryRangeLayout.tvErrorRangeMinSalary.text = buildString {
        append(getString(R.string.salary_should_be_greater_than))
        append(minSalaryForRole)
        append(" HKD.")
    }

                return
            }
            binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.GONE
            request.fixedSalary = binding.salaryRangeLayout.layoutSalaryMin.et.text.toString().toInt()

        }

        goToNextScreen(request)
    }

    private fun goToNextScreen(request: JobRequest) {
        val intent = Intent()
        intent.withSerialized(Constants.INTENT_KEY_DATA, request)
        setResult(1008, intent)
        finish()
        endAct(this@SalaryJobActivity)
    }

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk && requestTagSalary == tag && extraData.roleModel != null) {
          //  binding.tvErrorExpectedSalary.visibility = View.GONE
            selectedModelSalary = extraData.roleModel
            binding.layoutSalary.tvSelection.text = selectedModelSalary!!.name
            Utils.validateSelection(
                salaryList,
                binding.layoutSalary.rlSelection,
                binding.tvErrorSalary,
                binding.layoutNext.tvErrorMain,
                false,
                R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                R.drawable.drawable_border_red_fafafa_25
            )
            setSalaryCell(selectedModelSalary!!.id)

        }
    }

    private fun setSalaryCell(id: Int) {
        selectedModelSalary = RolesResponse()
        selectedModelSalary!!.id = id
        when (id) {
            1 -> {
                binding.layoutSalary.tvSelection.text = salaryList[0].name
                salaryList[0].isSelect = true
                Utils.validateSelection(
                    salaryList,
                    binding.layoutSalary.rlSelection,
                    binding.tvErrorSalary,
                    binding.layoutNext.tvErrorMain,
                    false,
                    R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                    R.drawable.drawable_border_red_fafafa_25
                )
                binding.tvErrorSalary.visibility = View.INVISIBLE
                binding.salaryRangeLayout.llSalaryRange.visibility = View.INVISIBLE

            }
            2 -> {
                binding.layoutSalary.tvSelection.text = salaryList[1].name
                salaryList[1].isSelect = true
                Utils.validateSelection(
                    salaryList,
                    binding.layoutSalary.rlSelection,
                    binding.tvErrorSalary,
                    binding.layoutNext.tvErrorMain,
                    false,
                    R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                    R.drawable.drawable_border_red_fafafa_25
                )
                rangeSalaryLayout()

            }
            3 -> {
                binding.layoutSalary.tvSelection.text = salaryList[2].name
                salaryList[2].isSelect = true
                Utils.validateSelection(
                    salaryList,
                    binding.layoutSalary.rlSelection,
                    binding.tvErrorSalary,
                    binding.layoutNext.tvErrorMain,
                    false,
                    R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                    R.drawable.drawable_border_red_fafafa_25
                )
                fixedSalaryLayout()
            }
        }
    }

    private fun fixedSalaryLayout() {
        binding.tvErrorSalary.visibility = View.INVISIBLE
    //    binding.layoutSalary.tvSelection.text = selectedModelSalary!!.name
        binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.INVISIBLE
        binding.salaryRangeLayout.llSalaryRange.visibility = View.VISIBLE
        binding.salaryRangeLayout.minSalaryTxt.text = getString(R.string.fixed_amount)

        binding.salaryRangeLayout.layoutSalaryMin.et.hint = "$$minSalaryForRole"

        if(fixedSalary>0)
            binding.salaryRangeLayout.layoutSalaryMin.et.setText(fixedSalary.toString())
        else
            binding.salaryRangeLayout.layoutSalaryMin.et.setText("")

        binding.salaryRangeLayout.maxSalaryTxt.visibility = View.GONE
        binding.salaryRangeLayout.layoutSalaryMin.tv.text = getString(R.string.HKD)
        binding.salaryRangeLayout.layoutSalaryMin.tv.visibility = View.VISIBLE
        binding.salaryRangeLayout.layoutSalaryMax.tv.visibility = View.GONE
        binding.salaryRangeLayout.layoutSalaryMax.cv.visibility =View.GONE
        binding.salaryRangeLayout.layoutSalaryMax.et.visibility =View.GONE
        binding.salaryRangeLayout.layoutSalaryMax.tv.visibility =View.GONE

    }

    private fun rangeSalaryLayout() {
        binding.tvErrorSalary.visibility = View.INVISIBLE
        binding.salaryRangeLayout.llSalaryRange.visibility = View.VISIBLE
        binding.salaryRangeLayout.maxSalaryTxt.visibility = View.VISIBLE
        binding.salaryRangeLayout.layoutSalaryMax.cv.visibility =View.VISIBLE
        binding.salaryRangeLayout.layoutSalaryMin.et.hint = "$$minSalaryForRole"
      //  binding.salaryRangeLayout.layoutSalaryMax.et.setHint("$$maxSalaryForRole")
        binding.salaryRangeLayout.layoutSalaryMin.et.setText("")
        if(maxSalary>0) {
            binding.salaryRangeLayout.layoutSalaryMin.et.setText(minSalary.toString())
            binding.salaryRangeLayout.layoutSalaryMax.et.setText(maxSalary.toString())
        }
        binding.salaryRangeLayout.layoutSalaryMin.tv.visibility = View.VISIBLE
        binding.salaryRangeLayout.layoutSalaryMax.tv.visibility = View.VISIBLE
        binding.salaryRangeLayout.layoutSalaryMin.tv.text =  getString(R.string.HKD)
        binding.salaryRangeLayout.layoutSalaryMax.tv.text =  getString(R.string.HKD)
        binding.salaryRangeLayout.layoutSalaryMax.et.visibility =View.VISIBLE
        binding.salaryRangeLayout.layoutSalaryMax.tv.visibility =View.VISIBLE
       // binding.layoutSalary.tvSelection.text = selectedModelSalary!!.name
        binding.salaryRangeLayout.minSalaryTxt.text = getString(R.string.salary__min)
    }

    private fun getSalaryList() {
        userModel.getSalaryList(this)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        salaryList.clear()
                        salaryList.addAll(it.data.dataObject!!)
                        setDataOnUI()
                    } else {
                        enableLoadingBar(false)
                        onInfo(it.data.message!!)
                    }
                }
            }
    }


    private fun setDataOnUI() {
        if(salaryList.isNotEmpty()) {

            if(request.expectedSalary!=null) {

                if(request.expectedSalary==0){
                    request.expectedSalary=1
                }
                var selectItem = RolesResponse()
                for (item in salaryList) {

                    if (request.expectedSalary == item.id) {
                        selectItem = item
                    }
                }

                binding.layoutSalary.tvSelection.text = selectItem.name
                salaryList[salaryList.indexOf(selectItem)].isSelect = true
                selectedModelSalary = selectItem

                if (request.expectedSalary == 2) {
                    minSalary = request.minSalary!!
                    maxSalary = request.maxSalary!!
                    rangeSalaryLayout()
                }
                if (request.expectedSalary == 3) {
                    fixedSalary = request.fixedSalary!!
                    fixedSalaryLayout()
                }
                Utils.validateSelection(
                    salaryList,
                    binding.layoutSalary.rlSelection,
                    binding.tvErrorSalary,
                    binding.layoutNext.tvErrorMain,
                    false,
                    R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                    R.drawable.drawable_border_red_fafafa_25
                )
            }

        }
    }


    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            when (result.resultCode) {
                1004 -> {
                    if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                        minSalary = result.data!!.getIntExtra(Constants.INTENT_KEY_DATA, 0)
                    }
                    if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
                        maxSalary = result.data!!.getIntExtra(Constants.INTENT_KEY_DATA_TWO, 0)
                    }
                    salaryList[1].isSelect = true
                    binding.layoutSalary.tvSelection.text = salaryList[1].name
                    Utils.validateSelection(
                        salaryList,
                        binding.layoutSalary.rlSelection,
                        binding.tvErrorSalary,
                        binding.layoutNext.tvErrorMain,
                        false,
                        R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                        R.drawable.drawable_border_red_fafafa_25
                    )
                }
                1006 -> {
                    if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                        fixedSalary = result.data!!.getIntExtra(Constants.INTENT_KEY_DATA, 0)
                        binding.layoutSalary.tvSelection.text = salaryList[2].name
                        salaryList[2].isSelect = true
                        Utils.validateSelection(
                            salaryList,
                            binding.layoutSalary.rlSelection,
                            binding.tvErrorSalary,
                            binding.layoutNext.tvErrorMain,
                            false,
                            R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                            R.drawable.drawable_border_red_fafafa_25
                        )
                    }

                }
            }
        }

}
