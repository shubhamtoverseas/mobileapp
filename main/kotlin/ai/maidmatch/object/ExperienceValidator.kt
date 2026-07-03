package ai.maidmatch.`object`

import ai.maidmatch.models.ExperienceItem
import java.text.SimpleDateFormat
import java.util.Locale

object ExperienceValidator {
    private fun isEditingExperience(exp: ExperienceItem, editingId: Int): Boolean {
        return editingId > 0 && (exp.id == editingId || exp.experience_id == editingId)
    }

    private fun yearMonth(date: String?): String {
        if (date.isNullOrEmpty()) return ""
        return if (date.length >= 7) date.take(7) else date
    }

    private fun getMonthValue(date: String): Int {
        // date format: YYYY-MM
        val parts = date.split("-")
        val year = parts[0].toInt()
        val month = parts[1].toInt()
        return year * 12 + month
    }

    /**
     * Rule 2A — Exact duplicate
     */
    fun findDuplicate(
        experiences: List<ExperienceItem>,
        country: String,
        start: String,
        end: String,
        editingId: Int
    ): Boolean {

        return experiences.any { exp ->
            !isEditingExperience(exp, editingId) &&
                    exp.work_country_id == country &&
                    yearMonth(exp.startDate) == yearMonth(start) &&
                    yearMonth(exp.endDate) == yearMonth(end)
        }
    }

    fun findSameStartDate(
        experiences: List<ExperienceItem>,
        start: String,
        editingId: Int
    ): ExperienceItem? {
        val newStart = yearMonth(start)
        if (newStart.isEmpty()) return null

        return experiences.firstOrNull { exp ->
            !isEditingExperience(exp, editingId) &&
                    yearMonth(exp.startDate) == newStart
        }
    }

    fun monthValue(date: String?): Int {
        if (date.isNullOrEmpty()) return 0
        return try {
            val parts = date.split("-")
            val year = parts[0].toInt()
            val month = parts[1].toInt()
            year * 12 + month
        } catch (e: Exception) {
            0
        }
    }
    /**
     * Rule 2B — Date overlap
     * Same month transition is allowed
     * Example:
     * Exp1 end: Mar 2026
     * Exp2 start: Mar 2026  → VALID
     */
    fun findOverlap(
        experiences: List<ExperienceItem>,
        start: String,
        end: String,
        editingId: Int
    ): ExperienceItem? {

        val newStart = monthValue(start)
        val newEnd = monthValue(end)

        for (exp in experiences) {

            // ignore current editing record
            if (isEditingExperience(exp, editingId)) continue

            if (exp.startDate.isNullOrEmpty() || exp.endDate.isNullOrEmpty())
                continue

            val oldStart = monthValue(exp.startDate!!)
            val oldEnd = monthValue(exp.endDate!!)

            /**
             * Overlap rule
             *
             * newStart < oldEnd
             * AND
             * newEnd > oldStart
             */
            if (newStart < oldEnd && newEnd > oldStart) {
                return exp
            }
        }

        return null
    }
    /**
     * Check if a start date alone falls within any existing experience's range.
     * Used for immediate feedback before end date is entered.
     */
    fun findStartDateOverlap(
        experiences: List<ExperienceItem>,
        start: String,
        editingId: Int
    ): ExperienceItem? {

        val newStart = monthValue(start)
        if (newStart == 0) return null

        for (exp in experiences) {
            if (isEditingExperience(exp, editingId)) continue
            if (exp.startDate.isNullOrEmpty() || exp.endDate.isNullOrEmpty()) continue

            val oldStart = monthValue(exp.startDate!!)
            val oldEnd = monthValue(exp.endDate!!)

            // Start date falls within existing experience's range (exclusive of end boundary)
            if (newStart in oldStart..<oldEnd) {
                return exp
            }
        }
        return null
    }

    fun formatMonth(date: String?): String {

        if (date.isNullOrEmpty()) return ""

        return try {

            val parser = SimpleDateFormat("yyyy-MM", Locale.getDefault())
            val formatter = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

            val parsed = parser.parse(date)
            formatter.format(parsed!!)

        } catch (e: Exception) {
            date
        }
    }
}
