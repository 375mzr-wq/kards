package com.example.kards.data

import com.example.kards.data.db.CardEntity
import com.example.kards.data.db.CardStatus

data class ParsedCardPair(
    val frontText: String,
    val backText: String
)

object CardTextParser {

    private val lineSeparators = listOf("\t", " — ", " – ", " - ", " : ", "=")

    fun parseText(rawText: String): List<ParsedCardPair> {
        val cleaned = rawText.removePrefix("\uFEFF").trim()
        if (cleaned.isEmpty()) return emptyList()

        val lines = cleaned.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .toList()

        if (lines.isEmpty()) return emptyList()

        val result = mutableListOf<ParsedCardPair>()
        lines.forEachIndexed { index, line ->
            val pair = parseSingleLine(line, isFirstLine = index == 0)
            if (pair != null) {
                result.add(pair)
            }
        }
        return result
    }

    fun toCardEntities(
        rawText: String,
        deckId: Long,
        startPosition: Int = 0
    ): List<CardEntity> {
        return parseText(rawText).mapIndexed { index, pair ->
            CardEntity(
                deckId = deckId,
                frontText = pair.frontText,
                backText = pair.backText,
                status = CardStatus.NEW,
                position = startPosition + index
            )
        }
    }

    private fun parseSingleLine(line: String, isFirstLine: Boolean): ParsedCardPair? {
        for (sep in lineSeparators) {
            val idx = line.indexOf(sep)
            if (idx > 0) {
                val front = line.substring(0, idx).trim()
                val back = line.substring(idx + sep.length).trim()
                if (front.isNotEmpty() && back.isNotEmpty() && !isHeaderPair(front, isFirstLine)) {
                    return ParsedCardPair(front, back)
                }
            }
        }

        val delimiter = if (line.count { it == ';' } > line.count { it == ',' }) ';' else ','
        val csvCols = splitCsvLine(line, delimiter)
        if (csvCols.size >= 2) {
            val front = csvCols[0].trim()
            val back = csvCols[1].trim()
            if (front.isNotEmpty() && back.isNotEmpty() && !isHeaderPair(front, isFirstLine)) {
                return ParsedCardPair(front, back)
            }
        }

        return null
    }

    private fun isHeaderPair(front: String, isFirstLine: Boolean): Boolean {
        if (!isFirstLine) return false
        return front.equals("front", ignoreCase = true) ||
            front.equals("question", ignoreCase = true) ||
            front.equals("питання", ignoreCase = true) ||
            front.equals("слово", ignoreCase = true)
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
}
