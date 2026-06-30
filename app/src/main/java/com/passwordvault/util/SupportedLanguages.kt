package com.passwordvault.util

import java.util.Locale

data class AppLanguage(
    val code: String,
    val displayName: String,
    val locale: Locale
)

object SupportedLanguages {
    val default = AppLanguage("en", "English", Locale.ENGLISH)

    val all: List<AppLanguage> = listOf(default)

    fun fromCode(code: String?): AppLanguage =
        all.find { it.code == code } ?: default
}
