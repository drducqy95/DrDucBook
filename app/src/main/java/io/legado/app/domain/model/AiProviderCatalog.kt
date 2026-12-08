package io.legado.app.domain.model

import androidx.annotation.Keep

object AiProviderCategory {
    const val API_KEY = "apikey"
    const val FREE = "free"
    const val FREE_TIER = "free_tier"
    const val SUBSCRIPTION_KEY = "subscription_key"
    const val LOCAL = "local"
    const val WEB = "web"
}

@Keep
data class AiCatalogModel(
    val id: String,
    val name: String,
    val contextWindow: Int = 0,
    val maxOutputTokens: Int = 0,
)

@Keep
data class AiProviderCatalogEntry(
    val id: String,
    val name: String,
    val category: String,
    val protocol: String = AiProtocol.OPENAI_CHAT_COMPLETIONS,
    val baseUrl: String,
    val modelsUrl: String? = null,
    val authType: String = AiProviderAuthType.BEARER,
    val headers: Map<String, String> = emptyMap(),
    val customHeaders: Map<String, String> = emptyMap(),
    val chatPath: String = "/chat/completions",
    val responsesPath: String = "/responses",
    val messagesPath: String = "/v1/messages",
    val modelsPath: String? = null,
    val serviceKinds: Set<String> = setOf(AiServiceKind.LLM),
    val models: List<AiCatalogModel> = emptyList(),
    val notice: String = "",
)

