package ai.maidmatch.ui.worker.profile

import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.`object`.Constants
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import android.widget.ImageView
import androidx.activity.result.ActivityResult
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import com.github.drjacky.imagepicker.ImagePicker
import com.github.drjacky.imagepicker.constant.ImageProvider
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

/**
 * Owns the profile-photo pick + upload flow that used to live inside [MyProfileFragment].
 *
 * The two-step Amazon upload (cropped + full-length) and its bookkeeping state are fully
 * encapsulated here; the fragment only registers the [ActivityResult] launcher (which needs
 * the fragment lifecycle) and forwards results in via [onImagePicked].
 */
class ProfileImageUploader(
    private val fragment: Fragment,
    private val viewModel: ApiViewModel,
    private val imageView: () -> ImageView,
    private val onLoading: (Boolean) -> Unit,
    private val onInfo: (String) -> Unit,
    private val onProfileRefresh: () -> Unit,
) {

    private val type = "png"

    private var uploadCount = 0
    private var croppedPath: String? = null
    private var fullPath: String? = null
    private var cropImageBitmap: Bitmap? = null
    private lateinit var mProfileUri: Uri
    private lateinit var mOriginalProfileUri: Uri

    /** Register the Amazon-upload result observer. Call once, e.g. from the fragment's init. */
    fun observe() {
        viewModel.uploadImageOnAmazonObserver.observe(fragment.viewLifecycleOwner) { resource ->
            if (resource.code == Constants.SUCCESS) {
                uploadCount++
                if (uploadCount == 2) {
                    val cropped = croppedPath ?: return@observe
                    val full = fullPath ?: return@observe
                    apiMediaUpload(cropped, full)
                }
            } else {
                showError(resource.message)
            }
        }
    }

    /** Build the image-picker intent; [launch] receives it and fires the fragment's launcher. */
    fun pickProfileImage(launch: (Intent) -> Unit) {
        ImagePicker.with(fragment.requireActivity())
            .crop()
            .cropOval()
            .maxResultSize(512, 512, true)
            .provider(ImageProvider.BOTH)
            .setDismissListener { Log.d("ImagePicker", "onDismiss") }
            .createIntentFromDialog { launch(it) }
    }

    /** Handle a successful pick result (caller has already checked RESULT_OK + non-null data). */
    fun onImagePicked(result: ActivityResult) {
        uploadCount = 0
        mProfileUri = result.data?.data!!
        cropImageBitmap = Utils.compressImage(mProfileUri.toString(), fragment.requireContext())
        HomeActivity.isNotPhotoUpload = true
        var originalFilePath = ""
        if (result.data?.hasExtra(ImagePicker.EXTRA_FILE_PATH)!!) {
            originalFilePath = result.data?.data!!.path.toString()
        }
        mOriginalProfileUri = originalFilePath.toUri()
        checkIfNeedToUploadImageOnAmazon(File(mProfileUri.path!!), true)
        checkIfNeedToUploadImageOnAmazon(File(mOriginalProfileUri.path!!), false)
    }

    private fun checkIfNeedToUploadImageOnAmazon(file: File, isCropped: Boolean) {
        val key = if (isCropped) "profile/cropped" else "profile/full-length"
        apiUploadUrl(key, file)
    }

    private fun apiUploadUrl(key: String, file: File) {
        val request = RequestBuilder().apply {
            file_extension = type
            path = key
        }

        viewModel.getSignedURL(request, fragment.requireActivity()).observe(fragment.viewLifecycleOwner) {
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

        viewModel.mediaUpload(request, fragment.requireActivity(), true).observe(fragment.viewLifecycleOwner) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> onLoading(true)
                InternalStatus.SUCCESS -> {
                    onLoading(false)
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            onInfo(it.data.message!!)
                            imageView().setImageBitmap(cropImageBitmap)
                            onProfileRefresh()
                        } else {
                            onInfo(it.data.message!!)
                        }
                    }
                }
                InternalStatus.ERROR -> showError(it.errorMessage)
                else -> {}
            }
        }
    }

    private fun showError(message: String?) {
        message?.let { onInfo(it) }
    }
}
