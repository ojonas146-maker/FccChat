package app.fccchat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { Root() }
            }
        }
    }
}

@Composable
fun Root() {
    val vm: ChatVM = viewModel()
    var settings by rememberSaveable { mutableStateOf(false) }
    if (settings) {
        BackHandler { settings = false }
        SettingsScreen(vm) { settings = false }
    } else {
        ChatScreen(vm) { settings = true }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(vm: ChatVM, openSettings: () -> Unit) {
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    ModalNavigationDrawer(
        drawerState = drawer,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(Modifier.height(12.dp))
                NavigationDrawerItem(
                    label = { Text("Nova conversa") },
                    selected = false,
                    icon = { Icon(Icons.Default.Add, null) },
                    onClick = { vm.newChat(); scope.launch { drawer.close() } },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                NavigationDrawerItem(
                    label = { Text("Provedores e chaves") },
                    selected = false,
                    icon = { Icon(Icons.Default.Settings, null) },
                    onClick = { scope.launch { drawer.close() }; openSettings() },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                LazyColumn {
                    items(vm.conversations, key = { it.id }) { c ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NavigationDrawerItem(
                                label = { Text(c.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                selected = c.id == vm.current.id,
                                onClick = { vm.open(c.id); scope.launch { drawer.close() } },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 12.dp),
                            )
                            IconButton(onClick = { vm.delete(c.id) }) {
                                Icon(Icons.Default.Delete, "Apagar")
                            }
                        }
                    }
                }
            }
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(vm.current.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawer.open() } }) {
                            Icon(Icons.Default.Menu, "Menu")
                        }
                    },
                    actions = {
                        RouteMenu(vm)
                        IconButton(onClick = { vm.newChat() }) { Icon(Icons.Default.Add, "Nova conversa") }
                    },
                )
            },
        ) { pad -> Chat(vm, Modifier.padding(pad), openSettings) }
    }
}

@Composable
fun RouteMenu(vm: ChatVM) {
    var open by remember { mutableStateOf(false) }
    val usable = vm.providers.filter { it.keys.any { k -> k.isNotBlank() } }
    val label = if (vm.route == "auto") "Auto" else usable.firstOrNull { it.id == vm.route }?.name ?: "Auto"
    Box {
        TextButton(onClick = { open = true }) { Text(label) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("Automático (com fallback)") },
                onClick = { vm.selectRoute("auto"); open = false },
            )
            usable.forEach { p ->
                DropdownMenuItem(
                    text = { Text("${p.name} · ${p.model}") },
                    onClick = { vm.selectRoute(p.id); open = false },
                )
            }
        }
    }
}

@Composable
fun Chat(vm: ChatVM, modifier: Modifier, openSettings: () -> Unit) {
    val msgs = vm.current.messages
    val list = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    val extra = if (vm.busy) 1 else 0

    LaunchedEffect(msgs.size, vm.liveText.length, vm.liveReasoning.length, vm.busy) {
        val n = msgs.size + extra
        if (n > 0) list.scrollToItem(n - 1)
    }

    Column(modifier.fillMaxSize()) {
        if (msgs.isEmpty() && !vm.busy) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Chat com modelos gratuitos", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Cole suas chaves de API (NVIDIA NIM, OpenRouter, Groq, Gemini…) em Provedores. " +
                            "No modo Automático o app tenta uma chave/provedor após o outro.",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = openSettings) { Text("Configurar provedores") }
                }
            }
        } else {
            LazyColumn(
                state = list,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(msgs.size) { i -> Bubble(msgs[i]) }
                if (vm.busy) {
                    item {
                        Bubble(Msg("assistant", vm.liveText.ifEmpty { vm.status.ifEmpty { "…" } }, vm.liveReasoning, ""))
                    }
                }
            }
        }

        if (!vm.busy && vm.status.isNotBlank()) {
            Text(
                vm.status,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Mensagem") },
                maxLines = 6,
            )
            Spacer(Modifier.width(8.dp))
            if (vm.busy) {
                Button(onClick = { vm.stop() }) { Text("Parar") }
            } else {
                IconButton(
                    onClick = { if (vm.send(input)) input = "" },
                    enabled = input.isNotBlank(),
                ) { Icon(Icons.AutoMirrored.Filled.Send, "Enviar") }
            }
        }
    }
}

