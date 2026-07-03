package ai.maidmatch.utils

sealed class ResolvedLocation {

    data class Local(val country: String) : ResolvedLocation() // HK / MO

    data class Overseas(val actualCountry: String?) : ResolvedLocation()
}