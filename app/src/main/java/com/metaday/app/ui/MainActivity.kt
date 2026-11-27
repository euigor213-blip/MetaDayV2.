package com.metaday.app.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metaday.app.data.*
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Bg = Color(0xFF0B0E14); private val Surf = Color(0xFF131822)
private val Txt = Color(0xFFE5E7EB); private val Dim = Color(0xFF6B7280); private val Soft = Color(0xFF9CA3AF)
private val PT = Locale("pt", "BR")

class MainActivity : ComponentActivity() {
    private val vm: MainVM by viewModels()
    private val perm = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        if (Build.VERSION.SDK_INT >= 33) perm.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Bg, surface = Surf, primary = Soft, onBackground = Txt, onSurface = Txt)) {
                Surface(color = Bg, modifier = Modifier.fillMaxSize()) { Root(vm) }
            }
        }
    }
}

@Composable
fun Root(vm: MainVM) {
    var tab by remember { mutableStateOf(0) }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                listOf("Hoje", "Metas", "Histórico", "Nutrição").forEachIndexed { i, t ->
                    Text(t, color = if (tab == i) Txt else Dim, fontSize = 15.sp, modifier = Modifier.clickable { tab = i })
                }
            }
        }
        Box(Modifier.weight(1f)) {
            when (tab) {
                0 -> Hoje(vm); 1 -> Metas(vm); 2 -> Historico(vm)
                else -> Text("Nutrição por IA depende de um backend seguro ainda não configurado.", color = Dim, modifier = Modifier.padding(top = 24.dp))
            }
        }
    }
}

@Composable
fun Hoje(vm: MainVM) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { now = LocalDateTime.now(); vm.refreshDate(); delay(60_000L - now.second * 1000L) } }
    val goals by vm.goals.collectAsState(); val prog by vm.progress.collectAsState(); val focus by vm.focus.collectAsState()
    val active = goals.filter { it.active }
    val greet = when (now.hour) { in 6..11 -> "Bom dia"; in 12..17 -> "Boa tarde"; else -> "Boa noite" }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(18.dp), contentPadding = PaddingValues(vertical = 16.dp)) {
        item {
            Text("$greet, sr Igor", fontSize = 26.sp, fontWeight = FontWeight.Light, color = Txt)
            Text(now.format(DateTimeFormatter.ofPattern("HH:mm", PT)) + "  ·  " +
                now.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PT)), color = Dim, fontSize = 13.sp)
        }
        item {
            val p = pct(active, prog)
            Text("Progresso de hoje", color = Dim, fontSize = 13.sp)
            Text("$p%", fontSize = 56.sp, fontWeight = FontWeight.ExtraLight, color = Txt)
            LinearProgressIndicator(progress = { p / 100f }, modifier = Modifier.fillMaxWidth().height(2.dp), color = Soft, trackColor = Surf)
        }
        item {
            var edit by remember { mutableStateOf(false) }
            var t by remember(focus) { mutableStateOf(focus?.text ?: "") }
            if (edit) OutlinedTextField(t, { t = it }, label = { Text("Foco do dia") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(), trailingIcon = { TextButton({ vm.setFocus(t); edit = false }) { Text("OK") } })
            else Text(focus?.text?.takeIf { it.isNotBlank() } ?: "Definir foco do dia", color = Soft, fontSize = 14.sp, modifier = Modifier.clickable { edit = true })
        }
        items(active, key = { it.id }) { g ->
            val v = prog.firstOrNull { it.goalId == g.id }?.value ?: 0.0
            Column(Modifier.fillMaxWidth().background(Surf, MaterialTheme.shapes.large).padding(18.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(g.title, color = Txt, fontSize = 16.sp)
                    Text(if (g.type == "CHECK") (if (v >= g.target) "✓" else "—") else "${fmt(v)} / ${fmt(g.target)} ${g.unit}", color = Soft, fontSize = 14.sp)
                }
                Spacer(Modifier.height(10.dp))
                when (g.type) {
                    "LITERS" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("+250 ml" to 0.25, "+500 ml" to 0.5, "+750 ml" to 0.75, "+1 L" to 1.0).forEach { (l, d) ->
                            TextButton({ vm.add(g, d) }, contentPadding = PaddingValues(6.dp)) { Text(l, fontSize = 12.sp) } }
                        TextButton({ vm.undo() }, contentPadding = PaddingValues(6.dp)) { Text("desfazer", fontSize = 12.sp, color = Dim) }
                    }
                    "CHECK" -> TextButton({ vm.toggle(g) }, contentPadding = PaddingValues(0.dp)) { Text(if (v >= g.target) "Desmarcar" else "Concluir", fontSize = 13.sp) }
                    else -> { val step = if (g.type == "DURATION") 15.0 else 1.0
                        Row { TextButton({ vm.add(g, step) }, contentPadding = PaddingValues(0.dp)) { Text("+${fmt(step)} ${g.unit}", fontSize = 13.sp) }
                            Spacer(Modifier.width(12.dp))
                            TextButton({ vm.add(g, -step) }, contentPadding = PaddingValues(0.dp)) { Text("−", fontSize = 13.sp, color = Dim) } } }
                }
            }
        }
    }
}

