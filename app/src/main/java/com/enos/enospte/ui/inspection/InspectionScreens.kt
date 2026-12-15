package com.enos.enospte.ui.inspection

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enos.enospte.ui.dashboard.EnosTopLogo
import com.enos.enospte.ui.theme.EnosBackground
import com.enos.enospte.ui.theme.EnosRed
import com.enos.enospte.viewmodel.MainViewModel
import kotlinx.coroutines.launch

private val OkGreen = Color(0xFF2E7D32)
private val Unselected = Color(0xFFE3E6E4)
private val UnselectedInk = Color(0xFF5F6368)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InspectionScaffold(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    EnosBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text(title, fontWeight = FontWeight.SemiBold) },
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Nazaj") } },
                    actions = { actions(); EnosTopLogo() },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            },
            bottomBar = bottomBar,
            snackbarHost = snackbarHost
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        }
    }
}

// =====================================================================================
// Začetni zaslon: nadaljuj / začni obhod + zgodovina
// =====================================================================================

@Composable
fun InspectionHomeScreen(
    store: InspectionStore,
    userId: String,
    user: String,
    vm: MainViewModel,
    checklist: InspectionChecklist?,
    onOpen: (String) -> Unit,
    onBack: () -> Unit
) {
    var refresh by remember { mutableStateOf(0) }
    val open = remember(refresh) { store.openFor(userId) }
    val finished = remember(refresh) { store.all().filter { it.isFinished && !it.isDeleted } }
    val history = remember(finished) { finished.sortedByDescending { it.startedMs }.take(60) }
    val pendingCount = finished.count { !it.isSent }
    var isSending by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var confirmToday by remember { mutableStateOf<Inspection?>(null) }
    var confirmDiscard by remember { mutableStateOf(false) }
    val activeIds = checklist?.pointIds.orEmpty()
    val openAnswered = open?.answers?.count { it.pointId in activeIds } ?: 0

    fun startNew() {
        val created = store.start(userId, user)
        refresh++
        onOpen(created.uid)
    }

    confirmToday?.let { done ->
        AlertDialog(
            onDismissRequest = { confirmToday = null },
            title = { Text("Obhod je danes že opravljen") },
            text = { Text("Danes je obhod opravil ${done.user} ob ${formatTime(done.startedMs)}. Želiš začeti nov obhod?") },
            confirmButton = { TextButton(onClick = { confirmToday = null; startNew() }) { Text("Začni nov obhod") } },
            dismissButton = { TextButton(onClick = { confirmToday = null }) { Text("Prekliči") } }
        )
    }

    if (confirmDiscard && open != null) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Zavrzi nedokončan obhod?") },
            text = { Text("Odgovori tega obhoda (${open.answeredCount}) bodo izbrisani.") },
            confirmButton = { TextButton(onClick = { store.discard(open.uid); confirmDiscard = false; refresh++ }) { Text("ZAVRZI", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Prekliči") } }
        )
    }

    InspectionScaffold(title = "OBHOD", onBack = onBack, snackbarHost = { SnackbarHost(snackbar) }) {
        Text("Obhod biomasne kotlovnice", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (checklist == null || checklist.pointCount == 0) {
            Text("Šifrant aktivnih kontrolnih točk ni na voljo. Prenesi šifrante v nastavitvah.", color = MaterialTheme.colorScheme.error)
        }

        if (open != null) {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Nedokončan obhod", fontWeight = FontWeight.SemiBold)
                    Text("Začet ${formatDateTime(open.startedMs)}" +
                        if (checklist != null) " · $openAnswered / ${checklist.pointCount}" else "")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onOpen(open.uid) }, enabled = checklist != null && checklist.pointCount > 0) { Text("NADALJUJ") }
                        TextButton(onClick = { confirmDiscard = true }) { Text("Zavrzi", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        } else {
            Button(
                onClick = {
                    val today = store.finishedToday()
                    if (today != null) confirmToday = today else startNew()
                },
                enabled = checklist != null && checklist.pointCount > 0,
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) { Text("ZAČNI OBHOD") }
        }

        Spacer(Modifier.height(4.dp))
        Text("Zgodovina obhodov", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Button(
            enabled = pendingCount > 0 && !isSending,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                isSending = true
                scope.launch {
                    try {
                        vm.sendInspections(store, user).fold(
                            onSuccess = { snackbar.showSnackbar("Poslano na strežnik: $it.") },
                            onFailure = { snackbar.showSnackbar("Pošiljanje ni uspelo. ${it.message.orEmpty()}") }
                        )
                    } finally {
                        isSending = false
                        refresh++
                    }
                }
            }
        ) { Text(if (isSending) "Pošiljam..." else "Pošlji obhode ($pendingCount)") }
        if (history.isEmpty()) Text("Ni še zaključenih obhodov.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        history.forEach { i -> InspectionSummaryCard(i, checklist, onClick = { onOpen(i.uid) }) }
    }
}

@Composable
fun InspectionSummaryCard(i: Inspection, checklist: InspectionChecklist?, onClick: () -> Unit) {
    val fails = i.failedAnswers.size
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(formatDateTime(i.startedMs), fontWeight = FontWeight.Bold)
            Text(i.user + if (i.updatedBy.isNotBlank()) " · popravil ${i.updatedBy}" else "")
            if (i.isFinished && !i.isDeleted) {
                Text(if (i.isSent) "Poslan" else "Ni poslan", style = MaterialTheme.typography.bodySmall)
            }
            when {
                i.isDeleted -> Text("Izbrisal ${i.deletedBy} · ${formatDateTime(i.deletedMs ?: 0L)}", color = MaterialTheme.colorScheme.error)
                !i.isFinished -> Text("Nedokončan · " + if (checklist != null)
                    "${i.answers.count { it.pointId in checklist.pointIds }} / ${checklist.pointCount}" else "${i.answeredCount}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                fails == 0 -> Text("✔ Vse OK", color = OkGreen, fontWeight = FontWeight.SemiBold)
                else -> Text("✖ Napak: $fails", color = EnosRed, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// =====================================================================================
// Obhod: cel seznam na enem zaslonu
// =====================================================================================

@Composable
fun InspectionFormScreen(
    store: InspectionStore,
    uid: String?,
    userId: String?,
    user: String,
    checklist: InspectionChecklist?,
    isAdmin: Boolean = false,
    onBack: () -> Unit
) {
    var inspection by remember(uid) { mutableStateOf(uid?.let { store.get(it) }) }
    val current = inspection
    if (current == null) {
        InspectionScaffold(title = "OBHOD", onBack = onBack) { Text("Obhod ni najden.") }
        return
    }
    val editable = current.canEdit(userId, isAdmin)
    val isOwner = userId != null && userId == current.userId
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmPermanent by remember { mutableStateOf(false) }
    val steps = remember(current.userId, checklist) { checklist?.let { store.orderedSteps(current.userId, it) }.orEmpty() }
    val activeIds = remember(checklist) { checklist?.pointIds.orEmpty() }
    val comments = remember(current.uid) {
        mutableStateMapOf<String, String>().apply { current.answers.forEach { put(it.pointId, it.comment) } }
    }
    var showSummary by remember { mutableStateOf(false) }
    val total = checklist?.pointCount ?: 0
    val answered = current.answers.count { it.pointId in activeIds }
    val missingAnswers = current.answers.filter { it.pointId !in activeIds }

    if (showSummary) {
        val fails = current.failedAnswers
        AlertDialog(
            onDismissRequest = { showSummary = false; onBack() },
            title = { Text(if (fails.isEmpty()) "Obhod zaključen – vse OK" else "Obhod zaključen – napak: ${fails.size}") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (fails.isEmpty()) Text("Ni zaznanih težav.", color = OkGreen)
                    fails.forEach { a ->
                        Column {
                            Text("✖ ${a.text}", fontWeight = FontWeight.SemiBold)
                            if (a.comment.isNotBlank()) Text(a.comment, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSummary = false; onBack() }) { Text("V redu") } }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Izbriši obhod?") },
            text = { Text("Obhod ${current.user}, ${formatDateTime(current.startedMs)} bo izbrisan.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    when {
                        isAdmin -> store.deletePermanently(current.uid)
                        !current.isFinished -> store.discard(current.uid)
                        else -> store.softDelete(current.uid, user)
                    }
                    onBack()
                }) { Text("IZBRIŠI", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Prekliči") } }
        )
    }

    if (confirmPermanent) {
        AlertDialog(
            onDismissRequest = { confirmPermanent = false },
            title = { Text("Dokončno izbriši obhod?") },
            text = { Text("Obhod bo odstranjen iz naprave. Tega ni mogoče razveljaviti.") },
            confirmButton = {
                TextButton(onClick = { confirmPermanent = false; store.deletePermanently(current.uid); onBack() }) {
                    Text("IZBRIŠI DOKONČNO", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmPermanent = false }) { Text("Prekliči") } }
        )
    }

    InspectionScaffold(
        title = "OBHOD",
        onBack = onBack,
        actions = {
            Text("$answered / $total", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(end = 8.dp))
        },
        bottomBar = {
            if (editable && isOwner && !current.isFinished) {
                Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = .95f), shadowElevation = 6.dp) {
                    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp)) {
                        if (answered < total) {
                            Text("Odgovori še na ${total - answered} točk.", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = { inspection = store.finish(current.uid, user); showSummary = true },
                            enabled = total > 0 && answered == total,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("ZAKLJUČI OBHOD") }
                    }
                }
            }
        }
    ) {
        Text("${current.user} · ${formatDateTime(current.startedMs)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (current.updatedBy.isNotBlank()) {
            Text("Nazadnje popravil: ${current.updatedBy}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        when {
            current.isDeleted -> Text("Obhod je izbrisal ${current.deletedBy} (${formatDateTime(current.deletedMs ?: 0L)}).",
                color = MaterialTheme.colorScheme.error)
            isAdmin -> Text("Urejaš kot admin – spremembe se shranijo sproti.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            current.isSent -> Text("Obhod je poslan – samo za ogled.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            !editable -> Text("Obhod drugega uporabnika – samo za ogled.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            current.isFinished -> Text("Obhod je zaključen. Popravki se shranijo sproti.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (isAdmin && current.isDeleted) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { store.restore(current.uid); inspection = store.get(current.uid) }) { Text("Obnovi") }
                TextButton(onClick = { confirmPermanent = true }) { Text("Izbriši dokončno", color = MaterialTheme.colorScheme.error) }
            }
        }

        var previousArea: String? = null
        steps.forEach { step ->
            val visiblePoints = if (current.isFinished) step.points.filter { current.answer(it.id) != null } else step.points
            if (visiblePoints.isEmpty()) return@forEach
            if (step.area != previousArea) {
                Text(step.area, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
                previousArea = step.area
            }
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = .93f))) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    step.component?.let { Text(it, fontWeight = FontWeight.SemiBold) }
                    visiblePoints.forEach { point ->
                        val answer = current.answer(point.id)
                        val label = if (step.component != null) "${step.component} – ${point.text}" else point.text
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (current.isFinished && answer != null) answer.text else point.text, modifier = Modifier.weight(1f).padding(end = 8.dp),
                                style = if (step.component != null) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge)
                            AnswerButton(
                                selected = answer?.ok == true, ok = true, enabled = editable,
                                onClick = { inspection = store.setAnswer(current.uid, point.id, label, true, user, isAdmin) ?: inspection; comments.remove(point.id) }
                            )
                            Spacer(Modifier.width(8.dp))
                            AnswerButton(
                                selected = answer?.ok == false, ok = false, enabled = editable,
                                onClick = { inspection = store.setAnswer(current.uid, point.id, label, false, user, isAdmin) ?: inspection }
                            )
                        }
                        if (missingAnswers.isNotEmpty()) {
                            Text("Prejšnje kontrolne točke", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            missingAnswers.forEach { answer ->
                                Text("${if (answer.ok) "✔" else "✖"} ${answer.text}" +
                                    if (answer.comment.isNotBlank()) "\n${answer.comment}" else "")
                            }
                        }
                        if (answer != null && !answer.ok) {
                            if (editable) {
                                OutlinedTextField(
                                    value = comments[point.id].orEmpty(),
                                    onValueChange = { text ->
                                        comments[point.id] = text
                                        inspection = store.setComment(current.uid, point.id, text, user, isAdmin) ?: inspection
                                    },
                                    label = { Text("Komentar (neobvezno)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 4
                                )
                            } else if (answer.comment.isNotBlank()) {
                                Text("Komentar: ${answer.comment}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
        if (editable) {
            TextButton(onClick = { confirmDelete = true }) {
                Text("Izbriši obhod", color = MaterialTheme.colorScheme.error)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun AnswerButton(selected: Boolean, ok: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val active = if (ok) OkGreen else EnosRed
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(48.dp),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (selected) active else Unselected,
            contentColor = if (selected) Color.White else UnselectedInk,
            disabledContainerColor = if (selected) active.copy(alpha = .8f) else Unselected.copy(alpha = .5f),
            disabledContentColor = if (selected) Color.White else UnselectedInk.copy(alpha = .5f)
        )
    ) {
        Icon(if (ok) Icons.Default.Check else Icons.Default.Close, contentDescription = if (ok) "OK" else "Ni OK")
    }
}

// =====================================================================================
// Vrstni red obhoda (Nastavitve) – en na uporabnika, samo vrstni red, brez izpuščanja
// =====================================================================================

@Composable
fun InspectionOrderScreen(store: InspectionStore, userId: String, checklist: InspectionChecklist?, onBack: () -> Unit) {
    val order = remember(checklist) { mutableStateListOf<InspectionStep>().apply { if (checklist != null) addAll(store.orderedSteps(userId, checklist)) } }
    var message by remember { mutableStateOf("") }

    InspectionScaffold(title = "Vrstni red obhoda", onBack = onBack) {
        Text("Uredi vrstni red postavk, kot hodiš po kotlovnici. Izpustiti jih ni mogoče – obhod vedno zajame vse.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (checklist == null || checklist.pointCount == 0) {
            Text("Šifrant aktivnih kontrolnih točk ni na voljo. Prenesi šifrante v nastavitvah.", color = MaterialTheme.colorScheme.error)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = order.isNotEmpty(), onClick = { store.saveOrder(userId, order.flatMap { step -> step.points.map { it.id } }); message = "Vrstni red shranjen." }) { Text("Shrani") }
            OutlinedButton(onClick = {
                store.resetOrder(userId)
                order.clear(); order.addAll(checklist?.steps.orEmpty())
                message = "Ponastavljeno na privzeti vrstni red."
            }, enabled = checklist != null && checklist.pointCount > 0) { Text("Privzeti vrstni red") }
        }
        if (message.isNotEmpty()) Text(message, color = MaterialTheme.colorScheme.primary)

        order.forEachIndexed { index, step ->
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Row(Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${index + 1}.", fontWeight = FontWeight.SemiBold, modifier = Modifier.width(32.dp))
                    Column(Modifier.weight(1f)) {
                        Text(step.area, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(step.component ?: step.points.first().text, style = MaterialTheme.typography.bodyMedium)
                    }
                    IconButton(onClick = { if (index > 0) { order.add(index - 1, order.removeAt(index)); message = "" } }, enabled = index > 0) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Gor")
                    }
                    IconButton(onClick = { if (index < order.lastIndex) { order.add(index + 1, order.removeAt(index)); message = "" } }, enabled = index < order.lastIndex) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Dol")
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

// =====================================================================================
// Admin → ZGODOVINA → OBHODI (samo ogled)
// =====================================================================================

@Composable
fun AdminInspectionsScreen(store: InspectionStore, checklist: InspectionChecklist?, onOpen: (String) -> Unit, onBack: () -> Unit) {
    val items = remember { store.all().sortedByDescending { it.startedMs } }
    InspectionScaffold(title = "OBHODI", onBack = onBack) {
        Text("Vsi obhodi biomasne kotlovnice (tudi nedokončani in izbrisani). Odpri za ogled, popravek ali izbris.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (items.isEmpty()) Text("Ni še obhodov.")
        items.forEach { i -> InspectionSummaryCard(i, checklist, onClick = { onOpen(i.uid) }) }
    }
}
