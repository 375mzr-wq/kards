package com.example.kards.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.kards.data.BackupManager
import com.example.kards.data.KardsRepository
import com.example.kards.data.db.DeckEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DecksScreen(
    repository: KardsRepository,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenDeck: (DeckEntity) -> Unit,
    onStudyDeck: (DeckEntity) -> Unit
) {
    val context = LocalContext.current
    val decks by repository.observeDecks().collectAsState(initial = emptyList())
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showCreateDialog by remember { mutableStateOf(false) }
    var deckToEdit by remember { mutableStateOf<DeckEntity?>(null) }
    var deckToDelete by remember { mutableStateOf<DeckEntity?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val exported = withContext(Dispatchers.IO) {
                    runCatching {
                        val allDecks = repository.getAllDecks()
                        val allCards = repository.getAllCards()
                        BackupManager.exportToUri(context, uri, allDecks, allCards)
                    }.getOrDefault(false)
                }
                if (exported) {
                    snackbarHostState.showSnackbar("Бекап успішно збережено")
                } else {
                    snackbarHostState.showSnackbar("Не вдалося зберегти бекап")
                }
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val summary = withContext(Dispatchers.IO) {
                    runCatching {
                        BackupManager.importFromUri(context, uri, repository)
                    }.getOrNull()
                }
                if (summary != null) {
                    snackbarHostState.showSnackbar(
                        "Відновлено колод: ${summary.decksCount}, карток: ${summary.cardsCount}"
                    )
                } else {
                    snackbarHostState.showSnackbar("Не вдалося відновити дані з файлу бекапу")
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Kards",
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                actions = {
                    TextButton(
                        onClick = { exportBackupLauncher.launch("kards_backup.json") }
                    ) {
                        Text(
                            text = "Бекап",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    TextButton(
                        onClick = {
                            restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        }
                    ) {
                        Text(
                            text = "Відновити",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    TextButton(onClick = onToggleTheme) {
                        Text(
                            text = if (isDarkTheme) "Світла" else "Темна",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Створити колоду"
                )
            }
        }
    ) { innerPadding ->
        if (decks.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Ще немає жодної колоди",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Натисніть «+», щоб створити тему, або «Відновити» для завантаження бекапу",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(decks, key = { it.id }) { deck ->
                    DeckItemCard(
                        deck = deck,
                        onClick = { onOpenDeck(deck) },
                        onStudyClick = { onStudyDeck(deck) },
                        onEditClick = { deckToEdit = deck },
                        onDeleteClick = { deckToDelete = deck }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        DeckFormDialog(
            dialogTitle = "Нова колода",
            confirmButtonText = "Створити",
            initialTitle = "",
            initialFrontLabel = "Питання",
            initialBackLabel = "Відповідь",
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, frontLabel, backLabel ->
                coroutineScope.launch {
                    repository.addDeck(
                        title = title,
                        frontLabel = frontLabel,
                        backLabel = backLabel
                    )
                    showCreateDialog = false
                }
            }
        )
    }

    deckToEdit?.let { editingDeck ->
        DeckFormDialog(
            dialogTitle = "Редагувати колоду",
            confirmButtonText = "Зберегти",
            initialTitle = editingDeck.title,
            initialFrontLabel = editingDeck.frontLabel,
            initialBackLabel = editingDeck.backLabel,
            onDismiss = { deckToEdit = null },
            onConfirm = { title, frontLabel, backLabel ->
                coroutineScope.launch {
                    repository.updateDeck(
                        editingDeck.copy(
                            title = title,
                            frontLabel = frontLabel,
                            backLabel = backLabel
                        )
                    )
                    deckToEdit = null
                }
            }
        )
    }

    deckToDelete?.let { targetDeck ->
        AlertDialog(
            onDismissRequest = { deckToDelete = null },
            title = { Text("Видалити колоду?") },
            text = {
                Text("Колоду «${targetDeck.title}» та всі картки в ній буде видалено безповоротно.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            repository.deleteDeck(targetDeck)
                            deckToDelete = null
                        }
                    }
                ) {
                    Text(
                        text = "Видалити",
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deckToDelete = null }) {
                    Text("Скасувати")
                }
            }
        )
    }
}

@Composable
private fun DeckItemCard(
    deck: DeckEntity,
    onClick: () -> Unit,
    onStudyClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = deck.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${deck.frontLabel}  →  ${deck.backLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(
                    onClick = onStudyClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Вчити")
                }
                IconButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Редагувати колоду",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Видалити колоду",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun DeckFormDialog(
    dialogTitle: String,
    confirmButtonText: String,
    initialTitle: String,
    initialFrontLabel: String,
    initialBackLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, frontLabel: String, backLabel: String) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var frontLabel by remember { mutableStateOf(initialFrontLabel) }
    var backLabel by remember { mutableStateOf(initialBackLabel) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Назва теми") },
                    placeholder = { Text("Наприклад: Англійська") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = frontLabel,
                    onValueChange = { frontLabel = it },
                    label = { Text("Підпис лицьової сторони") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = backLabel,
                    onValueChange = { backLabel = it },
                    label = { Text("Підпис зворотної сторони") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, frontLabel, backLabel) },
                enabled = title.isNotBlank()
            ) {
                Text(confirmButtonText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Скасувати")
            }
        }
    )
}
