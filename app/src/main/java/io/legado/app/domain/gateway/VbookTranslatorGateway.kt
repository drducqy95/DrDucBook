package io.legado.app.domain.gateway

data class InstalledVbookTranslatorInfo(
    val pluginId: String,
    val name: String,
    val author: String,
    val version: Int,
    val source: String,
    val description: String,
    val scriptName: String,
)

interface VbookTranslatorGateway {
    fun listInstalled(): List<InstalledVbookTranslatorInfo>

    suspend fun translate(
        pluginId: String,
        text: String,
        sourceLanguage: String = "auto",
        targetLanguage: String = "vi",
    ): Result<String>
}
