package com.example.kards.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.kards.data.KardsRepository
import com.example.kards.data.db.CardEntity
import com.example.kards.data.db.CardStatus
import com.example.kards.data.db.DeckEntity
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyScreen(
    deck: DeckEntity,
    repository: KardsRepository,
    onBack: () -> Unit
) {
    val allCards by repository.observeCards(deck.id).collectAsState(initial = emptyList())
    val coroutineScope = rememberCoroutineScope()

    var onlyUnlearned by rememberSaveable { mutableStateOf(false) }
    var isReversed by rememberSaveable { mutableStateOf(false) }
    var cardOrderIds by rememberSaveable { mutableStateOf<List<Long>>(emptyList()) }
    var currentIndex by rememberSaveable { mutableIntStateOf(0) }
    var isFlipped by rememberSaveable { mutableStateOf(false) }

    val filteredCards = remember(allCards, onlyUnlearned) {
        if (onlyUnlearned) {
            allCards.filter { it.status != CardStatus.LEARNED }
        } else {
            allCards
        }
    }

    LaunchedEffect(filteredCards) {
        val currentIds = filteredCards.map { it.id }
        val preserved = cardOrderIds.filter { it in currentIds }
        val missing = currentIds.filter { it !in preserved }
        val updatedOrder = preserved + missing

        if (updatedOrder != cardOrderIds) {
            cardOrderIds = updatedOrder
        }
        if (updatedOrder.isEmpty()) {
            currentIndex = 0
        } else if (currentIndex >= updatedOrder.size) {
            currentIndex = updatedOrder.lastIndex
        }
    }

    val orderedCards = remember(filteredCards, cardOrderIds) {
        val map = filteredCards.associateBy { it.id }
        cardOrderIds.mapNotNull { map[it] }
    }

    val learnedCount = remember(allCards) {
        allCards.count { it.status == CardStatus.LEARNED }
    }

    val currentCard = orderedCards.getOrNull(currentIndex)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = deck.title,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isReversed) {
                                "${deck.backLabel} → ${deck.frontLabel} • Вивчено: $learnedCount з ${allCards.size}"
                            } else {
                                "${deck.frontLabel} → ${deck.backLabel} • Вивчено: $learnedCount з ${allCards.size}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                },
                actions = {
                    if (orderedCards.size > 1) {
                        TextButton(
                            onClick = {
                                cardOrderIds = cardOrderIds.shuffled()
                                currentIndex = 0
                                isFlipped = false
                            }
                        ) {
                            Text("Перемішати")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Верхній блок: прогрес, фільтр режиму, інверсія напрямку та лічильник
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val progress = if (allCards.isNotEmpty()) {
                    learnedCount.toFloat() / allCards.size.toFloat()
                } else {
                    0f
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !onlyUnlearned,
                            onClick = {
                                onlyUnlearned = false
                                currentIndex = 0
                                isFlipped = false
                            },
                            label = { Text("Усі (${allCards.size})") }
                        )
                        FilterChip(
                            selected = onlyUnlearned,
                            onClick = {
                                onlyUnlearned = true
                                currentIndex = 0
                                isFlipped = false
                            },
                            label = { Text("Невивчені (${allCards.size - learnedCount})") }
                        )
                        FilterChip(
                            selected = isReversed,
                            onClick = {
                                isReversed = !isReversed
                                isFlipped = false
                            },
                            label = { Text("Зворотний режим") }
                        )
                    }

                    if (orderedCards.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${currentIndex + 1} / ${orderedCards.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Центральний блок: інтерактивна картка з переворотом
            if (currentCard == null) {
                EmptyStudyState(
                    hasCardsInDeck = allCards.isNotEmpty(),
                    onShowAllCards = {
                        onlyUnlearned = false
                        currentIndex = 0
                        isFlipped = false
                    },
                    onResetProgress = {
                        coroutineScope.launch {
                            repository.resetDeckProgress(deck.id)
                            currentIndex = 0
                            isFlipped = false
                        }
                    }
                )
            } else {
                FlipFlashcard(
                    card = currentCard,
                    frontLabel = deck.frontLabel,
                    backLabel = deck.backLabel,
                    isReversed = isReversed,
                    isFlipped = isFlipped,
                    onFlip = { isFlipped = !isFlipped },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 16.dp)
                )

                // Нижній блок: оцінка знання + навігація уперед/назад
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    repository.setCardStatus(currentCard.id, CardStatus.REPEAT)
                                    isFlipped = false
                                    if (currentIndex < orderedCards.lastIndex) {
                                        currentIndex += 1
                                    } else {
                                        currentIndex = 0
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Повторити")
                        }

                        Button(
                            onClick = {
                                val nextIndexAfterRemoval = if (onlyUnlearned) {
                                    if (currentIndex >= orderedCards.lastIndex) 0 else currentIndex
                                } else {
                                    if (currentIndex < orderedCards.lastIndex) currentIndex + 1 else 0
                                }
                                coroutineScope.launch {
                                    repository.setCardStatus(currentCard.id, CardStatus.LEARNED)
                                    isFlipped = false
                                    currentIndex = nextIndexAfterRemoval
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Вивчено")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (currentIndex > 0) {
                                    currentIndex -= 1
                                    isFlipped = false
                                }
                            },
                            enabled = currentIndex > 0,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowLeft,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Назад")
                        }

                        OutlinedButton(
                            onClick = {
                                if (currentIndex < orderedCards.lastIndex) {
                                    currentIndex += 1
                                    isFlipped = false
                                }
                            },
                            enabled = currentIndex < orderedCards.lastIndex,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Уперед")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowRight,
                                contentDescription = null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlipFlashcard(
    card: CardEntity,
    frontLabel: String,
    backLabel: String,
    isReversed: Boolean,
    isFlipped: Boolean,
    onFlip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "card_flip"
    )
    val density = LocalDensity.current.density
    val showingBack = rotation > 90f

    val primarySideLabel = if (isReversed) backLabel else frontLabel
    val secondarySideLabel = if (isReversed) frontLabel else backLabel
    val primarySideText = if (isReversed) card.backText else card.frontText
    val secondarySideText = if (isReversed) card.frontText else card.backText

    val (statusTitle, statusBg, statusFg) = when (card.status) {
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
        modifier = modifier
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFlip
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (showingBack) {
                MaterialTheme.colorScheme.surfaceVariant
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (showingBack) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline
            }
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (showingBack) {
                        rotationY = 180f
                    }
                }
                .padding(24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showingBack) secondarySideLabel else primarySideLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (showingBack) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Text(
                    text = statusTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusFg,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(statusBg)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Text(
                text = if (showingBack) secondarySideText else primarySideText,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
            )

            Text(
                text = if (showingBack) "Натисніть, щоб повернути назад" else "Натисніть, щоб перевернути",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun EmptyStudyState(
    hasCardsInDeck: Boolean,
    onShowAllCards: () -> Unit,
    onResetProgress: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!hasCardsInDeck) {
            Text(
                text = "У цій колоді поки немає карток",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Поверніться до колоди й додайте картки для тренування.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        } else {
            Text(
                text = "Усі картки в цій колоді вивчено!",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Можна переглянути всі картки знову або скинути прогрес для нового кола.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onShowAllCards) {
                    Text("Показати всі")
                }
                Button(onClick = onResetProgress) {
                    Text("Скинути прогрес")
                }
            }
        }
    }
}