@Composable
fun Metas(vm: MainVM) {
    val goals by vm.goals.collectAsState()
    var editing by remember { mutableStateOf<Goal?>(null) }
    LazyColumn(contentPadding = PaddingValues(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(goals, key = { it.id }) { g ->
            Row(Modifier.fillMaxWidth().clickable { editing = g }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(g.title, color = if (g.active) Txt else Dim)
                    Text("${g.category} · ${fmt(g.target)} ${g.unit}" + (g.reminderTime?.let { " · $it" } ?: ""), color = Dim, fontSize = 12.sp)
                }
                TextButton({ vm.moveUp(g) }) { Text("↑", color = Dim) }
                Switch(g.active, { vm.save(g.copy(active = it)) })
            }
        }
        item { TextButton({ editing = Goal(title = "") }) { Text("Nova meta") } }
    }
    editing?.let { g ->
        var title by remember { mutableStateOf(g.title) }; var target by remember { mutableStateOf(fmt(g.target)) }
        var unit by remember { mutableStateOf(g.unit) }; var cat by remember { mutableStateOf(g.category) }
        var time by remember { mutableStateOf(g.reminderTime ?: "") }; var type by remember { mutableStateOf(g.type) }
        AlertDialog(onDismissRequest = { editing = null },
            confirmButton = { TextButton({
                if (title.isNotBlank()) vm.save(g.copy(title = title, category = cat, type = type, unit = unit,
                    target = target.replace(',', '.').toDoubleOrNull() ?: 1.0,
                    reminderTime = time.takeIf { Regex("^\\d{2}:\\d{2}$").matches(it) }))
                editing = null }) { Text("Salvar") } },
            dismissButton = { Row { if (g.id != 0L) TextButton({ vm.delete(g); editing = null }) { Text("Excluir", color = Dim) }
                TextButton({ editing = null }) { Text("Cancelar") } } },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Nome") }, singleLine = true)
                OutlinedTextField(cat, { cat = it }, label = { Text("Pilar (Dinheiro, Saúde...)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(target, { target = it }, label = { Text("Objetivo") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(unit, { unit = it }, label = { Text("Unidade") }, singleLine = true, modifier = Modifier.weight(1f)) }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CHECK" to "Check", "QTY" to "Qtd", "DURATION" to "Tempo", "DISTANCE" to "Dist.", "LITERS" to "Litros").forEach { (k, l) ->
                        FilterChip(type == k, { type = k }, label = { Text(l, fontSize = 11.sp) }) } }
                OutlinedTextField(time, { time = it }, label = { Text("Lembrete (HH:mm)") }, singleLine = true)
            } })
    }
}

@Composable
fun Historico(vm: MainVM) {
    val goals by vm.goals.collectAsState(); val all by vm.all.collectAsState()
    val byDate = all.groupBy { it.date }.toSortedMap(reverseOrder())
    var open by remember { mutableStateOf<String?>(null) }
    LazyColumn(contentPadding = PaddingValues(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (byDate.isNotEmpty()) item {
            val avg = byDate.values.map { pct(goals, it) }.average().toInt()
            Text("Média: $avg%", color = Dim, fontSize = 13.sp)
        }
        items(byDate.entries.toList(), key = { it.key }) { (d, p) ->
            val ld = java.time.LocalDate.parse(d)
            Column(Modifier.clickable { open = if (open == d) null else d }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(ld.format(DateTimeFormatter.ofPattern("d MMM", PT)).uppercase(PT), color = Txt)
                    Text("${pct(goals, p)}%", color = Soft)
                }
                if (open == d) goals.filter { it.active }.forEach { g ->
                    Text("${g.title}: ${fmt(p.firstOrNull { it.goalId == g.id }?.value ?: 0.0)} / ${fmt(g.target)} ${g.unit}", color = Dim, fontSize = 12.sp)
                }
            }
        }
    }
}
