package com.nyp.scaffoldingapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.annotation.DrawableRes
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.nyp.scaffoldingapp.ui.pages.*
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme
import kotlin.time.Duration

/**
 * The four bottom tabs. An enum keeps the list in one place — add a tab here
 * and the navigation bar updates itself.
 */

data class Song(val id: Int, val name: String, val artist: String, val duration: Duration) {

    // Function to determine if a search matches a song
    fun doesMatchSearchQuery(query: String) : Boolean {

        // Form the possible search combinations a song can have
        val matchingCombinations = listOf(
            "$name $artist", // With a space (e.g. song1 artist1)
            "$name$artist", // With no space (e.g. song1artist1)
            "$artist $name",
            "$artist$name"
        )

        // Does the query match any combination specified above?
        return matchingCombinations.any{
            it.contains(query, ignoreCase = true) // ignoreCase means uppercase is treated same as lowercase
        }
    }

    // Works like a static member
    companion object {
        val EMPTY = Song(
            id = -1,
            name = "",
            artist = "",
            duration = Duration.ZERO
        )
    }
}

enum class Tab(val label: String, @DrawableRes val icon: Int) {
    PAGE1("Page 1", R.drawable.ic_home),
    PAGE2("Search", R.drawable.ic_search),
    PAGE3("Page 3", R.drawable.ic_list),
    PAGE4("Page 4", R.drawable.ic_star)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ScaffoldingTheme {
                AppScaffold()
            }
        }
    }
}

@Composable
fun AppScaffold() {
    // rememberSaveable, not remember: the selected tab must survive a rotation.
    var selectedTab by rememberSaveable { mutableStateOf(Tab.PAGE1) }
    var selectedSongId by rememberSaveable { mutableIntStateOf(-1) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = {
                            // Icon() tints the image with the theme colour,
                            // which is what gives you selected / unselected
                            // states for free. Use Image() instead if you
                            // want the picture's own colours.
                            Icon(
                                painter = painterResource(tab.icon),
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        // Use the padding Scaffold gives you, or your content hides behind
        // the navigation bar.
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                Tab.PAGE1 -> Page1()
                Tab.PAGE2 -> SearchPage(
                    onSongClick = {song ->
                        selectedSongId = song
                        selectedTab = Tab.PAGE3
                    }
                )
                Tab.PAGE3 -> SongDetailPage(songId = selectedSongId,
                                            onBack = { selectedTab = Tab.PAGE2 } // Currently going back to search page only
                )
                Tab.PAGE4 -> Page4()
            }
        }
    }
}
