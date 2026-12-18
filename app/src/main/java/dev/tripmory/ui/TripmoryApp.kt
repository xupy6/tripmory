package dev.tripmory.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.tripmory.R
import dev.tripmory.feature.map.MapRoute
import dev.tripmory.feature.settings.SettingsRoute
import dev.tripmory.feature.trips.TripDetailRoute
import dev.tripmory.feature.trips.TripsRoute
import dev.tripmory.ui.components.FootprintTabIcon
import dev.tripmory.ui.components.SettingsTabIcon
import dev.tripmory.ui.components.TripsTabIcon

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDestination("trips", R.string.nav_trips, TripsTabIcon, Icons.Filled.Home),
    TopLevelDestination("map", R.string.nav_map, FootprintTabIcon, Icons.Filled.Place),
    TopLevelDestination("settings", R.string.nav_settings, SettingsTabIcon, Icons.Filled.Settings),
)

@Composable
fun TripmoryApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val selectedTopLevelRoute = when {
        currentRoute == null -> null
        currentRoute == "trips" -> "trips"
        currentRoute.startsWith("map") -> "map"
        currentRoute == "settings" -> "settings"
        else -> null
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val showBottomBar = selectedTopLevelRoute != null

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                IosTabBar(
                    currentRoute = selectedTopLevelRoute,
                    onSelect = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "trips",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            composable("trips") {
                TripsRoute(
                    snackbarHostState = snackbarHostState,
                    onOpenTrip = { tripId -> navController.navigate("trip/$tripId") },
                )
            }
            composable(
                route = "trip/{tripId}",
                arguments = listOf(
                    navArgument("tripId") { type = NavType.StringType },
                ),
            ) {
                TripDetailRoute(
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate("settings") },
                    onOpenPlaceOnMap = { placeGroupId, label ->
                        navController.navigate(
                            "map?focusPlaceGroupId=${Uri.encode(placeGroupId)}" +
                                "&focusLabel=${Uri.encode(label.orEmpty())}",
                        )
                    },
                )
            }
            composable(
                route = "map?focusPlaceGroupId={focusPlaceGroupId}&focusLabel={focusLabel}",
                arguments = listOf(
                    navArgument("focusPlaceGroupId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("focusLabel") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) {
                MapRoute(
                    onOpenSettings = { navController.navigate("settings") },
                )
            }
            composable("settings") {
                SettingsRoute(snackbarHostState = snackbarHostState)
            }
        }
    }
}

/**
 * Clean iOS-style tab bar: white surface, hairline top divider, blue selected
 * state and no Material indicator pill. Navigation bar insets are handled here
 * so the divider stays attached to the bar content.
 */
@Composable
private fun IosTabBar(
    currentRoute: String?,
    onSelect: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        HorizontalDivider(
            thickness = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            topLevelDestinations.forEach { destination ->
                val selected = currentRoute == destination.route
                val tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = { onSelect(destination.route) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (selected) destination.selectedIcon else destination.icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(destination.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = tint,
                    )
                }
            }
        }
    }
}
