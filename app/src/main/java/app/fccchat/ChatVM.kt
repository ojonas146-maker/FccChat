package app.fccchat

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.UUID

class ChatVM(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)
    private val client = ChatClient()

    var providers by mutableStateOf(store.loadProviders())
        private set
    var route by mutableStateOf(store.route())
        private set
    var conversations by mutableStateOf(store.listConversations())
        private set
    var current by mutableStateOf(blank())
        private set
    var liveText by mutableStateOf("")
        private set
    var liveReasoning by mutableStateOf("")
        private set
    var status by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set

    private var viaLive = ""
    private var job: Job? = null

    private fun blank() = Conversation(UUID.randomUUID().toString(), "Nova conversa")

    private fun refresh() {
        conversations = store.listConversations()
    }

    private fun persist(c: Conversation) {
        store.saveConversation(c)
        refresh()
    }

    fun newChat() {
        if (busy) return
        current = blank()
        status = ""
    }

    fun open(id: String) {
        if (busy) return
        conversations.firstOrNull { it.id == id }?.let {
            current = it
            status = ""
        }
    }

    fun delete(id: String) {
        if (busy && id == current.id) return
        store.deleteConversation(id)
        if (id == current.id) current = blank()
        refresh()
    }

    fun selectRoute(v: String) {
        route = v
        store.setRoute(v)
    }

    fun edit(id: String, f: (ProviderEntry) -> ProviderEntry) {
        providers = providers.map { if (it.id == id) f(it) else it }
        store.saveProviders(providers)
    }

    fun move(id: String, d: Int) {
        val i = providers.indexOfFirst { it.id == id }
        val j = i + d
        if (i < 0 || j !in providers.indices) return
        val m = providers.toMutableList()
        val t = m[i]
        m[i] = m[j]
        m[j] = t
        providers = m
        store.saveProviders(m)
    }

    fun addCustom(name: String, url: String) {
        val id = "custom_" + UUID.randomUUID().toString().take(8)
        providers = providers + ProviderEntry(id = id, name = name.trim(), baseUrl = url.trim(), custom = true)
        store.saveProviders(providers)
    }

    fun removeProvider(id: String) {
        val p = providers.firstOrNull { it.id == id } ?: return
        if (!p.custom) return
        providers = providers.filter { it.id != id }
        store.saveProviders(providers)
        if (route == id) selectRoute("auto")
    }

    suspend fun loadModels(p: ProviderEntry): Result<List<String>> {
        val k = p.keys.firstOrNull { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Cole uma chave primeiro."))
        return runCatching { client.listModels(p, k.trim()) }
    }

    private fun candidates(): List<ProviderEntry> {
        val usable = providers.filter { it.enabled && it.model.isNotBlank() && it.keys.any { k -> k.isNotBlank() } }
        return if (route == "auto") usable else usable.filter { it.id == route }
    }

    /** Retorna true se a mensagem foi aceita (e o campo de texto pode ser limpo). */
    fun send(text: String): Boolean {
        val t = text.trim()
        if (busy || t.isEmpty()) return false
        val cands = candidates()
        if (cands.isEmpty()) {
            status = "Nenhum provedor pronto: adicione uma chave e um modelo em Provedores."
            return false
        }
        val conv = current.copy(
            title = if (current.messages.isEmpty()) t.take(40) else current.title,
            messages = current.messages + Msg("user", t),
            updated = System.currentTimeMillis(),
        )
        current = conv
        persist(conv)
        busy = true
        liveText = ""
        liveReasoning = ""
        viaLive = ""
        status = ""

        val listener = object : ChatClient.Listener {
            override fun onAttempt(label: String) {
                viaLive = label
                status = "Tentando $label…"
            }

            override fun onSkip(msg: String) {
                status = msg
            }

            override fun onText(t: String) {
                if (status.isNotEmpty()) status = ""
                liveText += t
            }

            override fun onReasoning(t: String) {
                liveReasoning += t
            }
        }

        job = viewModelScope.launch {
            var err: String? = null
            try {
                client.chat(conv.messages, cands, listener)
            } catch (e: CancellationException) {
                // usuário tocou em Parar
            } catch (e: Exception) {
                err = e.message ?: e.toString()
            }
            val text2 = liveText
            val reason = liveReasoning
            val done = if (text2.isNotBlank() || reason.isNotBlank()) {
                conv.copy(
                    messages = conv.messages + Msg("assistant", text2, reason, viaLive),
                    updated = System.currentTimeMillis(),
                )
            } else conv
            current = done
            persist(done)
            liveText = ""
            liveReasoning = ""
            busy = false
            status = err ?: ""
        }
        return true
    }

    fun stop() {
        job?.cancel()
    }
}
