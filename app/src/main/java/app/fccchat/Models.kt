package app.fccchat

import kotlinx.serialization.Serializable

@Serializable
data class Msg(
    val role: String,
    val content: String,
    val reasoning: String = "",
    val via: String = "",
)

@Serializable
data class Conversation(
    val id: String,
    val title: String,
    val messages: List<Msg> = emptyList(),
    val updated: Long = 0L,
)

@Serializable
data class ProviderEntry(
    val id: String,
    val name: String,
    val baseUrl: String,
    val keyUrl: String = "",
    val keys: List<String> = emptyList(),
    val model: String = "",
    val enabled: Boolean = true,
    val custom: Boolean = false,
)
