package ai.maidmatch.adapters

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.models.DocumentItem
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

class DocumentAdapter(
    private val items: List<DocumentItem>,
    private val onStatusClick: (DocumentItem, Int) -> Unit // Lambda for status click
) : RecyclerView.Adapter<DocumentAdapter.DocumentViewHolder>() {

    class DocumentViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.tvTitle)
        val status: TextView = view.findViewById(R.id.tvStatus)
        val verified: ImageView = view.findViewById(R.id.imgVerified)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DocumentViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_identity_verification, parent, false)
        return DocumentViewHolder(view)
    }

    override fun onBindViewHolder(holder: DocumentViewHolder, position: Int) {
        val item = items[position]
        holder.title.text = item.title
        holder.status.text = item.status.toString()

        if(item.status == ContextCompat.getString(MaidMatchApp.getInstance(),R.string.verified) || item.status == "verified"  || item.status == "Verified" || item.ptDocumentStatus==1 ||item.ptDocumentStatus==1.0) {
            holder.verified.visibility = View.VISIBLE
            holder.status.visibility = View.GONE
        }else if(item.ptDocumentStatus == 0 && item.status=="") {
            holder.verified.visibility = View.GONE
            holder.status.text = ContextCompat.getString(MaidMatchApp.getInstance(),R.string.not_complete)
            holder.status.setTextColor(ContextCompat.getColorStateList(holder.itemView.context, R.color._E15955))
            holder.status.backgroundTintList = ContextCompat.getColorStateList(holder.itemView.context,  R.color._FECDD2)
        }else{
            holder.verified.visibility = View.GONE
            holder.status.setTextColor(ContextCompat.getColorStateList(holder.itemView.context, item.statusTextColor))
            holder.status.backgroundTintList = ContextCompat.getColorStateList(holder.itemView.context, item.statusBgColor)
        }
        // Set onClickListener for the status TextView
        holder.itemView.setOnClickListener {
            onStatusClick(item, position) // Pass the clicked item and position
        }
    }

    override fun getItemCount(): Int = items.size
}
