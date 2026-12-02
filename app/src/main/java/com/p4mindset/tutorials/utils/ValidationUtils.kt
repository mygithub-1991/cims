package com.p4mindset.tutorials.utils

/**
 * ValidationUtils - Input validation and sanitization utilities
 *
 * Provides secure validation for common input types to prevent:
 * - SQL injection
 * - XSS attacks
 * - Invalid data entry
 * - Business logic errors
 */
object ValidationUtils {

    /**
     * Validates Indian mobile phone number
     * Format: 10 digits starting with 6-9
     */
    fun isValidIndianPhone(phone: String): Boolean {
        return phone.matches(Regex("^[6-9]\\d{9}$"))
    }

    /**
     * Validates email address
     */
    fun isValidEmail(email: String): Boolean {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    /**
     * Validates amount/fees (positive number, max 7 digits)
     */
    fun isValidAmount(amount: Double): Boolean {
        return amount > 0 && amount <= 9999999.99
    }

    /**
     * Validates amount string
     */
    fun isValidAmountString(amountStr: String): Boolean {
        val amount = amountStr.toDoubleOrNull() ?: return false
        return isValidAmount(amount)
    }

    /**
     * Validates name (alphabets, spaces, dots only, 2-50 chars)
     */
    fun isValidName(name: String): Boolean {
        return name.matches(Regex("^[a-zA-Z.\\s]{2,50}$"))
    }

    /**
     * Validates roll number (alphanumeric, 3-20 chars)
     */
    fun isValidRollNumber(rollNumber: String): Boolean {
        return rollNumber.matches(Regex("^[a-zA-Z0-9]{3,20}$"))
    }

    /**
     * Validates pincode (6 digits)
     */
    fun isValidPincode(pincode: String): Boolean {
        return pincode.matches(Regex("^\\d{6}$"))
    }

    /**
     * Sanitizes input by removing potentially dangerous characters
     * Prevents XSS and SQL injection
     */
    fun sanitizeInput(input: String): String {
        return input.trim()
            .replace(Regex("[<>'\";`]"), "")
            .take(500) // Limit length
    }

    /**
     * Validates text length
     */
    fun isValidLength(text: String, minLength: Int, maxLength: Int): Boolean {
        return text.length in minLength..maxLength
    }

    /**
     * Validates date is not in future (for DOB, joining date, etc.)
     */
    fun isNotFutureDate(timestamp: Long): Boolean {
        return timestamp <= System.currentTimeMillis()
    }

    /**
     * Validates date is within reasonable range (last 100 years)
     */
    fun isReasonableDate(timestamp: Long): Boolean {
        val hundredYearsAgo = System.currentTimeMillis() - (100L * 365 * 24 * 60 * 60 * 1000)
        val now = System.currentTimeMillis()
        return timestamp in hundredYearsAgo..now
    }

    /**
     * Comprehensive validation result
     */
    sealed class ValidationResult {
        object Success : ValidationResult()
        data class Error(val messages: List<String>) : ValidationResult()

        fun isValid(): Boolean = this is Success
    }

    /**
     * Builder pattern for form validation
     */
    class FormValidator {
        private val errors = mutableListOf<String>()

        fun required(value: String?, fieldName: String): FormValidator {
            if (value.isNullOrBlank()) {
                errors.add("$fieldName is required")
            }
            return this
        }

        fun validPhone(phone: String?, fieldName: String = "Phone number"): FormValidator {
            if (phone != null && phone.isNotEmpty() && !isValidIndianPhone(phone)) {
                errors.add("$fieldName must be a valid 10-digit mobile number")
            }
            return this
        }

        fun validEmail(email: String?, fieldName: String = "Email"): FormValidator {
            if (email != null && email.isNotEmpty() && !isValidEmail(email)) {
                errors.add("$fieldName must be a valid email address")
            }
            return this
        }

        fun validAmount(amount: String?, fieldName: String = "Amount"): FormValidator {
            if (amount != null && amount.isNotEmpty()) {
                if (!isValidAmountString(amount)) {
                    errors.add("$fieldName must be a valid positive number")
                }
            }
            return this
        }

        fun validName(name: String?, fieldName: String = "Name"): FormValidator {
            if (name != null && name.isNotEmpty() && !isValidName(name)) {
                errors.add("$fieldName must contain only letters and spaces (2-50 characters)")
            }
            return this
        }

        fun minLength(value: String?, minLength: Int, fieldName: String): FormValidator {
            if (value != null && value.length < minLength) {
                errors.add("$fieldName must be at least $minLength characters")
            }
            return this
        }

        fun maxLength(value: String?, maxLength: Int, fieldName: String): FormValidator {
            if (value != null && value.length > maxLength) {
                errors.add("$fieldName must not exceed $maxLength characters")
            }
            return this
        }

        fun custom(condition: Boolean, errorMessage: String): FormValidator {
            if (!condition) {
                errors.add(errorMessage)
            }
            return this
        }

        fun validate(): ValidationResult {
            return if (errors.isEmpty()) {
                ValidationResult.Success
            } else {
                ValidationResult.Error(errors)
            }
        }

        fun getFirstError(): String? = errors.firstOrNull()
    }
}
