package com.tracker.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tracker.app.data.DEFAULT_CURRENCY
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
private enum class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector) {
    TODAY("today", "Today", Icons.Outlined.Home, Icons.Filled.Home),
    CALENDAR("calendar", "Calendar", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    ASSISTANT("assistant", "Assistant", Icons.Outlined.AutoAwesome, Icons.Filled.AutoAwesome),
    MONEY("money", "Money", Icons.Outlined.AccountBalanceWallet, Icons.Filled.AccountBalanceWallet),
    MORE("more", "More", Icons.Outlined.Menu, Icons.Filled.Menu)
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

/** Grows with the phone's text size, but only as far as "Assistant" fits into a fifth of the screen. */
@Composable
private fun TabLabel(text: String) {
    val density = LocalDensity.current
    val room = (LocalConfiguration.current.screenWidthDp - 32) / 5f
    CompositionLocalProvider(LocalDensity provides Density(density.density, minOf(density.fontScale, room / 54f))) {
        Text(text, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun TrackerApp(app: TrackerApplication) {
    val navController = rememberNavController()
    val factory = remember { TrackerViewModelFactory(app) }
    val currency by app.repository.prefs.currencySymbol.collectAsState(initial = DEFAULT_CURRENCY)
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
                    Column {
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(containerColor = MaterialTheme.colorScheme.background, tonalElevation = 0.dp) {
                            val entry by navController.currentBackStackEntryAsState()
                            val route = entry?.destination?.route
                            val current = Tab.entries.firstOrNull { it.route == route } ?: Tab.MORE
                            Tab.entries.forEach { tab ->
                                val selected = route != null && tab == current
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        // From "Milk", a tap on More goes back to the list.
                                        if (tab == current && route != tab.route) navController.popBackStack(tab.route, inclusive = false)
                                        else openTab(tab.route)
                                    },
                                    icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                                    label = { TabLabel(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = Color.Transparent
                                    )
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                NavHost(
                    navController = navController,
                    startDestination = Tab.TODAY.route,
                    enterTransition = { fadeIn(tween(180)) },
                    exitTransition = { fadeOut(tween(120)) },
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
                    composable("milk") { MilkScreen(viewModel(factory = factory), onBack = { navController.popBackStack() }) }
                    composable("rentees") { RenteesScreen(viewModel(factory = factory), onBack = { navController.popBackStack() }) }
                    composable("garage") { GarageScreen(viewModel(factory = factory), onBack = { navController.popBackStack() }) }
                    composable("settings") { SettingsScreen(viewModel(factory = factory), onBack = { navController.popBackStack() }) }
                }
            }
        }
    }
}
