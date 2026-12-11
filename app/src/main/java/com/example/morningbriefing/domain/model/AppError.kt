package com.example.morningbriefing.domain.model

/**
 * Typed domain and UI error hierarchy mapped cleanly to Czech user-facing messages.
 */
sealed class AppError {
    data class NetworkError(
        val detail: String? = null
    ) : AppError()

    data class ParseError(
        val source: String,
        val detail: String? = null
    ) : AppError()

    data class PermissionMissingError(
        val permissionLabel: String
    ) : AppError()

    data class DatabaseError(
        val detail: String? = null
    ) : AppError()

    fun toCzechMessage(): String = when (this) {
        is NetworkError -> detail?.takeIf { it.isNotBlank() }
            ?: "Chyba síťového připojení. Zkontrolujte Wi-Fi nebo mobilní data."
        is ParseError -> "Nepodařilo se zpracovat data ze zdroje $source."
        is PermissionMissingError -> "Chybí oprávnění: $permissionLabel."
        is DatabaseError -> detail?.takeIf { it.isNotBlank() }
            ?: "Nepodařilo se uložit nebo načíst data z lokální databáze."
    }
}
