package ai.maidmatch.ui.employer.fragments
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.utils.reportNonFatal
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.FragmentJobQrCodeOfferBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.FindJobResponseItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils.getIntDataFromPreferences
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.core.graphics.set
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.zxing.BarcodeFormat
import com.google.zxing.WriterException
import com.google.zxing.qrcode.QRCodeWriter


@AndroidEntryPoint
class MyJobOfferQRCodeFragment:BaseFragment(), OnItemClickListener<BaseModel> {
    private lateinit var binding: FragmentJobQrCodeOfferBinding
    private lateinit var jobsDialogBuilder: androidx.appcompat.app.AlertDialog.Builder
    private lateinit var jobAlertDialog: androidx.appcompat.app.AlertDialog
    private lateinit var adapterActiveJObs: RecyclerViewAdapter<BaseModel>
    private lateinit var activeJobsList: java.util.ArrayList<FindJobResponseItem>
    lateinit var viewModel: ApiViewModel
    var isSelect = false
    var jobId = 0
    val employerId = 0
    private var isDoneClicked = false
    private var nagDialog: Dialog? = null
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if (nagDialog != null && nagDialog!!.isShowing) {
                // OnDismissListener will handle navigation back to HomeFragmentEmployer
                nagDialog!!.dismiss()
            } else if (::jobAlertDialog.isInitialized && jobAlertDialog.isShowing) {
                // OnDismissListener will handle navigation back to HomeFragmentEmployer
                jobAlertDialog.dismiss()
            } else {
                getReplaceFragment(
                    R.id.frame_container,
                    HomeFragmentEmployer(),
                    getString(R.string.home)
                )
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_job_qr_code_offer, container, false)
        FontManager.applyLocalizedFont(binding.root, requireContext())
        activeJobsList = arrayListOf()
        nagDialog =
            Dialog(requireContext(), android.R.style.Theme_Material_Light_LightStatusBar)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        getActiveJobs()

