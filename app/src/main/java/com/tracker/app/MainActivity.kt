package com.tracker.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tracker.app.notification.AlarmScheduler
import com.tracker.app.ui.PlanViewModel
import com.tracker.app.ui.TrackerViewModelFactory
import com.tracker.app.ui.assistant.AssistantScreen
import com.tracker.app.ui.calendar.CalendarScreen
import com.tracker.app.ui.components.LocalCurrency
import com.tracker.app.ui.garage.GarageScreen
import com.tracker.app.ui.milk.MilkScreen
import com.tracker.app.ui.money.MoneyScreen
import com.tracker.app.ui.more.MoreScreen
import com.tracker.app.ui.rentees.RenteesScreen
import com.tracker.app.ui.settings.SettingsScreen
import com.tracker.app.ui.theme.TrackerTheme
import com.tracker.app.ui.today.TodayScreen
import kotlinx.coroutines.launch

/** The bottom bar. Milk, rentees, garage and settings are opened from "More". */
private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    TODAY("today", "Today", Icons.Filled.Home),
    CALENDAR("calendar", "Calendar", Icons.Filled.CalendarMonth),
    ASSISTANT("assistant", "Assistant", Icons.Filled.AutoAwesome),
    MONEY("money", "Money", Icons.Filled.AccountBalanceWallet),
    MORE("more", "More", Icons.Filled.Menu)
}

class MainActivity : ComponentActivity() {

    private val requestNotifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* no-op: user's choice either way */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val app = application as TrackerApplication

        setContent {
            TrackerApp(app)
        }
    }

    override fun onResume() {
        super.onResume()
        // Runs every time the app comes to the foreground, so a new month's rent rollover
        // happens even if the app was left open, and the daily alarm is always in place.
        val repository = (application as TrackerApplication).repository
        lifecycleScope.launch {
            repository.runStartupMaintenance()
            AlarmScheduler.reschedule(this@MainActivity, repository.prefs)
            (application as TrackerApplication).alarms.update()
        }
    }
}

@Composable
private fun TrackerApp(app: TrackerApplication) {
    val navController = rememberNavController()
    val factory = remember { TrackerViewModelFactory(app) }
    val currency by app.repository.prefs.currencySymbol.collectAsState(initial = "₹")
    val plan: PlanViewModel = viewModel(factory = factory)

    fun openTab(route: String) = navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    CompositionLocalProvider(LocalCurrency provides currency) {
        TrackerTheme {
            Scaffold(
                bottomBar = {
                    NavigationBar {
                        val entry by navController.currentBackStackEntryAsState()
                        val route = entry?.destination?.route
                        val current = Tab.entries.firstOrNull { it.route == route } ?: Tab.MORE
                        Tab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = route != null && tab == current,
                                onClick = {
                                    // From "Milk", a tap on More goes back to the list.
                                    if (tab == current && route != tab.route) navController.popBackStack(tab.route, inclusive = false)
                                    else openTab(tab.route)
                                },
                                icon = { Icon(tab.icon, contentDescription = null) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }
            ) { padding ->
                NavHost(
                    navController = navController,
                    startDestination = Tab.TODAY.route,
                    modifier = Modifier
                        .padding(padding)
                        .consumeWindowInsets(padding)
                ) {
                    composable(Tab.TODAY.route) {
                        TodayScreen(
                            plan,
                            onAsk = { openTab(Tab.ASSISTANT.route) },
                            onMoney = { openTab(Tab.MONEY.route) },
                            onBills = { openTab(Tab.MORE.route) }
                        )
                    }
                    composable(Tab.CALENDAR.route) { CalendarScreen(plan) }
                    composable(Tab.ASSISTANT.route) { AssistantScreen(viewModel(factory = factory)) }
                    composable(Tab.MONEY.route) { MoneyScreen(plan) }
                    composable(Tab.MORE.route) { MoreScreen(plan) { navController.navigate(it) { launchSingleTop = true } } }
                    composable("milk") { MilkScreen(viewModel(factory = factory)) }
                    composable("rentees") { RenteesScreen(viewModel(factory = factory)) }
                    composable("garage") { GarageScreen(viewModel(factory = factory)) }
                    composable("settings") { SettingsScreen(viewModel(factory = factory)) }
                }
            }
        }
    }
}
