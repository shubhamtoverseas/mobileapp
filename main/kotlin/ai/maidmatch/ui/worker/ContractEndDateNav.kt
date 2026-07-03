package ai.maidmatch.ui.worker

import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityEndDatePickerBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.ui.dialogs.DialogSelection
import ai.maidmatch.ui.employer.activities.GivesFeedbackActivity
import ai.maidmatch.ui.worker.activities.AddNewExperienceActivity.Companion.isAddNewExp
import ai.maidmatch.ui.worker.activities.EmployedContractUpdateActivity
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.DatePicker
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import java.util.Calendar

/** Contract-status fetch + visa/end-date navigation extracted from [ContractEndDateActivity] (AN-27). Verbatim internal extensions. */
internal fun ContractEndDateActivity.getContractStatus() {
        binding.toolBar.tvTitle.visibility = View.VISIBLE
        if(isLocalWorker()){
            binding.toolBar.tvTitle.text = ""
        }else{
            binding.toolBar.tvTitle.text = getString(R.string.reason_for_leaving)
        }
        contractStatusList.clear()
        contractStatusList = generateContractStatusList(isPastExp)
        binding.textView.visibility = View.GONE
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        val params = binding.recyclerView.layoutParams as ConstraintLayout.LayoutParams
        params.topMargin = resources.getDimensionPixelSize(R.dimen._24sdp)
        params.bottomMargin = resources.getDimensionPixelSize(R.dimen._8sdp)
        binding.recyclerView.layoutParams = params
        // Assign adapter and show
        adapter = RecyclerViewAdapter(contractStatusList, this, R.layout.item_dialog_list_card)
        binding.recyclerView.itemAnimator = null
        binding.recyclerView.adapter = adapter
        binding.recyclerView.visibility = View.VISIBLE

        val savedContractStatus = requestBuilder.contract_status
        if(savedContractStatus!=null) {
            if(savedContractStatus!=0) {
                contractStatus = savedContractStatus
                for (role in contractStatusList) {
                    role.isSelect = role.id == savedContractStatus             }
                   //noinspection NotifyDataSetChanged
                    adapter.notifyDataSetChanged()
            }
        }
    }

internal fun ContractEndDateActivity.goToVisaDateScreen() {
        if(contractStatus ==1){
            resultLauncher.launch(
                Intent(
                    this,
                    VisaExpiryDateActivity::class.java)
                    .putExtra(Constants.INTENT_KEY_DATA_TEN,isActiveContract)
                 .withSerialized(Constants.INTENT_KEY_DATA,requestBuilder)
            )
            startAct(this)
        }else{
            resultLauncher.launch(
                Intent(
                    this,
                    VisaExpiryDateActivity::class.java
                ).putExtra(Constants.INTENT_KEY_DATA_FOUR, fromProfile)
                    .putExtra(Constants.INTENT_KEY_DATA_FIVE, contractStatus)
                    .putExtra(Constants.INTENT_KEY_DATA_TEN,isActiveContract)
                    .withSerialized(Constants.INTENT_KEY_DATA,requestBuilder)
            )
            startAct(this)
        }

    }
internal fun ContractEndDateActivity.goToEndDateScreen(status:Int) {
        if(status==5){
            resultLauncher.launch(
                Intent(
                    this,
                    ContractEndDateActivity::class.java)
                    .putExtra(Constants.INTENT_KEY_DATA_TWO, "Terminated")
                    .putExtra(Constants.INTENT_KEY_DATA_TEN,isActiveContract)
                    .withSerialized(Constants.INTENT_KEY_DATA, requestBuilder))

                    startAct(this)
        }else{
            resultLauncher.launch(
                Intent(
                    this,
                    ContractEndDateActivity::class.java)
                    .putExtra(Constants.INTENT_KEY_DATA_TWO, "Contract")
                    .putExtra(Constants.INTENT_KEY_DATA_TEN,isActiveContract)
                    .withSerialized(Constants.INTENT_KEY_DATA, requestBuilder))
            startAct(this)
        }

    }

