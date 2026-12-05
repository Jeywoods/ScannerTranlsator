package com.example.scannertranslator.domain.model

data class Language(
    val code: String,
    val displayName: String
) {
    val isAuto: Boolean get() = code == AUTO_CODE

    companion object {
        const val AUTO_CODE = "auto"
    }
}

object Languages {

    val AUTO = Language(Language.AUTO_CODE, "Авто")
    val RUSSIAN = Language("ru", "Русский")
    val ENGLISH = Language("en", "English")
    val GERMAN = Language("de", "Deutsch")
    val SPANISH = Language("es", "Español")
    val FRENCH = Language("fr", "Français")
    val ITALIAN = Language("it", "Italiano")

    /** Источники ограничены латиницей: ML Kit OCR не поддерживает кириллицу. */
    val sourceOptions: List<Language> = listOf(AUTO, ENGLISH, GERMAN, SPANISH, FRENCH, ITALIAN)

    val targetOptions: List<Language> = listOf(RUSSIAN, ENGLISH)

    fun fromCode(code: String?): Language? {
        val normalized = code
            ?.lowercase()
            ?.substringBefore('-')
            ?.takeIf { it.isNotBlank() }
            ?: return null
        return (sourceOptions + targetOptions).firstOrNull {
            it.code == normalized && !it.isAuto
        }
    }
}
