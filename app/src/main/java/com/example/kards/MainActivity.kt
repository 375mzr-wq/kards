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
import com.example.kards.data.ThemePreferences
import com.example.kards.data.db.DeckEntity
import com.example.kards.data.db.KardsDatabase
import com.example.kards.ui.screens.DeckDetailScreen
import com.example.kards.ui.screens.DecksScreen
import com.example.kards.ui.screens.StudyScreen
import com.example.kards.ui.theme.KardsTheme

private sealed interface AppScreen {
    data object Decks : AppScreen
    data class DeckDetail(val deck: DeckEntity) : AppScreen
    data class Study(val deck: DeckEntity) : AppScreen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val database = KardsDatabase.getInstance(applicationContext)
        val repository = KardsRepository(
            deckDao = database.deckDao(),
            cardDao = database.cardDao()
        )
        val themePreferences = ThemePreferences(applicationContext)

        setContent {
            var isDarkTheme by rememberSaveable {
                mutableStateOf(themePreferences.isDarkTheme(defaultValue = true))
            }
            var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Decks) }

            KardsTheme(darkTheme = isDarkTheme) {
                when (val screen = currentScreen) {
                    is AppScreen.Decks -> {
                        DecksScreen(
                            repository = repository,
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = {
                                val nextTheme = !isDarkTheme
                                isDarkTheme = nextTheme
                                themePreferences.setDarkTheme(nextTheme)
                            },
                            onOpenDeck = { deck ->
                                currentScreen = AppScreen.DeckDetail(deck)
                            },
                            onStudyDeck = { deck ->
                                currentScreen = AppScreen.Study(deck)
                            }
                        )
                    }

                    is AppScreen.DeckDetail -> {
                        BackHandler {
                            currentScreen = AppScreen.Decks
                        }
                        DeckDetailScreen(
                            deck = screen.deck,
                            repository = repository,
                            onBack = { currentScreen = AppScreen.Decks },
                            onStartStudy = { currentScreen = AppScreen.Study(screen.deck) }
                        )
                    }

                    is AppScreen.Study -> {
                        BackHandler {
                            currentScreen = AppScreen.Decks
                        }
                        StudyScreen(
                            deck = screen.deck,
                            repository = repository,
                            onBack = { currentScreen = AppScreen.Decks }
                        )
                    }
                }
            }
        }
    }
}
