package dev.tripmory.ui

import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import dev.tripmory.R
import dev.tripmory.feature.collections.CollectionDetailRoute
import dev.tripmory.feature.collections.CollectionsRoute
import dev.tripmory.feature.insights.InsightsRoute
import dev.tripmory.feature.map.MapRoute
import dev.tripmory.feature.moments.MomentsRoute
import dev.tripmory.feature.review.YearReviewRoute
import dev.tripmory.feature.settings.SettingsRoute
import dev.tripmory.feature.trips.TripDetailRoute
import dev.tripmory.feature.trips.TripsRoute
import dev.tripmory.ui.components.CollectionsTabIcon
import dev.tripmory.ui.components.FloatingIconButton
import dev.tripmory.ui.components.CollectionsTabSelectedIcon
import dev.tripmory.ui.components.FootprintTabIcon
import dev.tripmory.ui.components.GlassBackdrop
import dev.tripmory.ui.components.GlassTabBarDefaults
import dev.tripmory.ui.components.SettingsTabIcon
import dev.tripmory.ui.components.SummaryTabIcon
import dev.tripmory.ui.components.SummaryTabSelectedIcon
import dev.tripmory.ui.components.TripsTabIcon
import dev.tripmory.ui.components.rememberGlassHazeStyle
import dev.tripmory.ui.theme.GlassBorderBottomDark
import dev.tripmory.ui.theme.GlassBorderBottomLight
import dev.tripmory.ui.theme.GlassBorderTopDark
import dev.tripmory.ui.theme.GlassBorderTopLight
import dev.tripmory.ui.theme.GlassShadowDark
import dev.tripmory.ui.theme.GlassShadowLight

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDestination("trips", R.string.nav_trips, TripsTabIcon, Icons.Filled.Home),
    TopLevelDestination(
        "collections",
        R.string.nav_collections,
        CollectionsTabIcon,
        CollectionsTabSelectedIcon,
    ),
    TopLevelDestination("map", R.string.nav_map, FootprintTabIcon, Icons.Filled.Place),
    TopLevelDestination("insights", R.string.nav_insights, SummaryTabIcon, SummaryTabSelectedIcon),
    TopLevelDestination("settings", R.string.nav_settings, SettingsTabIcon, Icons.Filled.Settings),
)

