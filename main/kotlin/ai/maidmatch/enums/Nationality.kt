package ai.maidmatch.enums

enum class Nationality(val id: Int, val loginCode: Int) {
    Filipino(71, 8),
    Indonesian(95, 3),
    Thai(198, 0),
    Bangladeshi(18, 0);

    companion object {
        fun fromId(id: Int): Nationality? = entries.find { it.id == id }
    }
}
