package ai.maidmatch.`object`

import android.util.Patterns

/**
 * Updated by Balachandar  on 26-03-2025.
 */
object StringUtility {

    fun stringNotNull(str: String?): Boolean {
        return str != null
    }
    fun stringNotEmpty(str: String): Boolean {
        return str.isNotEmpty()
    }
    @JvmStatic
    fun validateNumberFromString(str: String): Boolean {
        var value: String = str
        value = value.trim { it <= ' ' }.replace("[^0-9]".toRegex(), "|").replace("(\\D)\\1+".toRegex(), "$1")
        val values = value.trim { it <= ' ' }.split("\\|".toRegex()).toTypedArray()
       // val intValues: ArrayList<String> = arrayListOf()
        for (i in values.indices) {
            if (values[i].isNotEmpty() && values[i] != "0" && values[i].length > 7) {
             //   intValues[i] = values[i].toString()
                return true
            }
        }
        return false
    }
    /*
    * Validate input string for null object and not empty string.
    * */
    @JvmStatic
    fun validateString(str: String?): Boolean {
        return stringNotNull(str) && stringNotEmpty(str!!.trim())
    }
    fun validateEmail(email: String): Boolean {
        return Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }
    fun validateEmailInChat(email: String): Boolean {
        if (email.contains(" ")) {
            val splitString = email.split(" ")
            for (value in splitString) {
                if (Patterns.EMAIL_ADDRESS.matcher(value).matches()) {
                    return true
                }
            }
        } else {
            return Patterns.EMAIL_ADDRESS.matcher(email).matches()
        }
        return false
    }
}