/** Text providers that have a protocol adapter usable by chat and translation today. */
object AiProviderCatalog {
    private val curatedEntries: List<AiProviderCatalogEntry> = listOf(
        AiProviderCatalogEntry(
            id = "opencode_free",
            name = "OpenCode Free",
            category = AiProviderCategory.FREE,
            baseUrl = "https://opencode.ai/zen/v1",
            modelsUrl = "https://opencode.ai/zen/v1/models",
            authType = AiProviderAuthType.NONE,
            models = listOf(
                AiCatalogModel("deepseek-v4-flash-free", "DeepSeek V4 Flash Free", 128_000, 8_192),
                AiCatalogModel("nemotron-3.5-lightning-free", "Nemotron 3.5 Lightning Free", 128_000, 8_192),
                AiCatalogModel("mimo-v2.6-flash-free", "MiMo V2.6 Flash Free", 128_000, 8_192),
                AiCatalogModel("space-bunny-free", "Space Bunny Free", 128_000, 8_192),
                AiCatalogModel("longcat-2.5-preview-free", "LongCat 2.5 Preview Free", 128_000, 8_192),
                AiCatalogModel("big-pickle", "Big Pickle", 200_000, 32_000),
                AiCatalogModel("hy3-free", "Hunyuan 3 Free", 64_000, 4_096),
                AiCatalogModel("x-preview-f-free", "X Preview F Free", 128_000, 8_192),
                AiCatalogModel("laguna-s-2.1-free", "Laguna S 2.1 Free", 128_000, 4_096),
                AiCatalogModel("nemotron-3-ultra-free", "Nemotron 3 Ultra Free", 128_000, 8_192),
                AiCatalogModel("muse-spark-1.2-contributor-free", "Muse Spark 1.2 Free", 64_000, 4_096),
            ),
            notice = "OpenCode Free Zen (Đã bị Cloudflare upstream chặn third-party, khuyến nghị sử dụng OpenCode Go hoặc API key cá nhân).",
        ),
        AiProviderCatalogEntry(
            id = "nvidia",
            name = "NVIDIA NIM API",
            category = AiProviderCategory.API_KEY,
            baseUrl = "https://integrate.api.nvidia.com/v1",
            modelsUrl = "https://integrate.api.nvidia.com/v1/models",
            authType = AiProviderAuthType.BEARER,
            chatPath = "/chat/completions",
            models = listOf(
                AiCatalogModel("meta/llama-3.3-70b-instruct", "Llama 3.3 70B Instruct", 128_000, 4_096),
                AiCatalogModel("nvidia/llama-3.1-nemotron-70b-instruct", "Llama 3.1 Nemotron 70B", 128_000, 4_096),
                AiCatalogModel("deepseek-ai/deepseek-r1", "DeepSeek R1", 64_000, 8_192),
                AiCatalogModel("qwen/qwen2.5-72b-instruct", "Qwen 2.5 72B Instruct", 32_000, 8_192),
                AiCatalogModel("mistralai/mixtral-8x22b-instruct-v0.1", "Mixtral 8x22B Instruct", 64_000, 4_096),
            ),
            notice = "Dùng API key NVIDIA (nvapi-...); hỗ trợ các model Llama 3.3, DeepSeek R1, Qwen 2.5 tối ưu hóa NIM.",
        ),
        AiProviderCatalogEntry(
            id = "xiaomi_mimo",
            name = "Xiaomi MiMo",
            category = AiProviderCategory.API_KEY,
            baseUrl = "https://api.xiaomimimo.com/v1",
            modelsUrl = "https://api.xiaomimimo.com/v1/models",
            models = listOf(
                AiCatalogModel("mimo-v2.5-pro", "MiMo V2.5 Pro", 1_000_000, 128_000),
                AiCatalogModel("mimo-v2.5", "MiMo V2.5", 1_000_000, 128_000),
            ),
            notice = "Nhận cả API key pay-as-you-go (sk-) và key do Xiaomi cấp.",
        ),
        AiProviderCatalogEntry(
            id = "xiaomi_mimo_token_plan_sgp",
            name = "Xiaomi MiMo Token Plan · Singapore",
            category = AiProviderCategory.SUBSCRIPTION_KEY,
            baseUrl = "https://token-plan-sgp.xiaomimimo.com/v1",
            modelsUrl = "https://token-plan-sgp.xiaomimimo.com/v1/models",
            models = listOf(
                AiCatalogModel("mimo-v2.5-pro", "MiMo V2.5 Pro", 1_000_000, 128_000),
                AiCatalogModel("mimo-v2.5", "MiMo V2.5", 1_000_000, 128_000),
            ),
            notice = "Dùng key Token Plan dạng tp-; endpoint phải đúng vùng đăng ký.",
        ),
        AiProviderCatalogEntry(
            id = "opencode_go",
            name = "OpenCode Go",
            category = AiProviderCategory.SUBSCRIPTION_KEY,
            baseUrl = "https://opencode.ai/zen/go/v1",
            modelsUrl = "https://opencode.ai/zen/go/v1/models",
            models = listOf(
                AiCatalogModel("glm-5.2", "GLM 5.2"),
                AiCatalogModel("kimi-k2.7-code", "Kimi K2.7 Code"),
                AiCatalogModel("deepseek-v4-pro", "DeepSeek V4 Pro"),
                AiCatalogModel("minimax-m3", "MiniMax M3"),
            ),
            notice = "Dùng API key của gói OpenCode Go.",
        ),
        AiProviderCatalogEntry(
            id = "openrouter",
            name = "OpenRouter",
            category = AiProviderCategory.FREE_TIER,
            baseUrl = "https://openrouter.ai/api/v1",
            modelsUrl = "https://openrouter.ai/api/v1/models",
            headers = mapOf(
                "HTTP-Referer" to "https://legado.local",
                "X-Title" to "Legado AI Router",
            ),
            models = listOf(
                AiCatalogModel("openrouter/free", "OpenRouter Free Router"),
            ),
            notice = "Hỗ trợ model :free; cần API key OpenRouter.",
        ),
        AiProviderCatalogEntry(
            id = "groq",
            name = "Groq",
            category = AiProviderCategory.FREE_TIER,
            baseUrl = "https://api.groq.com/openai/v1",
            modelsUrl = "https://api.groq.com/openai/v1/models",
            models = listOf(
                AiCatalogModel("llama-3.3-70b-versatile", "Llama 3.3 70B"),
                AiCatalogModel("qwen/qwen3-32b", "Qwen3 32B"),
                AiCatalogModel("openai/gpt-oss-120b", "GPT-OSS 120B"),
            ),
            notice = "Free tier có giới hạn tốc độ; cần API key Groq.",
        ),
        AiProviderCatalogEntry(
            id = "deepseek",
            name = "DeepSeek",
            category = AiProviderCategory.API_KEY,
            baseUrl = "https://api.deepseek.com",
            modelsUrl = "https://api.deepseek.com/models",
            models = listOf(
                AiCatalogModel("deepseek-v4-pro", "DeepSeek V4 Pro"),
                AiCatalogModel("deepseek-v4-flash", "DeepSeek V4 Flash"),
                AiCatalogModel("deepseek-chat", "DeepSeek Chat"),
                AiCatalogModel("deepseek-reasoner", "DeepSeek Reasoner"),
            ),
        ),
        AiProviderCatalogEntry(
            id = "openai",
            name = "OpenAI API",
            category = AiProviderCategory.API_KEY,
            protocol = AiProtocol.OPENAI_RESPONSES,
            baseUrl = "https://api.openai.com/v1",
            modelsUrl = "https://api.openai.com/v1/models",
            models = listOf(
                AiCatalogModel("gpt-5.4-mini", "GPT 5.4 Mini", 400_000, 128_000),
                AiCatalogModel("gpt-5.4", "GPT 5.4", 400_000, 128_000),
            ),
        ),
        AiProviderCatalogEntry(
            id = "anthropic",
            name = "Anthropic API",
            category = AiProviderCategory.API_KEY,
            protocol = AiProtocol.ANTHROPIC_MESSAGES,
            baseUrl = "https://api.anthropic.com",
            modelsUrl = "https://api.anthropic.com/v1/models",
            authType = AiProviderAuthType.HEADER,
            customHeaders = mapOf("x-api-key" to "{apiKey}"),
            models = listOf(
                AiCatalogModel("claude-sonnet-4-6", "Claude Sonnet 4.6", 200_000, 64_000),
                AiCatalogModel("claude-opus-4-6", "Claude Opus 4.6", 200_000, 64_000),
            ),
        ),
        AiProviderCatalogEntry(
            id = "gemini",
            name = "Google Gemini API",
            category = AiProviderCategory.FREE_TIER,
            protocol = AiProtocol.GEMINI_GENERATE_CONTENT,
            baseUrl = "https://generativelanguage.googleapis.com/v1beta",
            modelsUrl = "https://generativelanguage.googleapis.com/v1beta/models?pageSize=1000",
            models = listOf(
                // Free Tier (Flash / Flash-Lite / Transcribe / TTS)
                AiCatalogModel("gemini-3.5-transcribe", "Gemini 3.5 Transcribe (STT Phụ Đề Video)", 98_304, 32_768),
                AiCatalogModel("gemini-3.8-flash", "Gemini 3.8 Flash (Free / Paid)", 1_000_000, 64_000),
                AiCatalogModel("gemini-3.5-flash", "Gemini 3.5 Flash (Free Khuyên dùng)", 1_000_000, 64_000),
                AiCatalogModel("gemini-3.6-flash", "Gemini 3.6 Flash (Free / Paid)", 1_000_000, 64_000),
                AiCatalogModel("gemini-3.1-flash-lite", "Gemini 3.1 Flash Lite (Free / Paid)", 1_000_000, 64_000),
                AiCatalogModel("gemini-3.8-flash-lite", "Gemini 3.8 Flash Lite (Free / Paid)", 1_000_000, 64_000),
                AiCatalogModel("gemini-3.7-flash", "Gemini 3.7 Flash (Free / Paid)", 1_000_000, 64_000),
                AiCatalogModel("gemini-3.7-flash-lite", "Gemini 3.7 Flash Lite (Free / Paid)", 1_000_000, 64_000),
                AiCatalogModel("gemini-3.5-flash-lite", "Gemini 3.5 Flash Lite (Free / Paid)", 1_000_000, 64_000),
                AiCatalogModel("gemini-3.8-flash-tts", "Gemini 3.8 Flash TTS (Giọng Đọc AI)", 8_192, 16_384),
                AiCatalogModel("gemini-3.8-flash-lite-tts", "Gemini 3.8 Flash Lite TTS (Giọng Đọc AI Nhanh)", 8_192, 16_384),
                // Paid Tier (Dòng Pro yêu cầu Billing)
                AiCatalogModel("gemini-3.8-pro", "Gemini 3.8 Pro (Yêu cầu Billing)", 1_000_000, 64_000),
                AiCatalogModel("gemini-3.7-pro", "Gemini 3.7 Pro (Yêu cầu Billing)", 1_000_000, 64_000),
                AiCatalogModel("gemini-3.1-pro-preview", "Gemini 3.1 Pro (Yêu cầu Billing)", 1_000_000, 64_000),
            ),
            notice = "Free Tier: Chỉ dùng được dòng Flash / Flash-Lite (khuyên dùng 3.5 Flash để ổn định nhất). Dòng Pro yêu cầu tài khoản đã kích hoạt Billing.",
        ),
        AiProviderCatalogEntry(
            id = "gemini_web",
            name = "Gemini Web (Miễn phí / Cookie)",
            category = AiProviderCategory.WEB,
            protocol = AiProtocol.GEMINI_WEB,
            baseUrl = "https://gemini.google.com",
            authType = AiProviderAuthType.NONE,
            models = listOf(
                AiCatalogModel("gemini-web-3.5-flash-lite", "3.5 Flash-Lite (Câu trả lời nhanh nhất · Free)", 1_000_000, 16_384),
                AiCatalogModel("gemini-web-3.8-flash", "3.8 Flash (Trợ giúp toàn diện)", 1_000_000, 32_768),
                AiCatalogModel("gemini-web-3.1-pro", "3.1 Pro (Suy luận nâng cao)", 1_000_000, 64_000),
                AiCatalogModel("gemini-web-4-argon", "4 Argon (Nhiệm vụ phức tạp · Tư duy: Tự động)", 1_000_000, 64_000),
                AiCatalogModel("gemini-web-4-argon-low", "4 Argon (Cấp độ tư duy: Thấp)", 1_000_000, 64_000),
                AiCatalogModel("gemini-web-4-argon-medium", "4 Argon (Cấp độ tư duy: Trung bình)", 1_000_000, 64_000),
                AiCatalogModel("gemini-web-4-argon-high", "4 Argon (Cấp độ tư duy: Cao)", 1_000_000, 64_000),
            ),
            notice = "Yêu cầu Cookie từ tài khoản Google đã đăng nhập (Google không cấp token SNlM0e và từ chối prompt dịch thuật ở chế độ khách vãng lai). Dán Cookie dạng JSON {cookie, snlm0e, bl} hoặc chuỗi Cookie.",
        ),
        AiProviderCatalogEntry(
            id = "chatgpt_web",
            name = "ChatGPT Web (Cookie / Token)",
            category = AiProviderCategory.WEB,
            protocol = AiProtocol.CHATGPT_WEB,
            baseUrl = "https://chatgpt.com",
            authType = AiProviderAuthType.BEARER,
            chatPath = "/backend-api/conversation",
            models = listOf(
                AiCatalogModel("gpt-4o", "GPT-4o (Web)", 128_000, 4_096),
                AiCatalogModel("gpt-4o-mini", "GPT-4o mini (Web)", 128_000, 4_096),
                AiCatalogModel("o1-preview", "o1 Preview (Web)", 128_000, 4_096),
                AiCatalogModel("o1-mini", "o1 Mini (Web)", 128_000, 4_096),
                AiCatalogModel("auto", "Auto (Web)", 128_000, 4_096),
            ),
            notice = "Sử dụng Access Token hoặc Cookie phiên ChatGPT Web (chatgpt.com/backend-api/conversation).",
        ),

        AiProviderCatalogEntry(
            id = "deepseek_web",
            name = "DeepSeek Web (chat.deepseek.com)",
            category = AiProviderCategory.WEB,
            protocol = AiProtocol.DEEPSEEK_WEB,
            baseUrl = "https://chat.deepseek.com",
            authType = AiProviderAuthType.BEARER,
            chatPath = "/api/v0/chat/completion",
            models = listOf(
                AiCatalogModel("deepseek-chat", "DeepSeek V3 Web (Trò chuyện & Dịch thuật)", 65_536, 8_192),
                AiCatalogModel("deepseek-reasoner", "DeepSeek R1 Web (Tư duy sâu & Bóc tách CoT)", 65_536, 8_192),
            ),
            notice = "DeepSeek V3/R1 Web với bộ lọc CoT tách biệt <think> khỏi bản dịch. Dán User Token hoặc Bearer Token.",
        ),
        AiProviderCatalogEntry(
            id = "commandcode",
            name = "Command Code",
            category = AiProviderCategory.API_KEY,
            protocol = AiProtocol.COMMAND_CODE,
            baseUrl = "https://api.commandcode.ai/alpha/generate",
            authType = AiProviderAuthType.BEARER,
            customHeaders = mapOf(
                "x-command-code-version" to "0.25.7",
                "x-cli-environment" to "cli",
                "User-Agent" to "command-code-cli/0.25.7",
            ),
            models = listOf(
                AiCatalogModel("deepseek/deepseek-v4-pro", "DeepSeek V4 Pro", 128_000, 16_384),
                AiCatalogModel("deepseek/deepseek-chat", "DeepSeek Chat", 64_000, 8_192),
                AiCatalogModel("deepseek/deepseek-reasoner", "DeepSeek Reasoner", 64_000, 8_192),
                AiCatalogModel("anthropic/claude-3-7-sonnet", "Claude 3.7 Sonnet", 200_000, 16_384),
                AiCatalogModel("anthropic/claude-3-5-sonnet", "Claude 3.5 Sonnet", 200_000, 8_192),
                AiCatalogModel("openai/gpt-4o", "GPT-4o", 128_000, 4_096),
                AiCatalogModel("google/gemini-2.0-flash", "Gemini 2.0 Flash", 1_000_000, 8_192),
            ),
            notice = "Command Code API (AI SDK v5 NDJSON). Hỗ trợ DeepSeek V4 Pro, Claude 3.7 Sonnet, GPT-4o.",
        ),
    )

