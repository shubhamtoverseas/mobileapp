package ai.maidmatch.adapters

import ai.maidmatch.BR
import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.adapters.ChatsAdapter.ViewTypes.VIEW_TYPE_NEW_MESSAGES
import ai.maidmatch.enums.MessageStatus
import ai.maidmatch.interfaces.OnItemClickListenerByPos
import ai.maidmatch.interfaces.OnItemLongClickListener
import ai.maidmatch.models.ChatDiffCallback
import ai.maidmatch.models.ChatItem
import ai.maidmatch.models.ConversationListResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.DateTimeUtils
import android.annotation.SuppressLint
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import androidx.core.graphics.toColorInt
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.databinding.ViewDataBinding
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import java.util.Calendar

class ChatsAdapter(
    var list: List<ChatItem>,
    private val onItemClickListener: OnItemClickListenerByPos<ConversationListResponse>,
    private val loggedId: Int,
    private val longClickListener: OnItemLongClickListener,
    private val isGroupChat: String?
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    init {
        setHasStableIds(true)
    }
    object ViewTypes {
        const val TEXT_MESSAGE = 1
        const val TEXT_MESSAGE_SENDER = 5
        const val IMAGE_MESSAGE = 2
        const val IMAGE_MESSAGE_SENDER = 6
        const val FILE_MESSAGE = 3
        const val FILE_MESSAGE_SENDER = 7
        const val DATE_HEADER = 4
        const val MESSAGE_TYPE_JOB = 9
        const val MESSAGE_TYPE_WORKER = 11
        const val MESSAGE_TYPE_ACTION_REQUIRED = 12
        const val MESSAGE_TYPE_TEMPLATE = 10
        const val VIEW_TYPE_LOADING = 8
        const val VIEW_TYPE_NEW_MESSAGES = 13
    }

    override fun getItemId(position: Int): Long {
        return when (val item = list[position]) {

            is ChatItem.DateHeader ->
                ("date_${item.date}").hashCode().toLong()

            is ChatItem.MessageItem ->
                item.message.id?.toLong()
                    ?: ("local_${item.hashCode()}").hashCode().toLong()

            is ChatItem.NewMessagesSeparator ->
                Long.MAX_VALUE - 5   // constant unique id (only one separator exists)
        }
    }


    override fun getItemCount(): Int = list.size

    override fun getItemViewType(position: Int): Int {
        return when (val item = list[position]) {
            is ChatItem.DateHeader -> ViewTypes.DATE_HEADER
            is ChatItem.NewMessagesSeparator -> VIEW_TYPE_NEW_MESSAGES
            is ChatItem.MessageItem -> {
                val msg = item.message
                msg.type = isGroupChat

                if (msg.platform == "action_required" &&
                    msg.entityType != null &&
                    (msg.entityType == "image_action_required" ||
                            msg.entityType == "biodata_action_required")
                ) {
                    msg.messageType = Constants.MESSAGE_TYPE_ACTION_REQUIRED
                } else if (msg.platform == "action_required" && msg.entityType != null) {
                    msg.messageType = msg.platform ?: msg.messageType
                } else {
                    msg.messageType = msg.entityType ?: msg.messageType
                }

                when (msg.messageType) {
                    Constants.MEDIA_TYPE_TEXT ->
                        if (msg.userId == loggedId || msg.senderId == loggedId) ViewTypes.TEXT_MESSAGE
                        else ViewTypes.TEXT_MESSAGE_SENDER

                    Constants.MEDIA_TYPE_IMAGE ->
                        if (msg.userId == loggedId || msg.senderId == loggedId) ViewTypes.IMAGE_MESSAGE
                        else ViewTypes.IMAGE_MESSAGE_SENDER

                    Constants.MEDIA_TYPE_FILE ->
                        if (msg.userId == loggedId || msg.senderId == loggedId) ViewTypes.FILE_MESSAGE
                        else ViewTypes.FILE_MESSAGE_SENDER

                    Constants.MESSAGE_TYPE_JOB_DETAIL -> ViewTypes.MESSAGE_TYPE_JOB
                    Constants.MESSAGE_TYPE_WORKER_DETAIL -> ViewTypes.MESSAGE_TYPE_WORKER
                    Constants.MESSAGE_TYPE_ACTION_REQUIRED -> ViewTypes.MESSAGE_TYPE_ACTION_REQUIRED
                    Constants.MESSAGE_TYPE_TEMPLATE -> ViewTypes.MESSAGE_TYPE_TEMPLATE

                    else ->
                        if (msg.userId == loggedId || msg.senderId == loggedId) ViewTypes.TEXT_MESSAGE
                        else ViewTypes.TEXT_MESSAGE_SENDER
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            ViewTypes.DATE_HEADER -> {
                val v = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_date_header, parent, false)
                DateHeaderViewHolder(v)
            }

            ViewTypes.TEXT_MESSAGE,
            ViewTypes.TEXT_MESSAGE_SENDER,
            ViewTypes.IMAGE_MESSAGE,
            ViewTypes.IMAGE_MESSAGE_SENDER,
            ViewTypes.FILE_MESSAGE,
            ViewTypes.FILE_MESSAGE_SENDER,
            ViewTypes.MESSAGE_TYPE_JOB,
            ViewTypes.MESSAGE_TYPE_WORKER,
            ViewTypes.MESSAGE_TYPE_ACTION_REQUIRED,
            ViewTypes.MESSAGE_TYPE_TEMPLATE -> {
                val layoutId = getLayoutForViewType(viewType)
                val binding = DataBindingUtil.inflate<ViewDataBinding>(
                    LayoutInflater.from(parent.context),
                    layoutId, parent, false
                )
                MessageViewHolder(binding)
            }

            ViewTypes.VIEW_TYPE_LOADING -> {
                val v = LayoutInflater.from(parent.context)
                    .inflate(R.layout.layout_progress_dialog, parent, false)
                LoadingViewHolder(v)
            }
            VIEW_TYPE_NEW_MESSAGES -> {
                val v = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_new_messages_separator, parent, false)
                NewMessageViewHolder(v)
            }
            else -> throw IllegalArgumentException("Invalid view type")
        }
    }

    // ======= PAYLOADS FIX =========
    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int,
        payloads: MutableList<Any>
    ) {
        // ⭐ STATUS UPDATE ONLY (tick change)
        if (payloads.contains("status_only")) {
            if (holder is MessageViewHolder && list[position] is ChatItem.MessageItem) {
                holder.updateStatusOnly(list[position] as ChatItem.MessageItem)
            }
            return
        }

        if (payloads.contains("translation_toggle")) {
            if (holder is MessageViewHolder && list[position] is ChatItem.MessageItem) {
                holder.updateTranslationOnly(list[position] as ChatItem.MessageItem)
            }
            return
        }
        super.onBindViewHolder(holder, position, payloads)
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = list[position]) {

            is ChatItem.DateHeader -> (holder as DateHeaderViewHolder).bind(item.date)

            is ChatItem.MessageItem -> {
                val msg = item.message
                val messageHolder = holder as MessageViewHolder
                val viewType = getItemViewType(position)

                messageHolder.bind(msg, position, viewType)

                // ----- ViewTranslation click only -----
                val vt = holder.itemView.findViewById<TextView>(R.id.view_translation)
                if (vt != null && vt.isVisible) {
                    vt.setOnClickListener {
                        val pos = holder.bindingAdapterPosition
                        if (pos != RecyclerView.NO_POSITION) {
                            onItemClickListener.onItemClickByPos(it, msg, pos)
                        }
                    }
                }

                // ----- Item Click (images, files, etc) -----
                holder.itemView.setOnClickListener {
                    val pos = holder.bindingAdapterPosition
                    if (pos != RecyclerView.NO_POSITION) {
                        onItemClickListener.onItemClickByPos(it, msg, pos)
                    }
                }

                // ----- Long click delete -----
                holder.itemView.setOnLongClickListener {
                    val isMine = msg.userId == loggedId || msg.senderId == loggedId
                    if (isMine && canDelete(msg.createdAt ?: "")) {
                        val popup = PopupMenu(holder.itemView.context, holder.itemView)
                        popup.menuInflater.inflate(R.menu.delete_menu, popup.menu)
                        popup.gravity = Gravity.END
                        popup.setOnMenuItemClickListener {
                            if (it.itemId == R.id.deleteMessage) {
                                longClickListener.onItemLongClick(msg)
                                true
                            } else false
                        }
                        popup.show()
                    }
                    true
                }
            }
            is ChatItem.NewMessagesSeparator ->
                (holder as NewMessageViewHolder).bind(item.count)

        }
    }




    fun updateList(newList: List<ChatItem>) {
        val newCopy = newList.toList()
        val diff = DiffUtil.calculateDiff(ChatDiffCallback(list, newCopy))
        list = newCopy
        diff.dispatchUpdatesTo(this)
    }

    private fun getLayoutForViewType(viewType: Int): Int {
        return when (viewType) {
            ViewTypes.TEXT_MESSAGE -> R.layout.item_chat_text
            ViewTypes.TEXT_MESSAGE_SENDER -> R.layout.item_chat_text_sender
            ViewTypes.IMAGE_MESSAGE -> R.layout.item_chat_image
            ViewTypes.IMAGE_MESSAGE_SENDER -> R.layout.item_chat_image_sender
            ViewTypes.FILE_MESSAGE -> R.layout.item_chat_doc
            ViewTypes.FILE_MESSAGE_SENDER -> R.layout.item_chat_doc_sender
            ViewTypes.MESSAGE_TYPE_JOB -> R.layout.item_chat_job_detail
            ViewTypes.MESSAGE_TYPE_WORKER -> R.layout.item_chat_worker_details
            ViewTypes.MESSAGE_TYPE_ACTION_REQUIRED -> R.layout.item_chat_action_required
            ViewTypes.MESSAGE_TYPE_TEMPLATE -> R.layout.item_chat_text_friend
            else -> R.layout.item_chat_text_friend
        }
    }

    private fun canDelete(timestamp: String): Boolean {
        val time = DateTimeUtils.getTimeInMillis(timestamp, Constants.DATE_FORMAT_MONGO_DB)
        if (time <= 0) return false

        val msgCal = Calendar.getInstance().apply {
            timeInMillis = time
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        return msgCal.timeInMillis == today.timeInMillis
    }

    class LoadingViewHolder(v: View) : RecyclerView.ViewHolder(v)

    class DateHeaderViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        private val t: TextView = v.findViewById(R.id.date_header_txt)
        fun bind(date: String) {
            t.text = date
        }
    }

    class MessageViewHolder(private val binding: ViewDataBinding) :
        RecyclerView.ViewHolder(binding.root) {


        fun updateStatusOnly(item: ChatItem.MessageItem) {

            val msg = item.message

            val inline = binding.root.findViewById<View>(R.id.inlineLayout)
            val statusView: ImageView? =
                if (inline?.visibility == View.VISIBLE)
                    binding.root.findViewById(R.id.ivStatusInline)
                else
                    binding.root.findViewById(R.id.ivStatusStacked)

            statusView?.let { iv ->

                when (msg.status) {
                    MessageStatus.SENDING -> {
                        iv.setImageResource(R.drawable.ic_clock)
                        startClockPulse(iv)
                    }
                    MessageStatus.SENT -> {
                        stopClockPulse(iv)
                        iv.setImageResource(R.drawable.ic_single_tick)
                    }
                    MessageStatus.READ -> {
                        stopClockPulse(iv)
                        iv.setImageResource(R.drawable.ic_double_tick)
                    }
                }
            }
        }

        private fun startClockPulse(view: View) {

            view.animate().cancel() // prevent recycled animation bug

            view.alpha = 1f

            view.animate()
                .alpha(0.3f)
                .setDuration(450)
                .withEndAction {
                    view.animate()
                        .alpha(1f)
                        .setDuration(450)
                        .withEndAction {
                            startClockPulse(view) // loop animation
                        }
                }
        }
        private fun stopClockPulse(view: View?) {
            view?.animate()?.cancel()
            view?.alpha = 1f
        }

        @SuppressLint("SetTextI18n")
        fun bind(message: ConversationListResponse, pos: Int, viewType: Int) {
            binding.setVariable(BR.item, message)
            binding.setVariable(BR.position, pos)

            val inline = binding.root.findViewById<View>(R.id.inlineLayout)
            val stacked = binding.root.findViewById<View>(R.id.stackedLayout)

            val isSingleLine = message.content.orEmpty().length <= 20 &&
                    !message.content.orEmpty().contains("\n")

            if (isSingleLine) {
                inline?.visibility = View.VISIBLE
                stacked?.visibility = View.GONE
                binding.root.setTag(R.id.tag_layout_type, "inline")
            } else {
                inline?.visibility = View.GONE
                stacked?.visibility = View.VISIBLE
                binding.root.setTag(R.id.tag_layout_type, "stacked")
            }


            // ----- GROUP CHAT UI -----
            if (message.type == "GROUP" &&
                (viewType == ViewTypes.TEXT_MESSAGE_SENDER ||
                        viewType == ViewTypes.IMAGE_MESSAGE_SENDER ||
                        viewType == ViewTypes.FILE_MESSAGE_SENDER)
            ) {
                val senderName = binding.root.findViewById<TextView>(R.id.sender_name)
                val card = binding.root.findViewById<com.google.android.material.card.MaterialCardView>(
                    R.id.sender_card_view
                )

                senderName?.visibility = View.VISIBLE
                senderName?.text =
                    if (message.roleType != null)
                        "${message.senderName} (${message.roleType})"
                    else message.senderName

                val textColors = listOf("#D34D7B", "#9020FF", "#EC407A")
                senderName?.setTextColor(textColors.random().toColorInt())

                val bgColors = listOf("#FBF3FA", "#F0E8FD", "#EAF6FF")
                card?.setCardBackgroundColor(bgColors[pos % bgColors.size].toColorInt())
            }

            val targetTextView =
                if (inline?.isVisible == true)
                    binding.root.findViewById<TextView>(R.id.messageTextInline)
                else
                    binding.root.findViewById(R.id.messageTextStacked)

            val finalText =
                if (message.isTranslated)
                    message.getFormattedMessage(message.content)
                else {
                    val translated = when (MaidMatchApp.LANGUAGE_CODE) {
                        Constants.ENGLISH_CODE -> message.content_en
                        Constants.INDONESIAN_API_CODE -> message.content_id
                        Constants.TRADITIONAL_CHINESE_CODE -> message.content_zh_tw
                        Constants.SIMPLIFIED_CHINESE_CODE -> message.content_zh_cn
                        else -> message.content_en
                    }
                    message.getFormattedMessage(translated)
                }

            targetTextView?.text = finalText

            val timeTarget =
                if (inline?.isVisible == true)
                    binding.root.findViewById<TextView>(R.id.timeTextInline)
                else
                    binding.root.findViewById(R.id.timeTextStacked)

            timeTarget?.text = message.showDate(binding.root.context)

            val vt = binding.root.findViewById<TextView>(R.id.view_translation)
            vt?.text = if (message.isTranslated) "View Translation" else "View Original"
// --- STATUS ICON HANDLING (only for my messages) ---

                val inlineLayout = binding.root.findViewById<View?>(R.id.inlineLayout)
                val statusView: ImageView? =
                    if (inlineLayout?.visibility == View.VISIBLE)
                        binding.root.findViewById(R.id.ivStatusInline)
                    else
                        binding.root.findViewById(R.id.ivStatusStacked)

             /*   statusView?.let { iv ->

                    iv.visibility = View.VISIBLE

                    when (message.status) {

                        MessageStatus.SENDING -> {
                            iv.setImageResource(R.drawable.ic_clock)
                            startClockPulse(iv)
                        }

                        MessageStatus.SENT -> {
                            iv.setImageResource(R.drawable.ic_single_tick)
                          stopClockPulse(iv)
                        }

                        MessageStatus.READ -> {
                            iv.setImageResource(R.drawable.ic_double_tick)
                            stopClockPulse(iv)
                        }
                    }
                }*/

            binding.executePendingBindings()
        }

        @SuppressLint("SetTextI18n")
        fun updateTranslationOnly(item: ChatItem.MessageItem) {

            val msg = item.message

            val layoutType = binding.root.getTag(R.id.tag_layout_type) as? String ?: "stacked"

            val target: TextView? =
                if (layoutType == "inline")
                    binding.root.findViewById(R.id.messageTextInline)
                else
                    binding.root.findViewById(R.id.messageTextStacked)

            val translatedText = if (msg.isTranslated) {
                msg.content
            } else {
                when (MaidMatchApp.LANGUAGE_CODE) {
                    Constants.ENGLISH_CODE -> msg.content_en
                    Constants.INDONESIAN_API_CODE -> msg.content_id
                    Constants.TRADITIONAL_CHINESE_CODE -> msg.content_zh_tw
                    Constants.SIMPLIFIED_CHINESE_CODE -> msg.content_zh_cn
                    else -> msg.content_en
                }
            }

            target?.text = msg.getFormattedMessage(translatedText)

            binding.root.findViewById<TextView>(R.id.view_translation)?.text =
                if (msg.isTranslated) "View Translation" else "View Original"
        }
    }

    class NewMessageViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        private val txt: TextView = v.findViewById(R.id.tvNewMsg)

        fun bind(count: Int) {
            txt.text = itemView.context.resources.getQuantityString(
                R.plurals.unread_messages,
                count,
                count
            )
        }
    }

}
