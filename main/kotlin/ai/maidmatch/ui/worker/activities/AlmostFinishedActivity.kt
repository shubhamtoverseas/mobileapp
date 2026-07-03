package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityAlmostFinishedBinding
import ai.maidmatch.ui.dialogs.DialogPhotoRequired
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA_FIVE
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA_THREE
import ai.maidmatch.utils.Utils
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.databinding.DataBindingUtil
import com.github.drjacky.imagepicker.ImagePicker
import com.github.drjacky.imagepicker.constant.ImageProvider
import java.io.File

@AndroidEntryPoint
class AlmostFinishedActivity : BaseActivity() {

    lateinit var binding: ActivityAlmostFinishedBinding
    val yes = 0
    val no = 1
    var isSelect = true
    lateinit var file: File
    var key = ""
    var path = ""
    private var isPartnerRegisteredWorker = false
    private lateinit var profileLauncher: ActivityResultLauncher<Intent>
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_almost_finished)
        setUpToolBar()

        profileLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK && result.data != null) {
                // Get the selected image URI
                var originalFilePath =""
                if (result.data?.hasExtra(ImagePicker.EXTRA_FILE_PATH)!!) {
                    originalFilePath =  result.data?.data!!.path.toString()
                }
                val imageUri =  result.data?.data
                // Handle the URI, for example, display it in an ImageView
                //    uri.let { it1 -> compressImage(Intent(), it1, false, null) }
                putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_IMAGE, imageUri.toString())
                val originalImageBitmap =
                    Utils.compressImage(
                        originalFilePath,
                        this
                    )

                MaidMatchApp.bitmap = originalImageBitmap

                startActivity(
                    Intent(
                        this@AlmostFinishedActivity,
                        AddPhotoActivity::class.java)
                        .putExtra(Constants.INTENT_KEY_DATA_TWO, originalFilePath)
                        .putExtra(INTENT_KEY_DATA_THREE, "png")
                )
                startAct(this)
            } else {
                parseError(result)
            }
        }

        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    private fun setUpToolBar() {
        binding.toolBar.ivBack.visibility = View.INVISIBLE
        binding.toolBar.tvTitle.text = resources.getString(R.string.almost_finished)
        binding.clickListener = this
        statusBarColor(R.color.white)
    }




    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                startActivity(
                    Intent(
                        this@AlmostFinishedActivity,
                        Step5Activity::class.java
                    )
                )
                endAct(this)
                finish()
            }
            R.id.btnAddPhoto -> {
               pickProfileImage()
            }
            R.id.btnAddPhotolater -> {
                val dialog = DialogPhotoRequired(this) {
                    dialog.dismiss()       // FIRST
                    goToNextScreen()       // THEN navigate
                }
                dialog.show()
            }
        }
    }
    private fun goToNextScreen() {

        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 7)
        if(getStringDataFromPreferences(Constants.PREFERENCE_KEY_PARTNER_REGISTRATION)=="partner_sent_link"){
            isPartnerRegisteredWorker = true        }
        val intent = Intent(this, ThankYouOrNextStepActivity::class.java).apply {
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
    private fun pickProfileImage() {
        ImagePicker.with(this)
            .crop()
            .cropOval()
            .maxResultSize(512, 512, true)
            .provider(ImageProvider.BOTH) // Or bothCameraGallery()
            .setDismissListener {
                Log.d("ImagePicker", "onDismiss")
            }.createIntentFromDialog { profileLauncher.launch(it) }
    }

    override fun onDestroy() {
        if(dialog.isShowing) {
            dialog.dismiss()
        }
        super.onDestroy()
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            startActivity(Intent(this@AlmostFinishedActivity, Step5Activity::class.java))
            endAct(this@AlmostFinishedActivity)
            finish()
        }
    }
}
