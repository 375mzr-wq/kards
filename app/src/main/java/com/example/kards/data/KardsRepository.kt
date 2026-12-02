package com.example.kards.data

import com.example.kards.data.db.CardDao
import com.example.kards.data.db.CardEntity
import com.example.kards.data.db.CardStatus
import com.example.kards.data.db.DeckDao
import com.example.kards.data.db.DeckEntity
import kotlinx.coroutines.flow.Flow

class KardsRepository(
    private val deckDao: DeckDao,
    private val cardDao: CardDao
) {
    fun observeDecks(): Flow<List<DeckEntity>> = deckDao.observeDecks()

    fun observeCards(deckId: Long): Flow<List<CardEntity>> = cardDao.observeCardsForDeck(deckId)

    suspend fun addDeck(
        title: String,
        frontLabel: String = "Питання",
        backLabel: String = "Відповідь"
    ): Long {
        val currentCount = deckDao.getAllDecksOnce().size
        return deckDao.insertDeck(
            DeckEntity(
                title = title.trim(),
                frontLabel = frontLabel.trim().ifEmpty { "Питання" },
                backLabel = backLabel.trim().ifEmpty { "Відповідь" },
                sortOrder = currentCount
            )
        )
    }

    suspend fun updateDeck(deck: DeckEntity) {
        deckDao.updateDeck(
            deck.copy(
                title = deck.title.trim(),
                frontLabel = deck.frontLabel.trim().ifEmpty { "Питання" },
                backLabel = deck.backLabel.trim().ifEmpty { "Відповідь" }
            )
        )
    }

    suspend fun deleteDeck(deck: DeckEntity) = deckDao.deleteDeck(deck)

    suspend fun addCard(deckId: Long, frontText: String, backText: String): Long {
        return cardDao.insertCard(
            CardEntity(
                deckId = deckId,
                frontText = frontText.trim(),
                backText = backText.trim(),
                status = CardStatus.NEW
            )
        )
    }

    suspend fun addCards(cards: List<CardEntity>) = cardDao.insertCards(cards)

    suspend fun updateCard(card: CardEntity) = cardDao.updateCard(card)

    suspend fun deleteCard(card: CardEntity) = cardDao.deleteCard(card)

    suspend fun setCardStatus(cardId: Long, status: String) = cardDao.updateCardStatus(cardId, status)

    suspend fun resetDeckProgress(deckId: Long) = cardDao.resetDeckProgress(deckId, CardStatus.NEW)

    suspend fun getAllDecks(): List<DeckEntity> = deckDao.getAllDecksOnce()

    suspend fun getAllCards(): List<CardEntity> = cardDao.getAllCardsOnce()
}