@Composable
fun TripmoryApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentTripId = backStackEntry?.arguments?.getString("tripId")
    val selectedTopLevelRoute = when {
        currentRoute == null -> null
        currentRoute == "trips" -> "trips"
        currentRoute == "collections" -> "collections"
        currentRoute.startsWith("map") -> "map"
        currentRoute == "insights" -> "insights"
        currentRoute == "settings" -> "settings"
        else -> null
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val showBottomBar = selectedTopLevelRoute != null

    // Haze source and the floating bar must live as siblings in the same Box:
    // the content layer is recorded first, then the bar blurs whatever is behind it.
    val hazeState = remember { HazeState() }
    val glassStyle = rememberGlassHazeStyle()
    val navigationBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Content layer: full-screen so lists and cards scroll *underneath* the
        // floating bar, while pages add their own bottom content clearance.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = hazeState),
        ) {
            GlassBackdrop(modifier = Modifier.fillMaxSize())
            NavHost(
                navController = navController,
                startDestination = "trips",
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars),
                // Keep taps/navigation immediate: Navigation Compose's default
                // fade transition adds a noticeable delay on every button tap.
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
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
                    route = "moments/{tripId}",
                    arguments = listOf(
                        navArgument("tripId") { type = NavType.StringType },
                    ),
                ) {
                    MomentsRoute(
                        onOpenSettings = { navController.navigate("settings") },
                    )
                }
                composable("collections") {
                    CollectionsRoute(
                        onOpenCollection = { categoryId ->
                            navController.navigate("collections/$categoryId")
                        },
                    )
                }
                composable("insights") {
                    InsightsRoute(
                        onOpenSettings = { navController.navigate("settings") },
                        onOpenYearReview = { year -> navController.navigate("review/$year") },
                    )
                }
                composable(
                    route = "review/{year}",
                    arguments = listOf(
                        navArgument("year") { type = NavType.IntType },
                    ),
                ) {
                    YearReviewRoute()
                }
                composable(
                    route = "collections/{categoryId}",
                    arguments = listOf(
                        navArgument("categoryId") { type = NavType.StringType },
                    ),
                ) {
                    CollectionDetailRoute()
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

        // Snackbar floats above the tab bar so it can never be hidden behind it.
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = GlassTabBarDefaults.horizontalMargin)
                .padding(
                    bottom = navigationBarBottom +
                        if (showBottomBar) {
                            GlassTabBarDefaults.snackbarClearance
                        } else {
                            GlassTabBarDefaults.snackbarClearanceWithoutBar
                        },
                ),
        )

        // Fixed floating glass back button for trip detail: stays pinned while the
        // timeline scrolls underneath; semi-transparent blur comes from Haze.
        if (currentRoute?.startsWith("trip/") == true ||
            currentRoute?.startsWith("collections/") == true ||
            currentRoute?.startsWith("moments/") == true ||
            currentRoute?.startsWith("review/") == true ||
            currentRoute?.startsWith("map") == true
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = 20.dp, top = 8.dp)
                    .size(44.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.16f),
                        spotColor = Color.Black.copy(alpha = 0.18f),
                    )
                    .clip(CircleShape)
                    .hazeChild(state = hazeState, style = glassStyle)
                    .border(
                        width = 1.dp,
                        color = if (isSystemInDarkTheme()) {
                            GlassBorderTopDark
                        } else {
                            GlassBorderTopLight
                        },
                        shape = CircleShape,
                    )
                    .clickable(role = Role.Button) { navController.popBackStack() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.trip_detail_back),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Entry to Moments copy, pinned top-right on a trip detail page.
        if (currentRoute?.startsWith("trip/") == true && currentTripId != null) {
            FloatingIconButton(
                icon = Icons.Filled.Edit,
                contentDescription = stringResource(R.string.moments_entry),
                onClick = { navController.navigate("moments/$currentTripId") },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(end = 20.dp, top = 8.dp),
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }

        if (showBottomBar) {
            GlassTabBar(
                currentRoute = selectedTopLevelRoute,
                onSelect = { route ->
                    if (route == "trips") {
                        // "行程" is the start destination. Popping to it directly
                        // is more reliable than restoreState after returning from
                        // a deep map/trip stack; if it is not on the stack, navigate.
                        val popped = runCatching {
                            navController.popBackStack("trips", inclusive = false)
                        }.getOrDefault(false)
                        if (!popped) {
                            navController.navigate("trips") {
                                launchSingleTop = true
                            }
                        }
                    } else {
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                hazeState = hazeState,
                glassStyle = glassStyle,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = GlassTabBarDefaults.horizontalMargin)
                    .padding(bottom = navigationBarBottom + GlassTabBarDefaults.bottomGap),
            )
        }
    }
}

/**
 * Floating Liquid Glass style tab bar: a rounded capsule inset from the screen
 * edges that floats above the content instead of a full-width opaque bar. The
 * capsule itself is just a Haze child (no background), with a soft shadow and a
 * specular edge highlight. The selected tab gets a subtle blue-tinted capsule
 * plus a filled blue icon; the bar is intentionally icon-only (labels remain
 * as accessibility content descriptions).
 */
@Composable
private fun GlassTabBar(
    currentRoute: String?,
    onSelect: (String) -> Unit,
    hazeState: HazeState,
    glassStyle: HazeStyle,
    modifier: Modifier = Modifier,
) {
    val dark = isSystemInDarkTheme()
    val shape = RoundedCornerShape(percent = 50)
    val borderBrush = Brush.verticalGradient(
        colors = if (dark) {
            listOf(GlassBorderTopDark, GlassBorderBottomDark)
        } else {
            listOf(GlassBorderTopLight, GlassBorderBottomLight)
        },
    )
    val shadowColor = if (dark) GlassShadowDark else GlassShadowLight
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(GlassTabBarDefaults.tabBarHeight)
            .shadow(
                elevation = 18.dp,
                shape = shape,
                clip = false,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            )
            .clip(shape)
            .hazeChild(state = hazeState, style = glassStyle)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        topLevelDestinations.forEach { destination ->
            val selected = currentRoute == destination.route
            val tint = if (selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Color.Transparent)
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
                    contentDescription = stringResource(destination.labelRes),
                    tint = tint,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
