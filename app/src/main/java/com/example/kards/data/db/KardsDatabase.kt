package com.example.kards.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Dao
interface DeckDao {
    @Query("SELECT * FROM decks ORDER BY sortOrder ASC, id ASC")
    fun observeDecks(): Flow<List<DeckEntity>>

    @Query("SELECT * FROM decks ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllDecksOnce(): List<DeckEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeck(deck: DeckEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDecks(decks: List<DeckEntity>): List<Long>

    @Update
    suspend fun updateDeck(deck: DeckEntity)

    @Delete
    suspend fun deleteDeck(deck: DeckEntity)
}

@Dao
interface CardDao {
    @Query("SELECT * FROM cards WHERE deckId = :deckId ORDER BY position ASC, id ASC")
    fun observeCardsForDeck(deckId: Long): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards ORDER BY deckId ASC, position ASC, id ASC")
    suspend fun getAllCardsOnce(): List<CardEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: CardEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCards(cards: List<CardEntity>)

    @Update
    suspend fun updateCard(card: CardEntity)

    @Delete
    suspend fun deleteCard(card: CardEntity)

    @Query("UPDATE cards SET status = :status WHERE id = :cardId")
    suspend fun updateCardStatus(cardId: Long, status: String)

    @Query("UPDATE cards SET status = :newStatus WHERE deckId = :deckId")
    suspend fun resetDeckProgress(deckId: Long, newStatus: String = CardStatus.NEW)
}

@Database(
    entities = [DeckEntity::class, CardEntity::class],
    version = 1,
    exportSchema = false
)
abstract class KardsDatabase : RoomDatabase() {
    abstract fun deckDao(): DeckDao
    abstract fun cardDao(): CardDao

    companion object {
        @Volatile
        private var INSTANCE: KardsDatabase? = null

        fun getInstance(context: Context): KardsDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KardsDatabase::class.java,
                    "kards.db"
                )
                    .addCallback(SeedCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class SeedCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    val deckDao = database.deckDao()
                    val cardDao = database.cardDao()

                    val englishId = deckDao.insertDeck(
                        DeckEntity(
                            title = "Англійська",
                            frontLabel = "Українська",
                            backLabel = "Англійська",
                            sortOrder = 0
                        )
                    )
                    val termsId = deckDao.insertDeck(
                        DeckEntity(
                            title = "Терміни",
                            frontLabel = "Поняття",
                            backLabel = "Визначення",
                            sortOrder = 1
                        )
                    )

                    cardDao.insertCards(
                        listOf(
                            CardEntity(
                                deckId = englishId,
                                frontText = "Наполегливість",
                                backText = "Persistence",
                                status = CardStatus.NEW,
                                position = 0
                            ),
                            CardEntity(
                                deckId = englishId,
                                frontText = "Прийняти рішення",
                                backText = "Make a decision",
                                status = CardStatus.NEW,
                                position = 1
                            ),
                            CardEntity(
                                deckId = termsId,
                                frontText = "Інкапсуляція",
                                backText = "Приховування внутрішньої реалізації та надання чіткого інтерфейсу",
                                status = CardStatus.NEW,
                                position = 0
                            )
                        )
                    )
                }
            }
        }
    }
}
