package com.nyp.scaffoldingapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.annotation.DrawableRes
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nyp.scaffoldingapp.ui.pages.playlist.PlaylistScreen
import com.nyp.scaffoldingapp.ui.pages.*
import com.nyp.scaffoldingapp.ui.pages.settings.SettingsScreen
import com.nyp.scaffoldingapp.ui.pages.settings.SettingsViewModel
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme
import kotlin.time.Duration

/**
 * The four bottom tabs. An enum keeps the list in one place — add a tab here
 * and the navigation bar updates itself.
 */

enum class Tab(val label: String, @DrawableRes val icon: Int) {
    PAGE1("Homepage", R.drawable.ic_home),
    PAGE2("Search", R.drawable.ic_search),
    PAGE3("Details", R.drawable.ic_musicnote),
    PAGE4 ("Playlist", R.drawable.ic_star),
    PAGE5 ("Settings", R.drawable.ic_star)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AudioPlayer.init(applicationContext)
        setContent {
            val settingsVm: SettingsViewModel = viewModel()
            LaunchedEffect(settingsVm.crossfade) {
                AudioPlayer.crossfadeSec = settingsVm.crossfade.toInt()
            }
            ScaffoldingTheme (darkTheme = settingsVm.darkMode) {
                AppScaffold()
            }
        }
    }
}

@Composable
fun AppScaffold() {
    // rememberSaveable, not remember: the selected tab must survive a rotation.
    var selectedTab by rememberSaveable { mutableStateOf(Tab.PAGE1) }
    var previousTab by rememberSaveable { mutableStateOf(Tab.PAGE1) } // To track the prev page for song detail's arrow back button
    var selectedSongId by rememberSaveable { mutableIntStateOf(-1) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = {
                            // Save the current selected tab if selected tab is not the same one
                            if (tab != selectedTab) previousTab = selectedTab
                            selectedTab = tab
                        },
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
                Tab.PAGE1 -> HomeScreen()
                Tab.PAGE2 -> SearchPage(
                    onSongClick = {songId ->
                        selectedSongId = songId
                        previousTab = selectedTab // Save the previous tab (search page)
                        selectedTab = Tab.PAGE3
                    }
                )
                Tab.PAGE3 -> SongDetailPage(songId = selectedSongId,
                                            onBack = { selectedTab = previousTab } // Currently going back to search page only
                )
                Tab.PAGE4 -> PlaylistScreen()
                Tab.PAGE5 -> SettingsScreen()
            }
        }
    }
}
