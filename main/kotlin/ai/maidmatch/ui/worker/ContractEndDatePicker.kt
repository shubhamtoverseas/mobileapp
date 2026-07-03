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
import ai.maidmatch.utils.DateWheelPicker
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

/** Date-picker dialog extracted from [ContractEndDateActivity] (AN-27). Verbatim internal extension. */
internal fun ContractEndDateActivity.openDatePickerDialog(txtDobValue: TextView) {
        // AN UI consistency: iPhone-style day/month/year wheel (DateWheelPicker). Early-release /
        // contract-end / termination dates run today .. +36 months (no past dates).
        val minCal = Calendar.getInstance()
        val maxCal = Calendar.getInstance().apply { add(Calendar.MONTH, 36) }
        val prefill = txtDobValue.text?.toString()?.takeIf { it.isNotEmpty() && it != "null" }

        DateWheelPicker(this, prefill, minCal, maxCal) { display, api ->
            dateValue = api
            dobValuePicker = display
            binding.edtDate.setText(display)
            binding.textView.text = when (type) {
                "Termination" -> getString(R.string.contract_termination_date)
                "Release" -> getString(R.string.early_release_date)
                else -> getString(R.string.contract_end_date)
            }
            binding.txtErrorDate.visibility = View.GONE
            binding.edtDate.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
        }.show()
    }
