package io.legado.app.domain.model

data class AiChatHistoryItem(
    val role: String,
    val content: String,
    val parts: List<AiMessagePart> = emptyList(),
)
