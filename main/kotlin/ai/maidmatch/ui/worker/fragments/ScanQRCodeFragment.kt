package ai.maidmatch.ui.worker.fragments
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.FragmentJobQrCodeOfferBinding
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.FindJobResponseItem
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.CHECKIN_END_TIME
import ai.maidmatch.`object`.Constants.CHECK_IN_EVENT
import ai.maidmatch.`object`.Constants.CHECK_IN_ID
import ai.maidmatch.`object`.Constants.CHECK_IN_QR_ID
import ai.maidmatch.`object`.Constants.PREFERENCE_KEY_TOTAL_DURATION
import ai.maidmatch.`object`.Constants.WARNING_SHOWN
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.DataStoreUtils.putIntDataInPreferences
import ai.maidmatch.`object`.DataStoreUtils.putStringDataInPreferences
import ai.maidmatch.ui.worker.activities.CheckInActivity
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.utils.CheckInTimerService
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.Manifest
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import io.socket.client.Ack
import io.socket.client.Socket
import org.json.JSONObject
import java.util.concurrent.Executors


@AndroidEntryPoint
class ScanQRCodeFragment:BaseFragment() {
    private lateinit var binding: FragmentJobQrCodeOfferBinding

    private var nagDialog: Dialog? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var jobList: ArrayList<FindJobResponseItem> = ArrayList()
    private lateinit var cameraExecutor: java.util.concurrent.ExecutorService
    private lateinit var barcodeScanner: BarcodeScanner
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    private var qrCodeEntry = false
    var fragmentTag =""
    private var launchedCheckIn = false

