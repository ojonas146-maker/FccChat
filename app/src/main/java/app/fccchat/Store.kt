package app.fccchat

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

class Store(ctx: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    // Chaves de API ficam em SharedPreferences criptografado (Android Keystore).
    private val prefs: SharedPreferences = try {
        val mk = MasterKey.Builder(ctx).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        EncryptedSharedPreferences.create(
            ctx, "secure_prefs", mk,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    } catch (e: Exception) {
        ctx.getSharedPreferences("plain_prefs", Context.MODE_PRIVATE)
    }

    private val dir = File(ctx.filesDir, "conv").apply { mkdirs() }
    private val provSer = ListSerializer(ProviderEntry.serializer())

    fun loadProviders(): List<ProviderEntry> {
        val saved = prefs.getString("providers", null)
            ?.let { runCatching { json.decodeFromString(provSer, it) }.getOrNull() }
            ?: emptyList()
        val ids = saved.map { it.id }.toSet()
        return saved + Catalog.all.filter { it.id !in ids }
    }

    fun saveProviders(list: List<ProviderEntry>) {
        prefs.edit().putString("providers", json.encodeToString(provSer, list)).apply()
    }

    fun route(): String = prefs.getString("route", "auto") ?: "auto"

    fun setRoute(v: String) {
        prefs.edit().putString("route", v).apply()
    }

    fun listConversations(): List<Conversation> =
        (dir.listFiles() ?: emptyArray())
            .mapNotNull { f ->
                runCatching { json.decodeFromString(Conversation.serializer(), f.readText()) }.getOrNull()
            }
            .sortedByDescending { it.updated }

    fun saveConversation(c: Conversation) {
        File(dir, "${c.id}.json").writeText(json.encodeToString(Conversation.serializer(), c))
    }

    fun deleteConversation(id: String) {
        File(dir, "$id.json").delete()
    }
}
