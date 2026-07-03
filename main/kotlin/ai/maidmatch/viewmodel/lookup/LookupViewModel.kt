package ai.maidmatch.viewmodel.lookup

import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.api.response.JsonArrayResponse
import ai.maidmatch.api.response.Resource
import ai.maidmatch.data.LookupRepository
import ai.maidmatch.models.RolesResponse
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * Single-source-of-truth ViewModel for the skills lookup (AN-16 pilot).
 *
 * Contrast with the legacy pattern (`ApiViewModel.getSkillList()` returns a fresh
 * `MutableLiveData` on every call): here [skills] is ONE stable stream the screen observes exactly
 * once. Because the ViewModel outlives the Activity, the loaded state survives configuration
 * changes, and [loadSkills] is idempotent — it no-ops once the data is present, so rotation reuses
 * the cached result instead of re-hitting the network and re-registering observers.
 *
 * The [LookupRepository] is constructor-injected (AN-17), making this class unit-testable with a
 * fake — no Retrofit, no Android framework. See [Factory] for production wiring.
 */
@HiltViewModel
class LookupViewModel @Inject constructor(
    private val repository: LookupRepository,
) : ViewModel() {

    private val _skills = MutableLiveData<Resource<JsonArrayResponse<RolesResponse>>>()
    val skills: LiveData<Resource<JsonArrayResponse<RolesResponse>>> = _skills

    /**
     * Loads skills once. Subsequent calls return the cached success without re-fetching, unless
     * [forceRefresh] is set (e.g. pull-to-refresh).
     */
    fun loadSkills(forceRefresh: Boolean = false) {
        if (!forceRefresh && _skills.value?.internalStatus == InternalStatus.SUCCESS) return
        _skills.value = Resource(internalStatus = InternalStatus.LOADING)
        repository.fetchSkills { result -> _skills.value = result }
    }
}
