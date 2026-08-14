package com.tracker.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tracker.app.notification.AlarmScheduler
import com.tracker.app.ui.TrackerViewModelFactory
import com.tracker.app.ui.garage.GarageScreen
import com.tracker.app.ui.garage.GarageViewModel
import com.tracker.app.ui.home.HomeScreen
import com.tracker.app.ui.home.HomeViewModel
import com.tracker.app.ui.milk.MilkScreen
import com.tracker.app.ui.milk.MilkViewModel
import com.tracker.app.ui.rentees.RenteeViewModel
import com.tracker.app.ui.rentees.RenteesScreen
import com.tracker.app.ui.settings.SettingsScreen
import com.tracker.app.ui.settings.SettingsViewModel
import com.tracker.app.ui.theme.TrackerTheme
import kotlinx.coroutines.flow.first

private sealed class Screen(val route: String, val label: String) {
    object Home : Screen("home", "Home")
    object Milk : Screen("milk", "Milk")
    object Rentees : Screen("rentees", "Rentees")
    object Garage : Screen("garage", "Garage")
    object Settings : Screen("settings", "Settings")
}

class MainActivity : ComponentActivity() {

    private val requestNotifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* no-op: user's choice either way */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val app = application as TrackerApplication

        setContent {
            TrackerTheme {
                TrackerApp(app)
            }
        }
    }
}

@Composable
private fun TrackerApp(app: TrackerApplication) {
    val navController = rememberNavController()
    val factory = TrackerViewModelFactory(app.repository)
    val context = androidx.compose.ui.platform.LocalContext.current

    // Make sure the daily alarm is (re)scheduled using the saved time whenever the app opens.
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val hour = app.repository.prefs.notifHour.first()
        val minute = app.repository.prefs.notifMinute.first()
        AlarmScheduler.schedule(context, hour, minute)
    }

    val items = listOf(Screen.Home, Screen.Milk, Screen.Rentees, Screen.Garage, Screen.Settings)

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                items.forEach { screen ->
                    val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(iconFor(screen), contentDescription = screen.label) },
                        label = { Text(screen.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(Screen.Home.route) {
                val vm: HomeViewModel = viewModel(factory = factory)
                HomeScreen(vm)
            }
            composable(Screen.Milk.route) {
                val vm: MilkViewModel = viewModel(factory = factory)
                MilkScreen(vm)
            }
            composable(Screen.Rentees.route) {
                val vm: RenteeViewModel = viewModel(factory = factory)
                RenteesScreen(vm)
            }
            composable(Screen.Garage.route) {
                val vm: GarageViewModel = viewModel(factory = factory)
                GarageScreen(vm)
            }
            composable(Screen.Settings.route) {
                val vm: SettingsViewModel = viewModel(factory = factory)
                SettingsScreen(vm)
            }
        }
    }
}

private fun iconFor(screen: Screen) = when (screen) {
    Screen.Home -> Icons.Filled.Home
    Screen.Milk -> Icons.Filled.LocalShipping
    Screen.Rentees -> Icons.Filled.People
    Screen.Garage -> Icons.Filled.Warehouse
    Screen.Settings -> Icons.Filled.Settings
}
