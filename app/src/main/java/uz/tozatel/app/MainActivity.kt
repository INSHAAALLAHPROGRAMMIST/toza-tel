package uz.tozatel.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import uz.tozatel.app.ui.AppsScreen
import uz.tozatel.app.ui.BigFilesScreen
import uz.tozatel.app.ui.CleanScreen
import uz.tozatel.app.ui.HomeScreen
import uz.tozatel.app.ui.TozaTheme

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TozaTheme {
                val model: MainViewModel = viewModel()
                var tab by rememberSaveable { mutableIntStateOf(0) }
                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.refresh() }
                BackHandler(enabled = tab != 0) { tab = 0 }

                val tabs = listOf(
                    "Bosh sahifa" to Icons.Filled.Home,
                    "Tozalash" to Icons.Filled.Delete,
                    "Dasturlar" to Icons.AutoMirrored.Filled.List,
                    "Katta fayllar" to Icons.Filled.Search,
                )
                Scaffold(
                    topBar = { TopAppBar(title = { Text("TozaTel", fontWeight = FontWeight.Bold) }) },
                    bottomBar = {
                        NavigationBar {
                            tabs.forEachIndexed { index, (title, icon) ->
                                NavigationBarItem(
                                    selected = tab == index,
                                    onClick = { model.clearMessage(); tab = index },
                                    icon = { Icon(icon, contentDescription = null) },
                                    label = { Text(title, maxLines = 1) },
                                )
                            }
                        }
                    },
                ) { padding ->
                    Box(Modifier.padding(padding)) {
                        when (tab) {
                            0 -> HomeScreen(model, openCleaner = { tab = 1 })
                            1 -> CleanScreen(model)
                            2 -> AppsScreen(model)
                            else -> BigFilesScreen(model)
                        }
                    }
                }
            }
        }
    }
}
