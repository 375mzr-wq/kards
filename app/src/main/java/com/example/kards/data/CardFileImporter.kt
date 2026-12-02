package com.example.kards.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.kards.data.db.CardEntity
import com.example.kards.data.db.CardStatus
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

data class ParsedCardPair(
    val frontText: String,
    val backText: String
)

object CardFileImporter {

    fun importFromUri(context: Context, uri: Uri, deckId: Long): List<CardEntity> {
        val rawText = context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        }?.removePrefix("\uFEFF").orEmpty()

        if (rawText.isBlank()) return emptyList()

        val fileName = resolveFileName(context, uri).lowercase()
        val pairs = when {
            fileName.endsWith(".json") || rawText.trimStart().startsWith("{") || rawText.trimStart().startsWith("[") -> {
                parseJson(rawText)
            }
            fileName.endsWith(".csv") -> {
                parseCsv(rawText)
            }
            else -> {
                parseTxt(rawText)
            }
        }

        return pairs.mapIndexed { index, pair ->
            CardEntity(
                deckId = deckId,
                frontText = pair.frontText,
                backText = pair.backText,
                status = CardStatus.NEW,
                position = index
            )
        }
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) {
                    return cursor.getString(index).orEmpty()
                }
            }
        }
        return uri.lastPathSegment.orEmpty()
    }

    private fun parseTxt(text: String): List<ParsedCardPair> {
        val result = mutableListOf<ParsedCardPair>()
        val separators = listOf("\t", " — ", " – ", " - ", ";", " : ", "=")

        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue

            var matchedPair: ParsedCardPair? = null
            for (sep in separators) {
                val idx = line.indexOf(sep)
                if (idx > 0) {
                    val front = line.substring(0, idx).trim()
                    val back = line.substring(idx + sep.length).trim()
                    if (front.isNotEmpty() && back.isNotEmpty()) {
                        matchedPair = ParsedCardPair(front, back)
                        break
                    }
                }
            }

            if (matchedPair != null) {
                result.add(matchedPair)
            }
        }
        return result
    }

    private fun parseCsv(text: String): List<ParsedCardPair> {
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.isEmpty()) return emptyList()

        val delimiter = if (lines.first().count { it == ';' } > lines.first().count { it == ',' }) ';' else ','
        val result = mutableListOf<ParsedCardPair>()

        lines.forEachIndexed { index, line ->
            val columns = splitCsvLine(line, delimiter)
            if (columns.size >= 2) {
                val front = columns[0].trim()
                val back = columns[1].trim()

                val isHeader = index == 0 && (
                    front.equals("front", ignoreCase = true) ||
                        front.equals("question", ignoreCase = true) ||
                        front.equals("питання", ignoreCase = true)
                    )

                if (!isHeader && front.isNotEmpty() && back.isNotEmpty()) {
                    result.add(ParsedCardPair(front, back))
                }
            }
        }
        return result
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val cells = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < line.length) {
            val ch = line[i]
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    current.append('"')
                    i += 2
                    continue
                }
                inQuotes = !inQuotes
            } else if (ch == delimiter && !inQuotes) {
                cells.add(current.toString())
                current.setLength(0)
            } else {
                current.append(ch)
            }
            i++
        }
        cells.add(current.toString())
        return cells
    }

    private fun parseJson(text: String): List<ParsedCardPair> {
        val root = JSONTokener(text.trim()).nextValue()
        val array: JSONArray = when (root) {
            is JSONArray -> root
            is JSONObject -> root.optJSONArray("cards") ?: JSONArray()
            else -> JSONArray()
        }

        val result = mutableListOf<ParsedCardPair>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val front = obj.optString("front").ifBlank {
                obj.optString("frontText").ifBlank {
                    obj.optString("question")
                }
            }.trim()
            val back = obj.optString("back").ifBlank {
                obj.optString("backText").ifBlank {
                    obj.optString("answer")
                }
            }.trim()

            if (front.isNotEmpty() && back.isNotEmpty()) {
                result.add(ParsedCardPair(front, back))
            }
        }
        return result
    }
}
