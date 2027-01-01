package dev.octoshrimpy.quik.feature.blocking.numbers

object BlockedNumberDialogValidation {

    fun isBlank(address: String): Boolean = address.trim().isEmpty()
}