    private val curatedUpstreamIds = setOf(
        "opencode",
        "nvidia",
        "mmf",
        "xiaomi-mimo",
        "xiaomi-tokenplan",
        "opencode-go",
        "openrouter",
        "groq",
        "deepseek",
        "openai",
        "anthropic",
        "gemini",
        "commandcode",
    )

    private val compatibleRegistryEntries: List<AiProviderCatalogEntry> =
        AiProviderRegistry.textProviders.asSequence()
            .filterNot { it.hidden || it.id in curatedUpstreamIds }
            .filter { it.noAuth || AiRegistryAuthType.API_KEY in it.authModes }
            .mapNotNull(::toTextCatalogEntry)
            .toList()

    val entries: List<AiProviderCatalogEntry> =
        (curatedEntries + compatibleRegistryEntries).distinctBy(AiProviderCatalogEntry::id)

    fun byId(id: String): AiProviderCatalogEntry? = entries.firstOrNull { it.id == id }

    val autoInstallIds: Set<String> = setOf(
        "gemini_web",
        "chatgpt_web",
        "deepseek_web",
    )
}

private fun toTextCatalogEntry(registry: AiProviderRegistryEntry): AiProviderCatalogEntry? {
    val endpoint = registry.endpoints.firstOrNull { it.kind == AiServiceKind.LLM } ?: return null
    val endpointParts = endpoint.toProtocolEndpoint() ?: return null
    val category = when {
        registry.noAuth -> AiProviderCategory.FREE
        registry.hasFree -> AiProviderCategory.FREE_TIER
        registry.category == "freeTier" -> AiProviderCategory.FREE_TIER
        else -> AiProviderCategory.API_KEY
    }
    val authType = when {
        registry.noAuth -> AiProviderAuthType.NONE
        endpointParts.protocol == AiProtocol.ANTHROPIC_MESSAGES -> AiProviderAuthType.HEADER
        else -> AiProviderAuthType.BEARER
    }
    val customHeaders = when {
        !registry.noAuth && endpointParts.protocol == AiProtocol.ANTHROPIC_MESSAGES ->
            mapOf("x-api-key" to "{apiKey}")
        registry.id == "commandcode" -> mapOf(
            // Command Code expects these CLI identity headers in addition to Bearer auth.
            "x-command-code-version" to "0.25.7",
            "x-cli-environment" to "cli",
        )
        else -> emptyMap()
    }
    return AiProviderCatalogEntry(
        id = registry.id.replace('-', '_'),
        name = registry.name,
        category = category,
        protocol = endpointParts.protocol,
        baseUrl = endpointParts.baseUrl,
        modelsUrl = registry.modelsUrl,
        authType = authType,
        customHeaders = customHeaders,
        chatPath = endpointParts.path.takeIf {
            endpointParts.protocol == AiProtocol.OPENAI_CHAT_COMPLETIONS
        } ?: "/chat/completions",
        responsesPath = endpointParts.path.takeIf {
            endpointParts.protocol == AiProtocol.OPENAI_RESPONSES
        } ?: "/responses",
        messagesPath = endpointParts.path.takeIf {
            endpointParts.protocol == AiProtocol.ANTHROPIC_MESSAGES
        } ?: "/v1/messages",
        serviceKinds = registry.serviceKinds,
        models = registry.models
            .filter { it.kind == AiServiceKind.LLM }
            .map { AiCatalogModel(it.id, it.name) },
        notice = "Đồng bộ từ 9router: ${registry.category}; ${registry.authModes.joinToString()}.",
    )
}

