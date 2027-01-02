package de.domjos.cloudapp2.core.ui.helper

import java.text.SimpleDateFormat
import java.util.Locale

class Validator {

    @Suppress("unused")
    companion object {
        fun check(empty: Boolean, minLength: Int, maxLength: Int, input: String): Boolean {
            return if(empty) {
                if(input.isEmpty()) {
                    true
                } else {
                    input.length in minLength..maxLength
                }
            } else {
                input.isNotEmpty() && input.length in minLength..maxLength
            }
        }

        fun checkUrl(input: String): Boolean {
            return input.matches(Regex("^[-a-zA-Z0-9+&@#/%?=~_|!:,.;]*[-a-zA-Z0-9+&@#/%=~_|]"))
        }

        fun checkDate(input: String, format: String): Boolean {
            if(input.isNotEmpty()) {
                val frm = SimpleDateFormat(format, Locale.getDefault())
                try {
                    frm.parse(input)
                    return true
                } catch (_: Exception) {
                }
                return false
            } else {
                return true
            }
        }
    }
}