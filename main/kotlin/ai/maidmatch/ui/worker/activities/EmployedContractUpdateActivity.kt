package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityEmployedContractUpdateReasonBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.WorkerItem
import ai.maidmatch.ui.employer.activities.GivesFeedbackActivity
import ai.maidmatch.ui.worker.ContractEndDateActivity
import ai.maidmatch.ui.worker.VisaExpiryDateActivity
import ai.maidmatch.`object`.Constants
import ai.maidmatch.enums.ContractStatusChangeReasonType
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.text.HtmlCompat
import androidx.databinding.DataBindingUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

@AndroidEntryPoint
class EmployedContractUpdateActivity : BaseActivity() , OnItemClickListener<BaseModel> {
    private lateinit var binding: ActivityEmployedContractUpdateReasonBinding
    private lateinit var employedReasonList: ArrayList<RolesResponse>
    private var contractStatusID: Int = 0
    private lateinit var requestBuilder: ProfileRequest
    private lateinit var childAgeDialog: AlertDialog
    private lateinit var childAgeDialogBuilder: AlertDialog.Builder
    lateinit var adapterDialog: RecyclerViewAdapter<BaseModel>
    var linearLayoutManagerDialog: LinearLayoutManager? = null
    private var reasonID= 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_employed_contract_update_reason)
        statusBarColor(R.color.white)
        contractStatusID = intent.getIntExtra(Constants.INTENT_KEY_DATA, 0)
        requestBuilder = intent.serializedExtra(Constants.INTENT_KEY_DATA_TWO) as? ProfileRequest
            ?: ProfileRequest()

        Utils.setUpTwoButton(
            binding.layoutTwoButton.btnSubmitOne,
            getString(R.string.cancel),
            binding.layoutTwoButton.btnSubmitTwo,
            getString(R.string.confirm),
            binding.layoutTwoButton.tvErrorTwoButtons,
            ""
        )
        val employerName = requestBuilder.employerName?.takeIf { it.isNotBlank() }
            ?: ""

        binding.txtTitle.text = HtmlCompat.fromHtml(
            "${getString(R.string.our_records_show_you_were_most_recently_employed_with)}<b>$employerName</b>",
            HtmlCompat.FROM_HTML_MODE_LEGACY
        )

        when (contractStatusID) {
            1 -> binding.txtReasonQuestion.text =
                getString(R.string.employer_finished_or_is_about_to_finish)

        /*    6 -> binding.txtReasonQuestion.text =
                getString(R.string.break_your_contract_with_this_employer)
            */

            else -> binding.txtReasonQuestion.text =
                getString(R.string.terminated_or_is_about_to_be_terminated)
        }

        employedContractChangeReasonList()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                if (result.resultCode == 2004 && result.data != null) {
                    // ✅ Forward final result back to the fragment
                    setResult(2004, result.data)
                    finish()
                }
        }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }
    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack ->{
                finish()
            }
            R.id.btnSubmitOne -> {
                finish()
            }
            R.id.txtLocationValue ->{
                childAgeDialog(employedReasonList)
            }
            R.id.btnSubmitTwo -> {
                if (reasonID != 0) {
                    if (reasonID == 1) {
                        endDateValues()
                    } else {
                     //   requestBuilder.contract_end_date =
                        requestBuilder.contract_status = contractStatusID
                        requestBuilder.contractStatusChangeReasonType =
                            ContractStatusChangeReasonType.fromCode(reasonID)?.apiValue.orEmpty()

                        val intent = Intent(
                            this@EmployedContractUpdateActivity,
                            GivesFeedbackActivity::class.java
                        ).apply {
                            withSerialized(Constants.INTENT_KEY_DATA_FIVE, requestBuilder)
                            putExtra(Constants.INTENT_KEY_DATA_TEN, true)
                        }

                        resultLauncher.launch(intent)
                        startAct(this)
                    }
                }else{
                    binding.txtErrorLocation.visibility = View.VISIBLE
                    binding.txtErrorLocation.text = getString(R.string.please_select_one_of_them)
                }

            }
        }
    }
    private fun endDateValues() {

        when (contractStatusID) {
            1 -> {
               requestBuilder.contract_status = contractStatusID
                requestBuilder.contractStatusChangeReasonType =
                    ContractStatusChangeReasonType.fromCode(reasonID)?.apiValue.orEmpty()
                val endDateItem = WorkerItem()
                endDateItem.visaExpiryDate = requestBuilder.visa_expiry_date
                resultLauncher.launch(
                    Intent(
                        this@EmployedContractUpdateActivity,
                        VisaExpiryDateActivity::class.java
                    ).withSerialized(Constants.INTENT_KEY_DATA, requestBuilder)
                     .withSerialized(Constants.INTENT_KEY_DATA_TWO, endDateItem)
                     .putExtra(Constants.INTENT_KEY_DATA_TEN, true)
                )
                startAct(this)
            }
            else -> {
                requestBuilder.contract_status = contractStatusID
                requestBuilder.contractStatusChangeReasonType =
                    ContractStatusChangeReasonType.fromCode(reasonID)?.apiValue.orEmpty()
                resultLauncher.launch(
                    Intent(
                        this@EmployedContractUpdateActivity,
                        ContractEndDateActivity::class.java)
                        .putExtra(Constants.INTENT_KEY_DATA_TWO, "Contract")
                        .putExtra(Constants.INTENT_KEY_DATA_TEN, true)
                        .withSerialized(Constants.INTENT_KEY_DATA, requestBuilder)
                )
                startAct(this)
            }
        }
    }
    private fun employedContractChangeReasonList() {
        employedReasonList = arrayListOf()
        val statuses = listOf(
            1 to R.string.yes,
            2 to R.string.not_current_employer,
            3 to R.string.other_situation
        )
        employedReasonList.addAll(
            statuses.map { (id, stringRes) ->
                RolesResponse().apply {
                    this.id = id
                    this.name = getString(stringRes)
                }
            }
        )
    }
    private fun childAgeDialog(list: ArrayList<RolesResponse>) {
        if (this::childAgeDialogBuilder.isInitialized && childAgeDialog.isShowing) {
            childAgeDialog.dismiss()
        }
        childAgeDialogBuilder =
            AlertDialog.Builder(this@EmployedContractUpdateActivity, R.style.dialog_theme)
        childAgeDialogBuilder.setCancelable(true)

        childAgeDialogBuilder.setView(R.layout.dialog_child_age)

        childAgeDialog = childAgeDialogBuilder.create()
        childAgeDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        childAgeDialog.window?.setDimAmount(0F)
        childAgeDialog.setCanceledOnTouchOutside(true)
        childAgeDialog.show()
        val lp = WindowManager.LayoutParams()
        lp.copyFrom(childAgeDialog.window?.attributes)
        lp.width = WindowManager.LayoutParams.MATCH_PARENT
        lp.height = WindowManager.LayoutParams.MATCH_PARENT
        childAgeDialog.window?.attributes = lp
        val relativeLayout = childAgeDialog.findViewById<RelativeLayout>(R.id.relativeLayout) as RelativeLayout
        val imvCross = childAgeDialog.findViewById<ImageView>(R.id.imvCross) as ImageView
        val btnNo = childAgeDialog.findViewById<TextView>(R.id.btnNo) as TextView
        val llBottomButton = childAgeDialog.findViewById<LinearLayout>(R.id.llBottomButton) as LinearLayout
        llBottomButton.visibility = View.GONE

        val recyclerView = childAgeDialog.findViewById<RecyclerView>(R.id.recyclerView) as RecyclerView
        linearLayoutManagerDialog = LinearLayoutManager(binding.root.context)
        recyclerView.layoutManager = linearLayoutManagerDialog
        adapterDialog = RecyclerViewAdapter(list, this@EmployedContractUpdateActivity, R.layout.item_dialog_list_card)

        recyclerView.adapter = adapterDialog
        val tvAlertTitle = childAgeDialog.findViewById<TextView>(R.id.tvAlertTitle) as TextView
        tvAlertTitle.text = ""
        relativeLayout.setOnClickListener{
            childAgeDialog.dismiss()
        }
        imvCross.setOnClickListener {
            childAgeDialog.dismiss()
        }
        btnNo.setOnClickListener {
            childAgeDialog.dismiss()
        }

    }
    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is RolesResponse) {
            when (view.id) {
                R.id.containerMain -> {
                    val selectedIndex = employedReasonList.indexOf(`object`)
                    binding.txtErrorLocation.visibility = View.GONE
                    // Deselect all items
                    for ((index, item) in employedReasonList.withIndex()) {
                        if (item.isSelect) {
                            item.isSelect = false
                            adapterDialog.notifyItemChanged(index)
                        }
                    }

                    // Select the clicked item
                    employedReasonList[selectedIndex].isSelect = true
                    adapterDialog.notifyItemChanged(selectedIndex)

                    // Update UI
                    binding.txtErrorLocation.visibility = View.GONE
                    reasonID = employedReasonList[selectedIndex].id
                    binding.txtLocationValue.text = employedReasonList[selectedIndex].name
                    binding.txtLocationValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)

                    // Dismiss dialog if showing
                    if (this::childAgeDialogBuilder.isInitialized && childAgeDialog.isShowing) {
                        childAgeDialog.dismiss()
                    }
                }
            }
        }
    }

}
