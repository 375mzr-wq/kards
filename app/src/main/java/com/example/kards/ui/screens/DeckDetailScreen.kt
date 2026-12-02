package com.example.kards.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.kards.data.CardFileImporter
import com.example.kards.data.CardTextParser
import com.example.kards.data.DeckShareManager
import com.example.kards.data.KardsRepository
import com.example.kards.data.db.CardEntity
import com.example.kards.data.db.CardStatus
import com.example.kards.data.db.DeckEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckDetailScreen(
    deck: DeckEntity,
    repository: KardsRepository,
    onBack: () -> Unit,
    onStartStudy: () -> Unit
) {
    val context = LocalContext.current
    var currentDeck by remember(deck) { mutableStateOf(deck) }
    val cards by repository.observeCards(currentDeck.id).collectAsState(initial = emptyList())
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showEditDeckDialog by remember { mutableStateOf(false) }
    var showAddCardDialog by remember { mutableStateOf(false) }
    var showPasteListDialog by remember { mutableStateOf(false) }
    var cardToEdit by remember { mutableStateOf<CardEntity?>(null) }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val importedCards = withContext(Dispatchers.IO) {
                    runCatching {
                        CardFileImporter.importFromUri(context, uri, currentDeck.id)
                    }.getOrDefault(emptyList())
                }
                if (importedCards.isNotEmpty()) {
                    val startPos = cards.size
                    val positioned = importedCards.mapIndexed { idx, item ->
                        item.copy(position = startPos + idx)
                    }
                    repository.addCards(positioned)
                    snackbarHostState.showSnackbar("Імпортовано карток: ${positioned.size}")
                } else {
                    snackbarHostState.showSnackbar("Не вдалося розпізнати картки у файлі")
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
                    Column {
                        Text(
                            text = currentDeck.title,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${currentDeck.frontLabel} → ${currentDeck.backLabel} • Карток: ${cards.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Назад до колод"
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            importFileLauncher.launch(
                                arrayOf(
                                    "text/plain",
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "application/json",
                                    "*/*"
                                )
                            )
                        }
                    ) {
                        Text("Імпорт")
                    }
                    if (cards.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                runCatching {
                                    DeckShareManager.shareDeckJson(context, currentDeck, cards)
                                }.onFailure {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Не вдалося відкрити меню надсилання")
                                    }
                                }
                            }
                        ) {
                            Text("Експорт")
                        }
                    }
                    TextButton(onClick = { showPasteListDialog = true }) {
                        Text("Текст")
                    }
                    IconButton(onClick = { showEditDeckDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Редагувати назву та підписи колоди"
                        )
                    }
                    if (cards.isNotEmpty()) {
                        FilledTonalButton(
                            onClick = onStartStudy,
                            modifier = Modifier.padding(end = 8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Вчити")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddCardDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Додати картку"
                )
            }
        }
    ) { innerPadding ->
        if (cards.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "У цій колоді ще немає карток",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Натисніть «Імпорт» для завантаження файлу (.txt, .csv, .json), «Текст» або «+»",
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
                items(cards, key = { it.id }) { card ->
                    CardListItem(
                        card = card,
                        frontLabel = currentDeck.frontLabel,
                        backLabel = currentDeck.backLabel,
                        onEdit = { cardToEdit = card },
                        onDelete = {
                            coroutineScope.launch {
                                repository.deleteCard(card)
                            }
                        }
                    )
                }
            }
        }
    }

    if (showPasteListDialog) {
        PasteCardsTextDialog(
            frontLabel = currentDeck.frontLabel,
            backLabel = currentDeck.backLabel,
            onDismiss = { showPasteListDialog = false },
            onConfirm = { rawText ->
                coroutineScope.launch {
                    val newCards = CardTextParser.toCardEntities(
                        rawText = rawText,
                        deckId = currentDeck.id,
                        startPosition = cards.size
                    )
                    if (newCards.isNotEmpty()) {
                        repository.addCards(newCards)
                        showPasteListDialog = false
                        snackbarHostState.showSnackbar("Додано карток: ${newCards.size}")
                    } else {
                        snackbarHostState.showSnackbar("Не знайдено коректних пар у тексті")
                    }
                }
            }
        )
    }

    if (showEditDeckDialog) {
        DeckFormDialog(
            dialogTitle = "Редагувати колоду",
            confirmButtonText = "Зберегти",
            initialTitle = currentDeck.title,
            initialFrontLabel = currentDeck.frontLabel,
            initialBackLabel = currentDeck.backLabel,
            onDismiss = { showEditDeckDialog = false },
            onConfirm = { title, frontLabel, backLabel ->
                val updated = currentDeck.copy(
                    title = title.trim(),
                    frontLabel = frontLabel.trim().ifEmpty { "Питання" },
                    backLabel = backLabel.trim().ifEmpty { "Відповідь" }
                )
                coroutineScope.launch {
                    repository.updateDeck(updated)
                    currentDeck = updated
                    showEditDeckDialog = false
                }
            }
        )
    }

    if (showAddCardDialog) {
        AddCardDialog(
            frontLabel = currentDeck.frontLabel,
            backLabel = currentDeck.backLabel,
            onDismiss = { showAddCardDialog = false },
            onSave = { front, back, addAnother ->
                coroutineScope.launch {
                    repository.addCard(
                        deckId = currentDeck.id,
                        frontText = front,
                        backText = back
                    )
                    if (!addAnother) {
                        showAddCardDialog = false
                    }
                }
            }
        )
    }

    cardToEdit?.let { editingCard ->
        EditCardDialog(
            card = editingCard,
            frontLabel = currentDeck.frontLabel,
            backLabel = currentDeck.backLabel,
            onDismiss = { cardToEdit = null },
            onConfirm = { updatedFront, updatedBack, updatedStatus ->
                coroutineScope.launch {
                    repository.updateCard(
                        editingCard.copy(
                            frontText = updatedFront.trim(),
                            backText = updatedBack.trim(),
                            status = updatedStatus
                        )
                    )
                    cardToEdit = null
                }
            }
        )
    }
}