        return binding.root
    }


    private fun getActiveJobs() {
        val dialogView = inflateLocalizedView(requireContext(), R.layout.dialog_active_jobs)

        jobsDialogBuilder =
            androidx.appcompat.app.AlertDialog.Builder(requireActivity(), R.style.dialog_theme)
        jobsDialogBuilder.setCancelable(true)
        jobsDialogBuilder.setView(dialogView)
        jobAlertDialog = jobsDialogBuilder.create()
        jobAlertDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        jobAlertDialog.window?.setDimAmount(0F)

        viewModel.activeJobsEmployee(requireActivity())
            .observeResource(this, owner = viewLifecycleOwner) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                if (it.data.dataObject!!.isNotEmpty()) {
                                    activeJobsList.clear()
                                    activeJobsList.addAll(it.data.dataObject!!)
                                    if (activeJobsList.isNotEmpty()) {
                                        successDialog()
                                    }
                                }else{
                                    showSuccessDialog(
                                        resources.getString(R.string.you_have_no_active_job_offers),
                                        resources.getString(R.string.view_job_offers),
                                        6,
                                        this,
                                        1002
                                    )
                                }
                            } else {
                                showSuccessDialog(
                                    resources.getString(R.string.you_have_no_active_job_offers),
                                    resources.getString(R.string.view_job_offers),
                                    6,
                                    this,
                                    1002
                                )
                            }
                        }
            }
    }
    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk) {
            jobAlertDialog.dismiss()
            getReplaceFragment(
                R.id.frame_container,
                HomeFragmentEmployer(),
                getString(R.string.home)
            )
        }
    }
    private fun successDialog() {
        try {
            isDoneClicked = false
            jobAlertDialog.show()
            val txtCross = jobAlertDialog.findViewById<ImageView>(R.id.txtCross) as ImageView
            val btnNo = jobAlertDialog.findViewById<TextView>(R.id.btnNo) as TextView
            val btnDone = jobAlertDialog.findViewById<TextView>(R.id.btnDone) as TextView
            val recyclerView = jobAlertDialog.findViewById<RecyclerView>(R.id.recyclerView) as RecyclerView
            val params =recyclerView.layoutParams as ConstraintLayout.LayoutParams
            // static height for popup dialog items
            val lp = WindowManager.LayoutParams()
            lp.copyFrom(jobAlertDialog.window?.attributes)
            lp.width = WindowManager.LayoutParams.MATCH_PARENT
            lp.height = WindowManager.LayoutParams.MATCH_PARENT
            jobAlertDialog.window?.attributes = lp
            adapterActiveJObs = RecyclerViewAdapter(activeJobsList, this, R.layout.item_active_jobs)
             if(activeJobsList.size>4) {
                 params.height = recyclerView.context.resources.getDimension(R.dimen._300sdp).toInt()
             }else{
                 params.height = recyclerView.context.resources.getDimension(R.dimen._150sdp).toInt()
             }
            recyclerView.itemAnimator = null
            val layoutManagerOne = LinearLayoutManager(requireContext())
            recyclerView.layoutManager = layoutManagerOne
            recyclerView.adapter = adapterActiveJObs
            txtCross.setOnClickListener {
                jobAlertDialog.dismiss()
            }
            btnNo.setOnClickListener {
                jobAlertDialog.dismiss()
            }
            btnDone.setOnClickListener {
                if (isSelect) {
                    isDoneClicked = true
                    jobAlertDialog.dismiss()
                    qrCodeDialog(jobId.toString())
                }
            }
            jobAlertDialog.setOnDismissListener {
                if (!isDoneClicked && isAdded) {
                    getReplaceFragment(
                        R.id.frame_container,
                        HomeFragmentEmployer(),
                        getString(R.string.home)
                    )
                }
            }
            jobAlertDialog.show()
        } catch (e: java.lang.Exception) {
            e.reportNonFatal()
        }
    }

    private fun qrCodeDialog(jobId: String) {
        try {
            nagDialog?.requestWindowFeature(Window.FEATURE_NO_TITLE)
            nagDialog?.window!!.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
            nagDialog?.setCancelable(true)
            nagDialog!!.setContentView(R.layout.pop_schedule_interview)
            val tvTitle: TextView = nagDialog!!.findViewById(R.id.tvTitle)
                val qrCodeImageView: ImageView = nagDialog!!.findViewById(R.id.ivAlmostThere)
                val btnScheduleInterview: TextView = nagDialog!!.findViewById(R.id.btnScheduleInterview)
                val btnScheduleInterviewer: TextView = nagDialog!!.findViewById(R.id.btnScheduleInterviewLater)
            tvTitle.visibility = View.INVISIBLE
            qrCodeImageView.visibility = View.VISIBLE
//                tvTitle.text = buildString {
//                    append("#JO")
//                    append(jobId)
//                }
                btnScheduleInterview.visibility = View.GONE
                btnScheduleInterviewer.visibility = View.GONE

            val bitmap = generateQRCode(jobId+":"+getIntDataFromPreferences(Constants.PREFERENCE_KEY_ID,requireContext()))

            qrCodeImageView.background = null

            qrCodeImageView.setImageBitmap(bitmap)
            nagDialog!!.setOnDismissListener {
                if (isAdded) {
                    getReplaceFragment(
                        R.id.frame_container,
                        HomeFragmentEmployer(),
                        getString(R.string.home)
                    )
                }
            }
            nagDialog!!.show()

        } catch (e: java.lang.Exception) {
            e.reportNonFatal()
        }
    }

    private fun generateQRCode(text: String): Bitmap? {
        val qrCodeWriter = QRCodeWriter()
        return try {
            val bitMatrix = qrCodeWriter.encode(text, BarcodeFormat.QR_CODE, 512, 512)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val bitmap = createBitmap(width, height, Bitmap.Config.RGB_565)

            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap[x, y] = if (bitMatrix[x, y]) Color.BLACK else Color.WHITE
                }
            }
            bitmap
        } catch (e: WriterException) {
            e.reportNonFatal()
            null
        }
    }

    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is FindJobResponseItem) {
            when (view.id) {
                R.id.containerMain -> {
                    isSelect = true
                    jobId = activeJobsList[activeJobsList.indexOf(`object`)].id!!
                    Utils.resetListSelection(activeJobsList)
                    activeJobsList[activeJobsList.indexOf(`object`)].isSelect = true
                    //noinspection NotifyDataSetChanged
                    adapterActiveJObs.notifyDataSetChanged()

                }
            }
        }
    }

}
