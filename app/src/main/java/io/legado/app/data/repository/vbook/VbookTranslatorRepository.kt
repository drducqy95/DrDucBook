package io.legado.app.data.repository.vbook

import android.content.Context
import io.legado.app.domain.gateway.InstalledVbookTranslatorInfo
import io.legado.app.domain.gateway.VbookTranslatorGateway
import io.legado.app.help.vbook.VbookTranslatorEngine

class VbookTranslatorRepository(
    private val context: Context,
) : VbookTranslatorGateway {

    override fun listInstalled(): List<InstalledVbookTranslatorInfo> {
        return VbookTranslatorEngine.listInstalled(context).map { plugin ->
            InstalledVbookTranslatorInfo(
                pluginId = plugin.pluginId,
                name = plugin.name,
                author = plugin.author,
                version = plugin.version,
                source = plugin.source,
                description = plugin.description,
                scriptName = plugin.scriptName,
            )
        }
    }

    override suspend fun translate(
        pluginId: String,
        text: String,
        sourceLanguage: String,
        targetLanguage: String,
    ): Result<String> {
        return VbookTranslatorEngine.translateText(
            context = context,
            pluginId = pluginId,
            text = text,
            sourceLanguage = sourceLanguage,
            targetLanguage = targetLanguage,
        )
    }
}
