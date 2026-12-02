package com.example.kards.data

import android.content.Context
import android.net.Uri
import com.example.kards.data.db.CardEntity
import com.example.kards.data.db.CardStatus
import com.example.kards.data.db.DeckEntity
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

data class RestoreSummary(
    val decksCount: Int,
    val cardsCount: Int
)

object BackupManager {

    fun exportToUri(
        context: Context,
        uri: Uri,
        decks: List<DeckEntity>,
        cards: List<CardEntity>
    ): Boolean {
        val root = JSONObject().apply {
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())

            val decksArray = JSONArray()
            for (deck in decks) {
                decksArray.put(
                    JSONObject().apply {
                        put("id", deck.id)
                        put("title", deck.title)
                        put("frontLabel", deck.frontLabel)
                        put("backLabel", deck.backLabel)
                        put("sortOrder", deck.sortOrder)
                        put("createdAt", deck.createdAt)
                    }
                )
            }
            put("decks", decksArray)

            val cardsArray = JSONArray()
            for (card in cards) {
                cardsArray.put(
                    JSONObject().apply {
                        put("id", card.id)
                        put("deckId", card.deckId)
                        put("frontText", card.frontText)
                        put("backText", card.backText)
                        put("status", card.status)
                        put("position", card.position)
                        put("updatedAt", card.updatedAt)
                    }
                )
            }
            put("cards", cardsArray)
        }

        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(root.toString(2))
            }
        } ?: return false

        return true
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        repository: KardsRepository
    ): RestoreSummary {
        val rawText = context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        }?.removePrefix("\uFEFF").orEmpty()

        require(rawText.isNotBlank()) { "Порожній файл бекапу" }

        val parsed = JSONTokener(rawText.trim()).nextValue()
        val root = parsed as? JSONObject ?: throw IllegalArgumentException("Некоректний формат JSON")

        val decksArray = root.optJSONArray("decks") ?: JSONArray()
        val cardsArray = root.optJSONArray("cards") ?: JSONArray()

        val oldDeckIdToNewId = mutableMapOf<Long, Long>()
        var restoredDecks = 0

        for (i in 0 until decksArray.length()) {
            val obj = decksArray.optJSONObject(i) ?: continue
            val title = obj.optString("title").trim()
            if (title.isEmpty()) continue

            val oldId = obj.optLong("id", -1L)
            val frontLabel = obj.optString("frontLabel", "Питання").trim().ifEmpty { "Питання" }
            val backLabel = obj.optString("backLabel", "Відповідь").trim().ifEmpty { "Відповідь" }

            val newId = repository.addDeck(
                title = title,
                frontLabel = frontLabel,
                backLabel = backLabel
            )
            restoredDecks++
            if (oldId > 0L) {
                oldDeckIdToNewId[oldId] = newId
            }
        }

        val fallbackDeckId = oldDeckIdToNewId.values.firstOrNull()
        val cardsToInsert = mutableListOf<CardEntity>()

        for (i in 0 until cardsArray.length()) {
            val obj = cardsArray.optJSONObject(i) ?: continue
            val frontText = obj.optString("frontText").ifBlank { obj.optString("front") }.trim()
            val backText = obj.optString("backText").ifBlank { obj.optString("back") }.trim()
            if (frontText.isEmpty() || backText.isEmpty()) continue

            val oldDeckId = obj.optLong("deckId", -1L)
            val targetDeckId = oldDeckIdToNewId[oldDeckId] ?: fallbackDeckId ?: continue

            val rawStatus = obj.optString("status", CardStatus.NEW)
            val validStatus = when (rawStatus) {
                CardStatus.LEARNED, CardStatus.REPEAT, CardStatus.NEW -> rawStatus
                else -> CardStatus.NEW
            }

            cardsToInsert.add(
                CardEntity(
                    deckId = targetDeckId,
                    frontText = frontText,
                    backText = backText,
                    status = validStatus,
                    position = obj.optInt("position", i)
                )
            )
        }

        if (cardsToInsert.isNotEmpty()) {
            repository.addCards(cardsToInsert)
        }

        return RestoreSummary(
            decksCount = restoredDecks,
            cardsCount = cardsToInsert.size
        )
    }
}