@Composable
fun Bubble(m: Msg) {
    val user = m.role == "user"
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (user) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            color = if (user) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.widthIn(max = 330.dp),
        ) {
            SelectionContainer {
                Column(Modifier.padding(12.dp)) {
                    if (m.reasoning.isNotBlank()) Reasoning(m.reasoning)
                    RichText(m.content)
                    if (m.via.isNotBlank()) {
                        Text(m.via, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }
}

@Composable
fun Reasoning(t: String) {
    var open by remember { mutableStateOf(false) }
    Text(
        if (open) "▾ Raciocínio" else "▸ Raciocínio",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clickable { open = !open }
            .padding(vertical = 4.dp),
    )
    if (open) {
        Text(t, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
fun RichText(text: String) {
    val parts = text.split("```")
    Column {
        parts.forEachIndexed { i, part ->
            if (i % 2 == 1) {
                val code = part.substringAfter('\n', part).trimEnd()
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(vertical = 4.dp),
                ) {
                    Text(
                        code,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(8.dp),
                    )
                }
            } else if (part.isNotBlank()) {
                Text(part.trim('\n'))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: ChatVM, back: () -> Unit) {
    var add by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Provedores") },
                navigationIcon = {
                    IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") }
                },
                actions = {
                    IconButton(onClick = { add = true }) { Icon(Icons.Default.Add, "Adicionar provedor") }
                },
            )
        },
    ) { pad ->
        LazyColumn(
            Modifier
                .padding(pad)
                .fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    "Cole uma ou mais chaves por provedor (uma por linha) e escolha o modelo. " +
                        "A ordem desta lista é a prioridade do modo Automático: se um provedor falhar ou " +
                        "atingir o limite, o app tenta a próxima chave e depois o próximo provedor.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            items(vm.providers, key = { it.id }) { p -> ProviderCard(vm, p) }
        }
    }
    if (add) {
        AddCustomDialog(onDismiss = { add = false }) { n, u ->
            vm.addCustom(n, u)
            add = false
        }
    }
}

@Composable
fun ProviderCard(vm: ChatVM, p: ProviderEntry) {
    var keys by remember(p.id) { mutableStateOf(p.keys.joinToString("\n")) }
    var model by remember(p.id) { mutableStateOf(p.model) }
    var base by remember(p.id) { mutableStateOf(p.baseUrl) }
    var picker by remember { mutableStateOf(false) }
    val uri = LocalUriHandler.current

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(p.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = { vm.move(p.id, -1) }) { Icon(Icons.Default.KeyboardArrowUp, "Subir") }
                IconButton(onClick = { vm.move(p.id, 1) }) { Icon(Icons.Default.KeyboardArrowDown, "Descer") }
                Switch(checked = p.enabled, onCheckedChange = { on -> vm.edit(p.id) { it.copy(enabled = on) } })
            }
            if (p.custom) {
                OutlinedTextField(
                    value = base,
                    onValueChange = { v ->
                        base = v
                        vm.edit(p.id) { it.copy(baseUrl = v.trim()) }
                    },
                    label = { Text("URL base (termina em /v1)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
            }
            OutlinedTextField(
                value = keys,
                onValueChange = { v ->
                    keys = v
                    val list = v.lines().map { s -> s.trim() }.filter { s -> s.isNotEmpty() }
                    vm.edit(p.id) { it.copy(keys = list) }
                },
                label = { Text("Chaves de API (uma por linha)") },
                maxLines = 4,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = model,
                onValueChange = { v ->
                    model = v
                    vm.edit(p.id) { it.copy(model = v.trim()) }
                },
                label = { Text("Modelo") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row {
                TextButton(onClick = { picker = true }) { Text("Listar modelos") }
                if (p.keyUrl.isNotBlank()) {
                    TextButton(onClick = { uri.openUri(p.keyUrl) }) { Text("Obter chave") }
                }
                if (p.custom) {
                    TextButton(onClick = { vm.removeProvider(p.id) }) { Text("Remover") }
                }
            }
        }
    }

    if (picker) {
        ModelPicker(
            vm = vm,
            p = p,
            onPick = { id ->
                model = id
                vm.edit(p.id) { it.copy(model = id) }
                picker = false
            },
            onDismiss = { picker = false },
        )
    }
}

@Composable
fun ModelPicker(vm: ChatVM, p: ProviderEntry, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    var models by remember { mutableStateOf<List<String>?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    var q by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        vm.loadModels(p)
            .onSuccess { models = it }
            .onFailure { err = it.message ?: "Falha ao listar modelos" }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
        title = { Text("Modelos · ${p.name}") },
        text = {
            Column {
                OutlinedTextField(
                    value = q,
                    onValueChange = { q = it },
                    placeholder = { Text("Buscar (ex.: free, llama)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                val e = err
                val ms = models
                if (e != null) {
                    Text(e, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(8.dp))
                } else if (ms == null) {
                    Text("Carregando…", modifier = Modifier.padding(8.dp))
                } else {
                    val filtered = ms.filter { it.contains(q, ignoreCase = true) }
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items(filtered) { id ->
                            Text(
                                id,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPick(id) }
                                    .padding(vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
fun AddCustomDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("https://") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Provedor personalizado") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome") },
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL base (termina em /v1)") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank() && url.length > 8) onAdd(name, url) }) { Text("Adicionar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