private data class ProtocolEndpoint(
    val protocol: String,
    val baseUrl: String,
    val path: String,
)

private fun AiRegistryEndpoint.toProtocolEndpoint(): ProtocolEndpoint? {
    val normalizedUrl = url.trimEnd('/')
    val candidates = when {
        format == "commandcode" -> listOf("") to AiProtocol.COMMAND_CODE
        format == "claude" -> listOf("/v1/messages", "/messages") to AiProtocol.ANTHROPIC_MESSAGES
        format == "gemini" -> listOf("/v1beta/models", "/models") to AiProtocol.GEMINI_GENERATE_CONTENT
        normalizedUrl.endsWith("/responses") -> listOf("/responses") to AiProtocol.OPENAI_RESPONSES
        normalizedUrl.endsWith("/chat/completions") ->
            listOf("/chat/completions") to AiProtocol.OPENAI_CHAT_COMPLETIONS
        normalizedUrl.endsWith("/v1/messages") ->
            listOf("/v1/messages") to AiProtocol.ANTHROPIC_MESSAGES
        else -> return null
    }
    val path = candidates.first.firstOrNull { it.isEmpty() || normalizedUrl.endsWith(it) } ?: return null
    return ProtocolEndpoint(
        protocol = candidates.second,
        baseUrl = normalizedUrl.removeSuffix(path),
        path = path,
    )
}
