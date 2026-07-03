package ai.maidmatch.utils

import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.api.response.Resource
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.base.BaseFragment
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer

/**
 * Collapses the LOADING/SUCCESS/ERROR/IDLE boilerplate that every screen repeats
 * around a ViewModel `LiveData<Resource<T>>`:
 *
 *  - LOADING -> show the loading bar
 *  - SUCCESS -> hide the loading bar, then run [onSuccess]
 *  - ERROR   -> hide the loading bar, then run [onError]
 *              (defaults to [BaseActivity.processError])
 *  - IDLE    -> no-op
 *
 * Replaces ~20 lines of `when (it.internalStatus)` per call site with a single
 * lambda. Pass [onError] only when a screen needs custom error handling instead
 * of the standard error dialog.
 */
inline fun <T> LiveData<Resource<T>>.observeResource(
    activity: BaseActivity,
    owner: LifecycleOwner = activity,
    crossinline onError: (Resource<T>) -> Unit = {
        activity.processError(it.errorMessage, it.exception, it.statusCode)
    },
    crossinline onSuccess: (Resource<T>) -> Unit,
) {
    val source = this
    val observer = object : Observer<Resource<T>> {
        override fun onChanged(value: Resource<T>) {
            when (value.internalStatus) {
                InternalStatus.LOADING -> activity.enableLoadingBar(true)
                InternalStatus.SUCCESS -> {
                    activity.enableLoadingBar(false)
                    // One-shot request: drop this observer (and the per-call LiveData + captured
                    // activity it retains) as soon as the terminal result arrives, instead of
                    // lingering until the lifecycle owner is destroyed.
                    source.removeObserver(this)
                    onSuccess(value)
                }
                InternalStatus.ERROR -> {
                    activity.enableLoadingBar(false)
                    source.removeObserver(this)
                    onError(value)
                }
                InternalStatus.IDLE -> { /* no-op */ }
            }
        }
    }
    observe(owner, observer)
}

/**
 * Fragment overload of [observeResource]. Defaults the lifecycle [owner] to the
 * fragment itself to preserve existing call-site behavior; pass
 * `owner = viewLifecycleOwner` explicitly where the original code did.
 */
inline fun <T> LiveData<Resource<T>>.observeResource(
    fragment: BaseFragment,
    owner: LifecycleOwner = fragment,
    crossinline onError: (Resource<T>) -> Unit = {
        fragment.processError(it.errorMessage, it.exception, it.statusCode)
    },
    crossinline onSuccess: (Resource<T>) -> Unit,
) {
    val source = this
    val observer = object : Observer<Resource<T>> {
        override fun onChanged(value: Resource<T>) {
            when (value.internalStatus) {
                InternalStatus.LOADING -> fragment.enableLoadingBar(true)
                InternalStatus.SUCCESS -> {
                    fragment.enableLoadingBar(false)
                    // One-shot request: drop this observer (and the per-call LiveData + captured
                    // fragment it retains) as soon as the terminal result arrives, instead of
                    // lingering until the lifecycle owner is destroyed.
                    source.removeObserver(this)
                    onSuccess(value)
                }
                InternalStatus.ERROR -> {
                    fragment.enableLoadingBar(false)
                    source.removeObserver(this)
                    onError(value)
                }
                InternalStatus.IDLE -> { /* no-op */ }
            }
        }
    }
    observe(owner, observer)
}