@Composable
private fun PasteCardsTextDialog(
    frontLabel: String,
    backLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    var text by remember { mutableStateOf("") }
    val parsedPairs = remember(text) { CardTextParser.parseText(text) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Вставити список карток") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Кожен рядок — одна картка ($frontLabel - $backLabel, через табуляцію або кому).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val clipText = clipboardManager.getText()?.text.orEmpty()
                            if (clipText.isNotEmpty()) {
                                text = clipText
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Вставити з буфера")
                    }

                    Text(
                        text = "Розпізнано: ${parsedPairs.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (parsedPairs.isNotEmpty()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("Apple - Яблуко\nBook - Книга") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    minLines = 6
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text) },
                enabled = parsedPairs.isNotEmpty()
            ) {
                Text("Додати (${parsedPairs.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Скасувати")
            }
        }
    )
}

@Composable
private fun CardListItem(
    card: CardEntity,
    frontLabel: String,
    backLabel: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val (statusTitle, containerColor, textColor) = when (card.status) {
        CardStatus.LEARNED -> Triple(
            "Вивчено",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        CardStatus.REPEAT -> Triple(
            "Повторити",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
        else -> Triple(
            "Нова",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(containerColor)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Редагувати картку",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Видалити картку",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = frontLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = card.frontText,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.outline
            )

            Text(
                text = backLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = card.backText,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun AddCardDialog(
    frontLabel: String,
    backLabel: String,
    onDismiss: () -> Unit,
    onSave: (frontText: String, backText: String, addAnother: Boolean) -> Unit
) {
    var frontText by remember { mutableStateOf("") }
    var backText by remember { mutableStateOf("") }
    val isValid = frontText.isNotBlank() && backText.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Нова картка") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = frontText,
                    onValueChange = { frontText = it },
                    label = { Text(frontLabel) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                OutlinedTextField(
                    value = backText,
                    onValueChange = { backText = it },
                    label = { Text(backLabel) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onSave(frontText, backText, true)
                        frontText = ""
                        backText = ""
                    },
                    enabled = isValid
                ) {
                    Text("Ще одну")
                }
                Button(
                    onClick = { onSave(frontText, backText, false) },
                    enabled = isValid
                ) {
                    Text("Готово")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрити")
            }
        }
    )
}

@Composable
private fun EditCardDialog(
    card: CardEntity,
    frontLabel: String,
    backLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (frontText: String, backText: String, status: String) -> Unit
) {
    var frontText by remember { mutableStateOf(card.frontText) }
    var backText by remember { mutableStateOf(card.backText) }
    var status by remember { mutableStateOf(card.status) }
    val isValid = frontText.isNotBlank() && backText.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Редагувати картку") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = frontText,
                    onValueChange = { frontText = it },
                    label = { Text(frontLabel) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                OutlinedTextField(
                    value = backText,
                    onValueChange = { backText = it },
                    label = { Text(backLabel) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                Text(
                    text = "Статус картки",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = status == CardStatus.NEW,
                        onClick = { status = CardStatus.NEW },
                        label = { Text("Нова") }
                    )
                    FilterChip(
                        selected = status == CardStatus.REPEAT,
                        onClick = { status = CardStatus.REPEAT },
                        label = { Text("Повторити") }
                    )
                    FilterChip(
                        selected = status == CardStatus.LEARNED,
                        onClick = { status = CardStatus.LEARNED },
                        label = { Text("Вивчено") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(frontText, backText, status) },
                enabled = isValid
            ) {
                Text("Зберегти")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Скасувати")
            }
        }
    )
}