    lateinit var adapter: RecyclerViewAdapter<BaseModel>
    // Modern Permission Launcher
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _: Boolean ->
        if (isCameraPermissionGranted()) {
            binding.previewView.visibility = View.VISIBLE
            startCamera()
        } else {
            // You can show a message to the user if needed
            onInfo(getString(R.string.camera_permission_is_required_to_scan_qr_codes))
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure scanner for QR codes only
        val qrCodeOptions = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        barcodeScanner = BarcodeScanning.getClient(qrCodeOptions)
        cameraExecutor = Executors.newSingleThreadExecutor()
        // Create a back press callback
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Handle back press here
                if ( !nagDialog!!.isShowing) {
                    cameraExecutor.shutdown()
                    getReplaceFragment(
                        R.id.frame_container,
                        HomeFragment(),
                        getString(R.string.home)
                    )
                }
            }
        }
        // Add the callback to the back press dispatcher
        requireActivity().onBackPressedDispatcher.addCallback(this, callback)
        fragmentTag = tag!!
        Log.d("ScanQRCodeFragment", "Fragment tag = $fragmentTag")
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_job_qr_code_offer, container, false)
        binding.previewView.visibility = View.VISIBLE
        // Request permission using new API
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        } else {
            startCamera()
        }
        nagDialog = Dialog(requireContext(), android.R.style.Theme_Material_Light_LightStatusBar)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        return binding.root
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(requireContext())
        future.addListener({
            cameraProvider = future.get()
            bindPreview(cameraProvider!!)
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    private fun bindPreview(cameraProvider: ProcessCameraProvider) {
        val preview = Preview.Builder().build().also {
            it.surfaceProvider = binding.previewView.surfaceProvider
        }
        val imageAnalysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also {
                it.setAnalyzer(cameraExecutor, ImageAnalyzer())
            }
        cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalysis)
    }
    var scannedQR: List<String> = emptyList()

    inner class ImageAnalyzer : ImageAnalysis.Analyzer {

        @OptIn(ExperimentalGetImage::class)
        override fun analyze(image: ImageProxy) {

            val mediaImage = image.image ?: run {
                image.close()
                return
            }

            val inputImage =
                InputImage.fromMediaImage(mediaImage, image.imageInfo.rotationDegrees)

            barcodeScanner.process(inputImage)
                .addOnSuccessListener { barcodes ->

                    if (qrCodeEntry) return@addOnSuccessListener

                    for (barcode in barcodes) {

                        val value = barcode.rawValue ?: continue
                        Log.d("QR_SCAN", "Scanned QR = $value")

                        qrCodeEntry = true

                        // ✅ Stop camera safely
                        cameraProvider?.unbindAll()
                        binding.previewView.visibility = View.GONE
                        scannedQR = listOf(value)

                        if (fragmentTag == "check_in") {
                            // val branchId = scannedQR[0]
                            //branchCheckIn(0, scannedQR)
                            postCheckIn(value)
                        }
                        // 🔹 QR with ":"
                       else if (value.contains(":")) {
                            scannedQR = value.split(":")

                            if (scannedQR.isNotEmpty()) {
                                if(scannedQR.size>1){
                                getJobDetails(scannedQR[0].toInt())
                                }
                            }
                        }
                        // 🔹 QR without ":"
                        else {

                        }

                        break // ✅ process only ONE QR
                    }
                }
                .addOnFailureListener { e ->
                    Log.e("QrScannerFragment", "QR scan failed", e)
                }
                .addOnCompleteListener {
                    image.close() // ✅ CLOSED ONLY ONCE
                }
        }
    }

    private fun applyJob(request: RequestBuilder) {
        viewModel.manageJobQRCode(requireActivity(), request)
            .observeResource(this) {
                try {
                            isQRInterviewComplete = true
                            interviewId = it.data?.dataObject?.interviewId!!

                            startActivity(
                                Intent(
                                    requireActivity(),
                                    HomeActivity::class.java
                                ).putExtra(
                                    Constants.INTENT_KEY_DATA_SIX, true
                                ).putExtra(Constants.INTENT_KEY_DATA_TEN, 2)
                            )
                            startAct(requireActivity())
                        }catch(ex:Exception){
                               Log.e("SCAN QR",ex.toString())
                        }
            }
    }
    override fun onDestroyView() {
        super.onDestroyView()
        nagDialog?.dismiss()
        nagDialog = null
        cameraProvider?.unbindAll()
        cameraExecutor.shutdown()
    }

    private fun scannedJobDetailsInterview(jobList: ArrayList<FindJobResponseItem>) {
        try {
            nagDialog?.let { dialog ->
                dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
                dialog.setContentView(R.layout.pop_schedule_interview)
                dialog.window?.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT
                )
                dialog.setCancelable(true)
                val tvTitle: TextView = dialog.findViewById(R.id.tvTitle)
                val qrCodeImageView: ImageView = dialog.findViewById(R.id.ivAlmostThere)
                val btnScheduleInterview: TextView = dialog.findViewById(R.id.btnScheduleInterview)
                val btnScheduleInterviewLater: TextView = dialog.findViewById(R.id.btnScheduleInterviewLater)
                val recyclerView: RecyclerView = dialog.findViewById(R.id.item_job_details_scanned)
                tvTitle.text = /*jobList[0].id.toString()*/ buildString {
                    append("#JO")
                    append(jobList[0].id)
                }
                tvTitle.typeface = ResourcesCompat.getFont(
                    requireContext(),
                    R.font.mabry_pro
                )
                qrCodeImageView.setVisible(false)
                btnScheduleInterview.setVisible(true)
                btnScheduleInterviewLater.setVisible(true)

                btnScheduleInterview.text = getString(R.string.interview_now)
                btnScheduleInterviewLater.text = getString(R.string.cancel)

                recyclerView.layoutManager = LinearLayoutManager(requireContext())
                adapter = RecyclerViewAdapter(jobList, null, R.layout.item_find_jobs)
                recyclerView.adapter = adapter

// Dynamically modify the CardView attributes
                recyclerView.addOnChildAttachStateChangeListener(object : RecyclerView.OnChildAttachStateChangeListener {
                    override fun onChildViewAttachedToWindow(view: View) {
                        // Find the CardView in the item layout
                        val cardView = view.findViewById<MaterialCardView>(R.id.card1)
                        cardView?.let {
                            // Adjust the corner radius and elevation
                            it.radius = 0f // Set desired corner radius (in dp)
                            it.cardElevation = 0f // Set desired elevation (in dp)
                            it.strokeColor = ContextCompat.getColor(requireContext(), R.color._trans_white)
                            // Set stroke width (in pixels, not dp)
                            it.strokeWidth = 0
                        }
                    }

                    override fun onChildViewDetachedFromWindow(view: View) {
                        // No action needed here
                    }
                })
                btnScheduleInterview.setOnClickListener {
                    dialog.dismiss()
                    val requestBuilder = RequestBuilder().apply {
                        status = 2
                        job_id = scannedQR[0].toInt()
                        employer_id = scannedQR[1].toInt()
                        is_qr_entry = 1
                    }
                    applyJob(requestBuilder)
                }

                btnScheduleInterviewLater.setOnClickListener {
                    dialog.dismiss()
                    getReplaceFragment(R.id.frame_container, HomeFragment(), getString(R.string.home))
                }

                dialog.show()
            } ?: run {
                // Log.e("DialogError", "Dialog not initialized.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up dialog", e)
        }
    }


    private fun getJobDetails(jobId: Int) {
        viewModel.getJobDetails(requireActivity(), jobId)
            .observeResource(this) {
                if (it.data?.status != null) {
                            if (it.data.status!!) {
                                jobList.add(it.data.dataObject!!)
                                scannedJobDetailsInterview(jobList)
                            } else {
                                when (it.statusCode) {
                                    Constants.UNAUTHORIZED -> {
                                        suspendOnInfo(
                                            resources.getString(R.string.app_name_display),
                                            it.data.message!!
                                        )
                                    }
                                    else -> {
                                        val errorMsg = it.data.message ?: getString(R.string.something_went_wrong)
                                        onInfo(errorMsg)
                                    }
                                }
                            }
                        }
            }
    }
    override fun onResume() {
        super.onResume()

        if (launchedCheckIn) {
            launchedCheckIn = false

            // remove scanner and go home
            getReplaceFragment(
                R.id.frame_container,
                HomeFragment(),
                getString(R.string.home)
            )
        }
    }
    private fun postCheckIn(qrCode: String) {
        val request = RequestBuilder()
        request.qrToken = qrCode
        viewModel.postCheckIn(requireActivity(), request)
            .observeResource(this, onError = {
                        processError(it.errorMessage, it.exception, it.statusCode)
                        restartCamera()
                    }) {
                if (it.data?.status != null) {
                            if (it.data.status!!) {

                                val checkInData = it.data.dataObject ?: return@observeResource

                                branchCheckIn(
                                    checkInData.id,
                                    checkInData.qrId,
                                    checkInData.branchId)


                                putIntDataInPreferences(
                                    Constants.CHECK_IN_BRANCH_ID,
                                    checkInData.branchId,
                                    requireContext()
                                )
                                putStringDataInPreferences(
                                    Constants.CHECKIN_AGENCY_NAME,
                                    checkInData.agencyName,
                                    requireContext()
                                )
                                putStringDataInPreferences(
                                    Constants.CHECKIN_BRANCH_NAME,
                                    checkInData.branchName,
                                    requireContext()
                                )
                                putStringDataInPreferences(
                                    Constants.CHECKIN_BRANCH_ADDRESS,
                                    checkInData.branchAddress,
                                    requireContext()
                                )
                                putIntDataInPreferences(
                                    CHECK_IN_ID,
                                    checkInData.id,
                                    requireContext()
                                )
                                putIntDataInPreferences(
                                    CHECK_IN_QR_ID,
                                    checkInData.qrId,
                                    requireContext()
                                )

                                val validUntil = checkInData.validUntil
                                if (validUntil.isBlank()) {
                                    Log.e("CHECK_IN", "valid_until missing from API")
                                    onInfo("Check-in time invalid. Please try again.")
                                    return@observeResource
                                }
                                val endTime = parseUtcToMillis(validUntil)

                                if (endTime <= System.currentTimeMillis()) {
                                    Log.e(
                                        "CHECK_IN",
                                        "Expired: validUntil=$validUntil endTime=$endTime"
                                    )
                                    onInfo("Check-in time expired. Please try again.")
                                    return@observeResource
                                }
                                // ✅ SAVE ONLY IF VALID
                                DataStoreUtils.putLongDataInPreferences(
                                    CHECKIN_END_TIME,
                                    endTime,
                                    requireContext()
                                )
                                val duration = endTime - System.currentTimeMillis()
                                DataStoreUtils.putLongDataInPreferences(
                                    PREFERENCE_KEY_TOTAL_DURATION,
                                    duration,
                                    requireContext()
                                )
                                DataStoreUtils.putBooleanDataInPreferences(
                                    WARNING_SHOWN,
                                    false,
                                    requireContext()
                                )
                                ContextCompat.startForegroundService(
                                    requireContext(),
                                    Intent(requireContext(), CheckInTimerService::class.java)
                                )
// Replace scanner fragment
                                launchedCheckIn = true
                                    // Now open activity
                                    startActivity(
                                        Intent(
                                            requireContext(),
                                            CheckInActivity::class.java
                                        )
                                    )

                            } else {
                                when (it.statusCode) {
                                    Constants.UNAUTHORIZED -> {
                                        suspendOnInfo(
                                            resources.getString(R.string.app_name_display),
                                            it.data.message!!
                                        )
                                    }
                                    else -> {
                                        onInfo(it.data.message!!)
                                    }
                                }
                                restartCamera()
                            }
                        }
            }
    }
    private fun branchCheckIn(id: Int, qrId:Int, branchId:Int) {
        mSocket = (requireActivity().application as MaidMatchApp).getSocket()

        /** ---------------- RECONNECT ---------------- */
        mSocket?.io()?.on(io.socket.client.Manager.EVENT_RECONNECT) { args ->
            val attempt = args.firstOrNull()
            Log.d("SocketIO", "🔄 Reconnected, attempt: $attempt")

            // Re-join rooms after reconnect
          //  joinRoom(id, qrId, branchId)
        }
        /** ---------------- CONNECT ERROR ---------------- */
        mSocket?.on(Socket.EVENT_DISCONNECT) { args ->
            Log.e("SocketIO", "❌ Connection disconnect error: ${args.joinToString()}")

            // ❌ DO NOT call connect() repeatedly here
        }
        /** ---------------- CONNECT ERROR ---------------- */
        mSocket?.on(Socket.EVENT_CONNECT_ERROR) { args ->
            Log.e("SocketIO", "❌ Connection error: ${args.joinToString()}")

            // ❌ DO NOT call connect() repeatedly here
        }

        /** ---------------- CONNECT ---------------- */
        mSocket?.on(Socket.EVENT_CONNECT) {
            Log.d("SocketIO", "✅ Connected with socket id: ${mSocket?.id()}")

        }
        mSocket?.connect()
        /** ---------------- CONNECT ---------------- */
        if (mSocket?.connected() == false) {
            mSocket?.connect()
        }
       joinRoom(id,qrId,branchId)

    }
    private fun joinRoom(id: Int, qrId:Int, branchId:Int) {

       try {

           val obj = JSONObject().apply {
               put("branch_id", branchId)
           }
           mSocket?.emit(
               "join_branch_room",
               obj,
               Ack { args: Array<Any> ->
                   Log.e("SocketIO", "join_branch_room response")
                   if (args.isNotEmpty() && args[0] is JSONObject) {
                       val response = args[0] as JSONObject
                       val success = response.optBoolean("success", false)
                       val message = response.optString("message")
                       if (success) {
                           Log.d("SocketIO", "✅ Joined room successfully")
                       } else {
                           Log.e("SocketIO", "❌ Join room failed: $message")
                       }
                   } else {
                       Log.e("SocketIO", "❌ Invalid ACK from join_room")
                   }
               }
           )
        //   DataStoreUtils.putBooleanDataInPreferences(Constants.CHECK_IN_SOCKET_ROOM,true,requireContext())
           checkInSocket(id,qrId,branchId)

       }catch (e:Exception){
           Log.e(TAG,"socket exception $e")
       }

    }

    private fun checkInSocket(id: Int, qrId:Int, branchId:Int){

        val obj2 = JSONObject()
        obj2.put(CHECK_IN_ID,id)
        obj2.put(CHECK_IN_QR_ID, qrId)
        obj2.put("branch_id", branchId)
        mSocket?.emit(
            CHECK_IN_EVENT,
            obj2,
            Ack { args: Array<Any> ->
                if (args.isNotEmpty() && args[0] is JSONObject) {
                    val response = args[0] as JSONObject
                    val success = response.optBoolean("success", false)
                    val message = response.optString("message")

                    if (success) {
                        Log.d("SocketIO", "✅ Joined room successfully")
                    } else {
                        Log.e("SocketIO", "❌ Join room failed: $message")
                    }
                } else {
                    Log.e("SocketIO", "❌ Invalid ACK from join_room")
                }
            }
        )
    }




    private fun restartCamera() {
        qrCodeEntry = false
        binding.previewView.visibility = View.VISIBLE
        startCamera()
    }

    private fun isCameraPermissionGranted(): Boolean {
        return ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    companion object {
        private const val TAG = "QR CODE"
    }
}
