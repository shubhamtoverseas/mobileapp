package ai.maidmatch.ui.dialogs

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.databinding.DialogInterviewLocationBinding
import ai.maidmatch.interfaces.IDialog
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.DialogFragment

class DialogInterviewLocation(
    private var iDialog: IDialog,
    var tag: Int,
    var title: String,
    var interviewType: Int
) :
    DialogFragment(), View.OnClickListener {
    lateinit var binding: DialogInterviewLocationBinding

    lateinit var adapter: RecyclerViewAdapter<RolesResponse>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NO_TITLE, R.style.dialog_theme)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(
            inflater,
            R.layout.dialog_interview_location,
            container,
            false
        )
        init()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dialog?.window?.apply {
            setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            setDimAmount(0.5F) // Subtle dim effect for better UX
            setGravity(Gravity.BOTTOM)

            // Ensure the dialog is full height and fully visible
            val lp = attributes
            lp.width = WindowManager.LayoutParams.MATCH_PARENT
            lp.height = WindowManager.LayoutParams.MATCH_PARENT
            attributes = lp

            // Let the system handle navigation bar insets properly (no bottom gap)
            androidx.core.view.WindowCompat.setDecorFitsSystemWindows(this, true)
        }
    }

    private fun init() {
        binding.tvAlertTitle.text = title
        binding.cardVideo.setOnClickListener(this)
        binding.cardOffice.setOnClickListener(this)
        binding.btnDone.setOnClickListener(this)
        binding.imvCross.setOnClickListener(this)
        binding.tvAlertTitle.text = title
        select(interviewType)
    }
    private fun select(locationId: Int) {

        when (locationId) {
            1 -> {
                binding.cardVideo.strokeColor = ContextCompat.getColor(requireContext(), R.color._009AFA)
                binding.cardOffice.strokeColor = ContextCompat.getColor(requireContext(), R.color._EAEAEA)
                binding.cardVideo.strokeWidth =  binding.cardVideo.context.resources.getDimension(
                    R.dimen.card_stroke_selected).toInt()
                binding.cardOffice.strokeWidth =  binding.cardOffice.context.resources.getDimension(
                    R.dimen.card_stroke_unselected).toInt()
                interviewType = 1
            }
            2 -> {
                binding.cardOffice.strokeColor = ContextCompat.getColor(requireContext(), R.color._009AFA)
                binding.cardVideo.strokeColor = ContextCompat.getColor(requireContext(), R.color._EAEAEA)
                binding.cardOffice.strokeWidth =  binding.cardOffice.context.resources.getDimension(
                    R.dimen.card_stroke_selected
                ).toInt()
                binding.cardVideo.strokeWidth =  binding.cardVideo.context.resources.getDimension(
                    R.dimen.card_stroke_unselected).toInt()
                interviewType = 2
            }
        }
    }
    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.cardVideo -> {
               select(1)
            }
            R.id.cardOffice -> {
              select(2)
            }
            R.id.relativeLayout -> {
                dismiss()
            }
            R.id.imvCross -> {
                dismiss()
            }
            R.id.btnDone -> {
                dismiss()
                val extraData = MyExtraData()
                extraData.valueInt = interviewType
                iDialog.onDialogClick(true, tag, extraData)
            }
        }
    }
}
