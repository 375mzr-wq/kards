package com.example.kards

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.kards.data.KardsRepository
import com.example.kards.data.db.DeckEntity
import com.example.kards.data.db.KardsDatabase
import com.example.kards.ui.screens.DeckDetailScreen
import com.example.kards.ui.screens.DecksScreen
import com.example.kards.ui.theme.KardsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val database = KardsDatabase.getInstance(applicationContext)
        val repository = KardsRepository(
            deckDao = database.deckDao(),
            cardDao = database.cardDao()
        )

        setContent {
            var isDarkTheme by rememberSaveable { mutableStateOf(true) }
            var selectedDeck by remember { mutableStateOf<DeckEntity?>(null) }

            KardsTheme(darkTheme = isDarkTheme) {
                val activeDeck = selectedDeck
                if (activeDeck == null) {
                    DecksScreen(
                        repository = repository,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = { isDarkTheme = !isDarkTheme },
                        onOpenDeck = { deck -> selectedDeck = deck }
                    )
                } else {
                    BackHandler {
                        selectedDeck = null
                    }
                    DeckDetailScreen(
                        deck = activeDeck,
                        repository = repository,
                        onBack = { selectedDeck = null }
                    )
                }
            }
        }
    }
}
