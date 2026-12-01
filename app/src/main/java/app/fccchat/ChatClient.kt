package app.fccchat

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class ChatClient {
    interface Listener {
        fun onAttempt(label: String)
        fun onSkip(msg: String)
        fun onText(t: String)
        fun onReasoning(t: String)
    }

    class HttpFail(val code: Int, msg: String) : Exception(msg)

    private class State {
        var emitted = false
    }

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()
    private val json = Json { ignoreUnknownKeys = true }

    // "provedor|chave" -> instante até o qual a chave fica em pausa (limite/erro de autenticação)
    private val cooldown = ConcurrentHashMap<String, Long>()

    private fun JsonElement?.str(): String? =
        (this as? JsonPrimitive)?.takeIf { it.isString }?.content

    /**
     * Tenta cada provedor (na ordem) e cada chave. Se falhar ANTES de qualquer texto chegar,
     * passa para a próxima opção. Se falhar no meio da resposta, não troca (evita texto duplicado).
     */
    suspend fun chat(history: List<Msg>, candidates: List<ProviderEntry>, l: Listener) {
        withContext(Dispatchers.IO) {
            val errors = mutableListOf<String>()
            for (p in candidates) {
                val keys = p.keys.map { it.trim() }.filter { it.isNotEmpty() }
                val now = System.currentTimeMillis()
                val ready = keys.filter { (cooldown["${p.id}|$it"] ?: 0L) <= now }
                val paused = keys.filter { (cooldown["${p.id}|$it"] ?: 0L) > now }
                for (key in ready + paused) {
                    ensureActive()
                    l.onAttempt("${p.name} · ${p.model}")
                    val st = State()
                    try {
                        stream(p, key, history, l, st)
                        return@withContext
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        ensureActive()
                        if (st.emitted) throw e
                        val code = (e as? HttpFail)?.code
                        val msg = "${p.name}: ${(e.message ?: e.javaClass.simpleName).take(160)}"
                        errors += msg
                        l.onSkip("$msg — tentando outra opção…")
                        val until = System.currentTimeMillis()
                        when (code) {
                            429 -> cooldown["${p.id}|$key"] = until + 60_000L
                            401, 403 -> cooldown["${p.id}|$key"] = until + 600_000L
                            400, 404, 422 -> break
                            else -> {}
                        }
                    }
                }
            }
            throw IllegalStateException(errors.joinToString("\n").ifBlank { "Nenhum provedor disponível." })
        }
    }

    private suspend fun stream(p: ProviderEntry, key: String, history: List<Msg>, l: Listener, st: State) {
        val body = buildJsonObject {
            put("model", p.model)
            put("stream", true)
            putJsonArray("messages") {
                history.takeLast(40).forEach { m ->
                    addJsonObject {
                        put("role", m.role)
                        put("content", m.content)
                    }
                }
            }
        }.toString()

        val req = Request.Builder()
            .url(p.baseUrl.trimEnd('/') + "/chat/completions")
            .header("Authorization", "Bearer $key")
            .header("Accept", "text/event-stream")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        val call = http.newCall(req)
        val handle = currentCoroutineContext()[Job]?.invokeOnCompletion { call.cancel() }
        try {
            call.execute().use { resp ->
                if (!resp.isSuccessful) {
                    val t = resp.body?.string().orEmpty().take(300)
                    throw HttpFail(resp.code, "HTTP ${resp.code} $t")
                }
                val src = resp.body!!.source()
                while (true) {
                    val line = src.readUtf8Line() ?: break
                    if (!line.startsWith("data:")) continue
                    val data = line.removePrefix("data:").trim()
                    if (data == "[DONE]") break
                    if (data.isEmpty()) continue
                    val obj = runCatching { json.parseToJsonElement(data) as? JsonObject }.getOrNull() ?: continue
                    obj["error"]?.let { throw HttpFail(502, "erro do provedor: ${it.toString().take(300)}") }
                    val choice = (obj["choices"] as? JsonArray)?.firstOrNull() as? JsonObject ?: continue
                    val delta = choice["delta"] as? JsonObject ?: continue
                    val r = delta["reasoning_content"].str() ?: delta["reasoning"].str()
                    if (!r.isNullOrEmpty()) {
                        st.emitted = true
                        l.onReasoning(r)
                    }
                    val c = delta["content"].str()
                    if (!c.isNullOrEmpty()) {
                        st.emitted = true
                        l.onText(c)
                    }
                }
                if (!st.emitted) throw HttpFail(502, "resposta vazia")
            }
        } finally {
            handle?.dispose()
        }
    }

    suspend fun listModels(p: ProviderEntry, key: String): List<String> = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(p.baseUrl.trimEnd('/') + "/models")
            .header("Authorization", "Bearer $key")
            .build()
        http.newCall(req).execute().use { r ->
            val txt = r.body?.string().orEmpty()
            if (!r.isSuccessful) throw IllegalStateException("HTTP ${r.code} ${txt.take(200)}")
            val root = json.parseToJsonElement(txt)
            val arr: JsonArray = when (root) {
                is JsonArray -> root
                is JsonObject -> (root["data"] as? JsonArray) ?: (root["models"] as? JsonArray) ?: JsonArray(emptyList())
                else -> JsonArray(emptyList())
            }
            arr.mapNotNull { el ->
                val o = el as? JsonObject
                (o?.get("id").str() ?: o?.get("name").str())?.removePrefix("models/")
            }.distinct().sorted()
        }
    }
}
