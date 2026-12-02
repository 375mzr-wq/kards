package com.example.kards.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.kards.data.db.CardEntity
import com.example.kards.data.db.DeckEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object DeckShareManager {

    fun shareDeckJson(
        context: Context,
        deck: DeckEntity,
        cards: List<CardEntity>
    ): Boolean {
        val safeTitle = deck.title
            .lowercase()
            .replace(Regex("[^a-zа-яіїєґ0-9_-]+"), "_")
            .trim('_')
            .ifEmpty { "kards_deck" }

        val shareDir = File(context.cacheDir, "shared_decks").apply { mkdirs() }
        val outFile = File(shareDir, "${safeTitle}_cards.json")

        val cardsArray = JSONArray()
        for (card in cards) {
            cardsArray.put(
                JSONObject().apply {
                    put("front", card.frontText)
                    put("back", card.backText)
                    put("status", card.status)
                    put("position", card.position)
                }
            )
        }

        val payload = JSONObject().apply {
            put("app", "kards")
            put("version", 1)
            put("deckTitle", deck.title)
            put("frontLabel", deck.frontLabel)
            put("backLabel", deck.backLabel)
            put("cards", cardsArray)
        }

        outFile.writeText(payload.toString(2), Charsets.UTF_8)

        val authority = "${context.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, authority, outFile)

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_SUBJECT, "Колода Kards: ${deck.title}")
            putExtra(
                Intent.EXTRA_TEXT,
                "Готові картки для Kards («${deck.title}», ${cards.size} шт.)"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, "Поділитися колодою з друзями").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        return true
    }
}
