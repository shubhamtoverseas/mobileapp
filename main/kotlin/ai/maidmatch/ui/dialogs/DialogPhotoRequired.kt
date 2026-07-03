package ai.maidmatch.ui.dialogs

import ai.maidmatch.R
import ai.maidmatch.databinding.PopupPhotoMissingBinding
import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AppCompatDialog

class DialogPhotoRequired(
    context: Context,
    private val onDismissCallback: () -> Unit
) : AppCompatDialog(context, R.style.FullScreenDialogWithStatusBar){

    private lateinit var binding: PopupPhotoMissingBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = PopupPhotoMissingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Assign click listener for data binding
        binding.btnContinue.setOnClickListener {
            onDismissCallback()
        }

        setCancelable(false)
        setCanceledOnTouchOutside(false)
    }

    override fun dismiss() {
        super.dismiss()
    }
}
