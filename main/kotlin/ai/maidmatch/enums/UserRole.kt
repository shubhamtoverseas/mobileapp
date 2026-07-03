package ai.maidmatch.enums

enum class UserRole(val id: Int) {
    Employer(2),
    Employee(3),
    Helper(4);

    companion object {
        fun fromId(id: Int): UserRole? = entries.find { it.id == id }
    }
}
