package io.legado.app.domain.agent

import com.google.gson.JsonObject
import io.legado.app.domain.model.AiToolCall
import io.legado.app.utils.GSON
import java.util.UUID

data class ExtractedToolCall(
    val toolCall: AiToolCall,
    val rawBlock: String,
)

object EmbeddedToolCallParser {

    private val TAG_REGEX = Regex("""<tool_call>\s*(\{[\s\S]*?\})\s*</tool_call>""", RegexOption.IGNORE_CASE)
    private val FENCE_REGEX = Regex("""```tool_call\s*(\{[\s\S]*?\})\s*```""", RegexOption.IGNORE_CASE)

    /**
     * Extracts text-based tool calls formatted by LLMs using `<tool_call>...</tool_call>`
     * or ````tool_call ... ```` blocks.
     */
    fun extract(text: String): List<ExtractedToolCall> {
        if (text.isBlank()) return emptyList()

        val results = mutableListOf<ExtractedToolCall>()

        // 1. Check for <tool_call>...</tool_call> XML tags (DeepSeek, Qwen, ChatML, Hermes format)
        TAG_REGEX.findAll(text).forEach { match ->
            val jsonStr = match.groupValues[1].trim()
            parseToolCallJson(jsonStr, match.value)?.let { results.add(it) }
        }
        if (results.isNotEmpty()) return results

        // 2. Check for ```tool_call...``` markdown fenced blocks
        FENCE_REGEX.findAll(text).forEach { match ->
            val jsonStr = match.groupValues[1].trim()
            parseToolCallJson(jsonStr, match.value)?.let { results.add(it) }
        }
        return results
    }

    private fun parseToolCallJson(jsonStr: String, rawBlock: String): ExtractedToolCall? {
        return runCatching {
            val obj = GSON.fromJson(jsonStr, JsonObject::class.java) ?: return null
            val name = obj.get("name")?.stringOrNull()
                ?: obj.get("tool")?.stringOrNull()
                ?: obj.get("function")?.stringOrNull()
                ?: return null

            val argsElem = obj.get("arguments")
                ?: obj.get("parameters")
                ?: obj.get("input")
                ?: obj.get("args")

            val argsStr = when {
                argsElem == null || argsElem.isJsonNull -> "{}"
                argsElem.isJsonObject -> argsElem.toString()
                argsElem.isJsonPrimitive -> argsElem.asString
                else -> argsElem.toString()
            }

            val id = "call_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            ExtractedToolCall(
                toolCall = AiToolCall(
                    id = id,
                    name = name.trim(),
                    arguments = argsStr,
                ).withCanonicalToolName(),
                rawBlock = rawBlock,
            )
        }.getOrNull()
    }

    private fun com.google.gson.JsonElement?.stringOrNull(): String? {
        return if (this != null && !this.isJsonNull && this.isJsonPrimitive) {
            runCatching { asString }.getOrNull()?.takeIf { it != "null" }
        } else null
    }
}
