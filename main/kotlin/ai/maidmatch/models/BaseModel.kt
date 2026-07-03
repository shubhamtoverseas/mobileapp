package ai.maidmatch.models

import androidx.databinding.BaseObservable
import kotlinx.serialization.Serializable

@Serializable
open class BaseModel : BaseObservable() {
    var isSelect: Boolean = false
    var isAll:Boolean = false

    /**
     * DiffUtil identity — are [this] and [other] the same logical row (e.g. same id)?
     * Default is reference identity, which makes [RecyclerViewAdapter.submitList] behave like a full
     * refresh (correct, just no diff benefit). Override per model (compare ids) to get granular,
     * animated updates that preserve scroll position.
     */
    open fun areItemsTheSame(other: BaseModel): Boolean = this === other

    /**
     * DiffUtil content equality — do [this] and [other] render identically? Only consulted when
     * [areItemsTheSame] is true. Default is reference identity. Override to compare the fields that
     * affect the row's appearance so unchanged rows aren't rebound.
     */
    open fun areContentsTheSame(other: BaseModel): Boolean = this === other
}
