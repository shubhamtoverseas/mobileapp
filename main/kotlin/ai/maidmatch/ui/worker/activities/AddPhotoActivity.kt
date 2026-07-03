package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityAddPhotoBinding
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA_FIVE
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA_THREE
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA_TWO
import ai.maidmatch.`object`.Constants.PREFERENCE_KEY_USER_IMAGE
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import com.github.drjacky.imagepicker.ImagePicker
import com.github.drjacky.imagepicker.constant.ImageProvider
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

@AndroidEntryPoint
class AddPhotoActivity : BaseActivity() {

    private lateinit var binding: ActivityAddPhotoBinding
    private lateinit var viewModel: ApiViewModel

    private var cropImageBitmap: Bitmap? = null
    private var originalImageBitmap: Bitmap? = null

    private lateinit var mProfileUri: Uri
    private lateinit var mOriginalProfileUri: Uri

    private var croppedPath: String? = null
    private var fullPath: String? = null
    private var uploadCount = 0

    private var isFinish = false
    private var type = "png"
    private val radius = 25f
    private var isPartnerRegisteredWorker = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_add_photo)
        setUpToolBar()
        init()
        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    override fun onDestroy() {
        super.onDestroy()
        // Release the static hand-off bitmap so the (potentially multi-MB) full-res image
        // isn't pinned for the app's lifetime. Skip on config-change recreation, since the
        // recreated instance re-reads MaidMatchApp.bitmap in init().
        if (!isChangingConfigurations) {
            MaidMatchApp.bitmap = null
        }
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun setUpToolBar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.ivRight.visibility = View.VISIBLE
        binding.toolBar.ivRight.setBackgroundRes(R.drawable.ic_edit_color)
        binding.toolBar.tvTitle.text = resources.getString(R.string.almost_finished)
        binding.clickListener = this
        statusBarColor(R.color.white)
    }

    private fun init() {
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        observeViewModel()

        mProfileUri = getStringDataFromPreferences(PREFERENCE_KEY_USER_IMAGE).toUri()
        cropImageBitmap = Utils.compressImage(mProfileUri.toString(), this)

        if (intent.hasExtra(INTENT_KEY_DATA_TWO)) {
            mOriginalProfileUri = intent.getStringExtra(INTENT_KEY_DATA_TWO)!!.toUri()
        }

        originalImageBitmap = MaidMatchApp.bitmap
        if (intent.hasExtra(INTENT_KEY_DATA_THREE)) {
            type = intent.getStringExtra(INTENT_KEY_DATA_THREE)!!
        }
        setDataOnUI()
    }

    private fun setDataOnUI() {
        applyBlur( binding.blurView, radius)

        binding.ivProfile.setImageBitmap(cropImageBitmap)
        binding.ivFullProfile.setImageBitmap(originalImageBitmap)
        binding.originalImageView.setImageBitmap(originalImageBitmap)

        binding.btnFinish.isEnabled = true
        binding.btnFinish.isClickable = true
        binding.btnFinish.background = ResourcesCompat.getDrawable(resources,R.drawable.drawable_button_bg, null)
        binding.btnFinish.setTextColor(ContextCompat.getColor(this, R.color.white))
    }

    private fun observeViewModel() {
        viewModel.uploadImageOnAmazonObserver.observe(this) { resource ->
            if (resource.code == Constants.SUCCESS) {
                uploadCount++
                if (uploadCount == 2) {
                    croppedPath?.let { cropped ->
                        fullPath?.let { full ->
                            apiMediaUpload(cropped, full)
                        }
                    }
                }
            } else {
                showError(resource.message)
            }
        }
    }

    private fun checkIfNeedToUploadImageOnAmazon(type: String, file: File, isCropped: Boolean) {
        val key = if (isCropped) "profile/cropped" else "profile/full-length"
        apiUploadUrl(type, key, file)
    }

    private fun apiUploadUrl(type: String, key: String, file: File) {
        val request = RequestBuilder().apply {
            file_extension = type
            path = key
        }

        viewModel.getSignedURL(request, this@AddPhotoActivity).observe(this) {
            when (it.internalStatus) {
                InternalStatus.SUCCESS -> {
                    val url = it.data?.dataObject?.url
                    val path = it.data?.dataObject?.filename
                    if (url != null && path != null) {
                        if (key == "profile/cropped") croppedPath = path else fullPath = path
                        uploadFileOnAmazon(url, file)
                    }
                }
                InternalStatus.ERROR -> showError(it.errorMessage)
                else -> {}
            }
        }
    }

    private fun uploadFileOnAmazon(signedUrl: String, file: File) {
        val requestFile = file.asRequestBody(Constants.CONTENT_IMAGE.toMediaTypeOrNull())
        viewModel.uploadImageOnAmazonApi(signedUrl, requestFile, true, MyExtraData())
    }

    private fun apiMediaUpload(croppedPath: String, fullPath: String) {
        val request = RequestBuilder().apply {
            path = croppedPath
            originalImagePath = fullPath
        }

        viewModel.mediaUpload(request, this@AddPhotoActivity, true).observe(this) {
            when (it.internalStatus) {
                InternalStatus.SUCCESS -> {
                    isFinish = true
                    goToNextScreen()
                }

                InternalStatus.ERROR -> showError(it.errorMessage)
                else -> {}
            }
        }
    }

    private fun pickProfileImage() {
        ImagePicker.with(this)
            .crop()
            .cropOval()
            .maxResultSize(1024, 1024, true)
            .provider(ImageProvider.BOTH)
            .createIntentFromDialog { profileLauncher.launch(it) }
    }

    private var profileLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK && result.data != null) {
                mProfileUri = result.data?.data!!
                cropImageBitmap = Utils.compressImage(mProfileUri.toString(), this)
                binding.ivProfile.setImageBitmap(cropImageBitmap)
                var originalFilePath =""
                if (result.data?.hasExtra(ImagePicker.EXTRA_FILE_PATH)!!) {
                    originalFilePath =  result.data?.data!!.path.toString()
                }
                // Handle the URI, for example, display it in an ImageView
                //    uri.let { it1 -> compressImage(Intent(), it1, false, null) }

                // compressImage(Intent(), uri, false, null)
                val originalImageBitmap =
                    Utils.compressImage(
                        originalFilePath,
                        this
                    )
                binding.originalImageView.setImageBitmap(originalImageBitmap)
            }
        }

    private fun goToNextScreen() {

        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 7)
        if(getStringDataFromPreferences(Constants.PREFERENCE_KEY_PARTNER_REGISTRATION)=="partner_sent_link"){
            isPartnerRegisteredWorker = true
        }
        val intent = Intent(this,  ThankYouOrNextStepActivity::class.java).apply {
                putExtra(
                    INTENT_KEY_DATA,
                    getString(R.string.you_are_one_step_closer_to_finding_the_perfect_job_match)
                )
                putExtra(INTENT_KEY_DATA_FIVE, true)
                putExtra(INTENT_KEY_DATA_THREE, isPartnerRegisteredWorker)

            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        startActivity(intent)
        finish()

    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivBack -> finish()
            R.id.ivRight -> pickProfileImage()
            R.id.btnFinish -> {
                checkIfNeedToUploadImageOnAmazon(type, File(mProfileUri.path!!), true)
                checkIfNeedToUploadImageOnAmazon(type, File(mOriginalProfileUri.path!!), false)
            }
        }
    }

    private fun showError(message: String?) {
        message?.let { onInfo(it) }
    }
}
