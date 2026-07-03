package ai.maidmatch.ui.employer.fragments


import ai.maidmatch.R
import ai.maidmatch.utils.reportNonFatal
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.FragmentMyJobOffersBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.AccountManagerResponse
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.EmployeeItem
import ai.maidmatch.models.InterviewLocation
import ai.maidmatch.models.JobOfferItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA_FIVE
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA_FOUR
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA_TWO
import ai.maidmatch.`object`.DataStoreUtils.getIntDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.getStringDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.putBooleanDataInPreferences
import ai.maidmatch.`object`.DataStoreUtils.putIntDataInPreferences
import ai.maidmatch.`object`.DataStoreUtils.putStringDataInPreferences
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.employer.activities.EditJobActivity
import ai.maidmatch.ui.employer.activities.HelperStartDateActivity
import ai.maidmatch.ui.employer.activities.HomeActivityEmployer
import ai.maidmatch.ui.worker.activities.ThankYouOrNextStepActivity
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.app.Dialog
import android.content.DialogInterface
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatTextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import kotlinx.serialization.json.Json

/** Branch-office + account-manager dialogs extracted from [MyJobOffersFragment] (AN-27). Verbatim internal extensions. */
internal fun MyJobOffersFragment.getEmployerBranchList() {
        userModel.getEmployerBranchList(requireActivity())
            .observeResource(this, owner = viewLifecycleOwner) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                officeLocationList.clear()
                                officeLocationList.addAll(it.data.dataObject!!)
                                try {
                                    val dialogView = inflateLocalizedView(requireContext(), R.layout.dialog_active_jobs)

                                    val jobAlertDialog: AlertDialog
                                    val  jobsDialogBuilder =
                                        AlertDialog.Builder(requireContext(),R.style.dialog_theme)
                                    jobsDialogBuilder.setView(dialogView)
                                    jobsDialogBuilder.setCancelable(true)
                                    jobAlertDialog = jobsDialogBuilder.create()
                                    jobAlertDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
                                    jobAlertDialog.window?.setDimAmount(0F)
                                    jobAlertDialog.show()

                                    val txtCross = jobAlertDialog.findViewById<ImageView>(R.id.txtCross) as ImageView
                                    val txtTitle = jobAlertDialog.findViewById<TextView>(R.id.txtTitle) as TextView
                                    val btnDone = jobAlertDialog.findViewById<TextView>(R.id.btnDone) as TextView
                                    val btnCancel = jobAlertDialog.findViewById<TextView>(R.id.btnNo) as TextView
                                    txtTitle.text = resources.getString(R.string.change_branch_office_to)

                                    val recyclerView =
                                        jobAlertDialog.findViewById<RecyclerView>(R.id.recyclerView) as RecyclerView
                                    val params =recyclerView.layoutParams as ConstraintLayout.LayoutParams
                                    params.height = recyclerView.context.resources.getDimension(R.dimen._350sdp).toInt()// static height for popup dialog items
                                    recyclerView.layoutParams = params
                                    val lp = WindowManager.LayoutParams()
                                    lp.copyFrom(jobAlertDialog.window?.attributes)
                                    lp.width = WindowManager.LayoutParams.MATCH_PARENT
                                    lp.height = WindowManager.LayoutParams.MATCH_PARENT

                                    jobAlertDialog.window?.attributes = lp
                                    adapterDialog = RecyclerViewAdapter(officeLocationList, this, R.layout.item_branch_office)
                                    recyclerView.itemAnimator = null
                                    val layoutManagerOne = LinearLayoutManager(requireContext())

                                    recyclerView.layoutManager = layoutManagerOne

                                    recyclerView.adapter = adapterDialog
                                    btnCancel.setOnClickListener {
                                        jobAlertDialog.dismiss()
                                    }
                                    txtCross.setOnClickListener {
                                        jobAlertDialog.dismiss()
                                    }
                                    btnDone.setOnClickListener {
                                        if (isSelect) {
                                            if (jobAlertDialog.isShowing) {
                                                jobAlertDialog.dismiss()
                                            }
                                            val requestBuilder = RequestBuilder()
                                            requestBuilder.job_id = jobId
                                            requestBuilder.interview_location_id = branchID
                                            changeOfficeLocation(requestBuilder)
                                        }
                                    }
                                } catch (e: java.lang.Exception) {
                                    e.reportNonFatal()
                                }
                            } else {
                                enableLoadingBar(false)
                                onInfo(it.data.message!!)
                            }

                        }
            }
    }

internal fun MyJobOffersFragment.getAccountManager(managerAlertDialog: Dialog, reason:String) {
        val request = RequestBuilder()
        request.job_id = jobId
        request.reason =reason
        viewModel.accountManager(requireActivity(), request)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                managerAlertDialog.dismiss()
                                val csStaffID = it.data.dataObject?.currentStaffId
                                if(csStaffID!=null){
                                  //  "We’ve received your Account Manager change request. \n\nSomeone from our team will reach out to you shortly on next steps."
                                jobOfferResultLauncher.launch(
                                    Intent(
                                        requireContext(),
                                        ThankYouOrNextStepActivity::class.java)
                                        .putExtra(
                                        INTENT_KEY_DATA,
                             //           it.data.message
                                            getString(R.string.we_ve_received_your_account_manager_change_request_someone_from_our_team_will_reach_out_to_you_shortly_on_next_steps)
                                    ) .putExtra(Constants.INTENT_KEY_DATA_THREE, false)
                                        .putExtra(INTENT_KEY_DATA_FIVE, false)
                                        .putExtra(INTENT_KEY_DATA_FOUR, true)
                                )
                                startAct(requireContext())
                              }
                            } else {
                                enableLoadingBar(false)
                                onInfo(it.data.message!!)
                            }
                        }
            }
    }

internal fun MyJobOffersFragment.showInterviewLocationDialog() {
        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
            getEmployerBranchList()
        }
    }

internal fun MyJobOffersFragment.showAccountManagerDialog() {
        val mDialog = Dialog(requireContext())
        mDialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        mDialog.setContentView(R.layout.activity_address_change_request)
        mDialog.window?.setBackgroundDrawable(ContextCompat.getDrawable(requireContext(),R.drawable.shadow_rectangle_1))
        mDialog.window?.setLayout(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        val cancelBtn: TextView = mDialog.findViewById(R.id.btnNo)
        val reasonTextView: EditText = mDialog.findViewById(R.id.edtAnything)
        val errorTextView: AppCompatTextView = mDialog.findViewById(R.id.txtErrorMore)
        val okBtn: TextView = mDialog.findViewById(R.id.btnYes)

        val cardView: MaterialCardView = mDialog.findViewById(R.id.cardview)
        Utils.focusCardViewColorChange(cardView,reasonTextView,requireActivity())
        okBtn.setOnClickListener {
            if(reasonTextView.text.toString().isNotEmpty()) {
                getAccountManager(mDialog, reasonTextView.text.toString().trim())
            }else{
                errorTextView.visibility = View.VISIBLE
                errorTextView.text = getString(R.string.please_enter_your_reason_and_confirm)
            }

        }
        cancelBtn.setOnClickListener {
            mDialog.dismiss()
        }
        mDialog.show()
    }
