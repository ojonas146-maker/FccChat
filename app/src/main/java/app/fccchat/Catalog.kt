package app.fccchat

/** Provedores OpenAI-compatíveis (URLs base e modelos de exemplo vindos do catálogo do FCC). */
object Catalog {
    private fun p(id: String, name: String, base: String, keyUrl: String, model: String) =
        ProviderEntry(id = id, name = name, baseUrl = base, keyUrl = keyUrl, model = model)

    val all: List<ProviderEntry> = listOf(
        p("nvidia_nim", "NVIDIA NIM", "https://integrate.api.nvidia.com/v1", "https://build.nvidia.com/settings/api-keys", "nvidia/nemotron-3-ultra-550b-a55b"),
        p("open_router", "OpenRouter", "https://openrouter.ai/api/v1", "https://openrouter.ai/keys", "openrouter/free"),
        p("groq", "Groq", "https://api.groq.com/openai/v1", "https://console.groq.com/keys", "llama-3.3-70b-versatile"),
        p("gemini", "Google Gemini", "https://generativelanguage.googleapis.com/v1beta/openai", "https://aistudio.google.com/apikey", "gemini-3.1-flash-lite"),
        p("cerebras", "Cerebras", "https://api.cerebras.ai/v1", "https://cloud.cerebras.ai", "gpt-oss-120b"),
        p("sambanova", "SambaNova", "https://api.sambanova.ai/v1", "https://cloud.sambanova.ai/apis", "Meta-Llama-3.3-70B-Instruct"),
        p("mistral", "Mistral", "https://api.mistral.ai/v1", "https://console.mistral.ai/", "devstral-small-latest"),
        p("kilo", "Kilo.ai", "https://api.kilo.ai/api/gateway", "https://kilo.ai", "kilo-auto/free"),
        p("zenmux", "ZenMux", "https://zenmux.ai/api/v1", "https://zenmux.ai/platform/pay-as-you-go", "deepseek/deepseek-v4-flash-free"),
        p("tokenrouter", "TokenRouter", "https://api.tokenrouter.com/v1", "https://www.tokenrouter.com/", "moonshotai/kimi-k3-free"),
        p("nararoute", "NaraRoute", "https://router.bynara.id/v1", "https://router.bynara.id/", "kimi-k3-free"),
        p("orcarouter", "OrcaRouter", "https://api.orcarouter.ai/v1", "https://www.orcarouter.ai/", "deepseek/deepseek-v4-flash-free"),
        p("llm7", "LLM7.io", "https://api.llm7.io/v1", "https://dash.llm7.io/", "default"),
        p("huggingface", "Hugging Face", "https://router.huggingface.co/v1", "https://huggingface.co/settings/tokens", "Qwen/Qwen3-Coder-480B-A35B-Instruct:fastest"),
        p("together", "Together AI", "https://api.together.ai/v1", "https://api.together.ai/settings/api-keys", "zai-org/GLM-5.2"),
        p("deepinfra", "DeepInfra", "https://api.deepinfra.com/v1/openai", "https://deepinfra.com/dash/api_keys", "deepseek-ai/DeepSeek-V4-Flash"),
        p("deepseek", "DeepSeek", "https://api.deepseek.com", "https://platform.deepseek.com/api_keys", "deepseek-chat"),
        p("xai", "xAI (Grok)", "https://api.x.ai/v1", "https://console.x.ai/team/default/api-keys", "grok-4.5"),
        p("fireworks", "Fireworks AI", "https://api.fireworks.ai/inference/v1", "https://fireworks.ai/account/api-keys", "accounts/fireworks/models/llama-v3p3-70b-instruct"),
        p("novita", "Novita AI", "https://api.novita.ai/openai/v1", "https://novita.ai/settings/key-management", "deepseek/deepseek-v4-flash-0731"),
        p("siliconflow", "SiliconFlow", "https://api.siliconflow.com/v1", "https://cloud.siliconflow.com/account/ak", "Qwen/Qwen3-32B"),
        p("nebius", "Nebius", "https://api.tokenfactory.nebius.com/v1", "https://tokenfactory.nebius.com/project/api-keys", "Qwen/Qwen3-30B-A3B"),
        p("scaleway", "Scaleway", "https://api.scaleway.ai/v1", "https://console.scaleway.com/iam/api-keys", "deepseek/deepseek-v4-flash"),
        p("ollama_cloud", "Ollama Cloud", "https://ollama.com/v1", "https://ollama.com/settings/keys", "qwen3-coder:480b"),
    )
}
