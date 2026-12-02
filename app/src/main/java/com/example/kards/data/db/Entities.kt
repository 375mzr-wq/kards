package com.example.kards.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object CardStatus {
    const val NEW = "new"
    const val REPEAT = "repeat"
    const val LEARNED = "learned"
}

@Entity(tableName = "decks")
data class DeckEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val frontLabel: String = "Питання",
    val backLabel: String = "Відповідь",
    val sortOrder: Int = 0
)

@Entity(
    tableName = "cards",
    foreignKeys = [
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("deckId")]
)
data class CardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val deckId: Long,
    val frontText: String,
    val backText: String,
    val status: String = CardStatus.NEW,
    val position: Int = 0
)
