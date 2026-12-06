package com.example.teammate.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.*
import com.example.teammate.state.TeamMateState
import com.example.teammate.ui.auth.AuthRepository
import com.example.teammate.ui.auth.LoginScreen
import com.example.teammate.ui.auth.RegisterScreen
import com.example.teammate.ui.calendar.CalendarScreen
import com.example.teammate.ui.dashboard.DashboardScreen
import com.example.teammate.ui.onboarding.OnboardingScreen
import com.example.teammate.ui.profile.ProfileRoute
import com.example.teammate.ui.projects.ProjectsScreen
import com.example.teammate.ui.team.TeamScreen
import com.example.teammate.ui.theme.CardWhite
import com.example.teammate.ui.theme.PrimaryGreen
import com.example.teammate.ui.theme.TextSecondary

sealed class Screen(val route: String, val title: String = "", val icon: ImageVector? = null) {
    object Onboarding : Screen("onboarding")
    object Login : Screen("login")
    object Register : Screen("register")
    object Dashboard : Screen("dashboard", "Dashboard", Icons.Default.Home)
    object Projects : Screen("projects", "Projects", Icons.Default.Folder)
    object Calendar : Screen("calendar", "Calendar", Icons.Default.CalendarToday)
    object Team : Screen("team", "Team", Icons.Default.Groups)
    object Profile : Screen("profile", "Profile", Icons.Default.Person)
}

// Cinematic 850ms duration for Hero Shared Element animations
const val HeroTransitionDuration = 850

@OptIn(ExperimentalSharedTransitionApi::class)
val HeroBoundsTransform = BoundsTransform { _, _ ->
    tween(
        durationMillis = HeroTransitionDuration,
        easing = FastOutSlowInEasing
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    val authRepository = remember { AuthRepository() }
    val startDestination = remember {
        if (authRepository.isLoggedIn) Screen.Dashboard.route else Screen.Onboarding.route
    }

    LaunchedEffect(Unit) {
        if (authRepository.isLoggedIn) {
            runCatching { authRepository.loadCurrentProfile() }
                .getOrNull()
                ?.let { TeamMateState.currentUser.value = it }
            TeamMateState.startFirestoreSync()
        }
    }

    val bottomNavItems = listOf(
        Screen.Dashboard,
        Screen.Projects,
        Screen.Calendar,
        Screen.Team,
        Screen.Profile
    )
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val shouldShowBottomBar = bottomNavItems.any { it.route == currentRoute }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(Screen.Dashboard.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            if (shouldShowBottomBar) {
                NavigationBar(
                    containerColor = CardWhite,
                    tonalElevation = 0.dp
                ) {
                    bottomNavItems.forEach { screen ->
                        val isSelected = currentRoute == screen.route
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { navigateToTab(screen.route) },
                            alwaysShowLabel = true,
                            icon = {
                                screen.icon?.let { iconVector ->
                                    Icon(
                                        imageVector = iconVector,
                                        contentDescription = screen.title
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = screen.title,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PrimaryGreen,
                                selectedTextColor = PrimaryGreen,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                                indicatorColor = PrimaryGreen.copy(alpha = 0.14f)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        SharedTransitionLayout {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.padding(if (shouldShowBottomBar) innerPadding else PaddingValues()),
                enterTransition = {
                    fadeIn(
                        animationSpec = tween(
                            durationMillis = HeroTransitionDuration,
                            easing = FastOutSlowInEasing
                        )
                    ) + slideInHorizontally(
                        initialOffsetX = { 200 },
                        animationSpec = tween(
                            durationMillis = HeroTransitionDuration,
                            easing = FastOutSlowInEasing
                        )
                    )
                },
                exitTransition = {
                    fadeOut(
                        animationSpec = tween(
                            durationMillis = HeroTransitionDuration,
                            easing = FastOutSlowInEasing
                        )
                    ) + slideOutHorizontally(
                        targetOffsetX = { -200 },
                        animationSpec = tween(
                            durationMillis = HeroTransitionDuration,
                            easing = FastOutSlowInEasing
                        )
                    )
                },
                popEnterTransition = {
                    fadeIn(
                        animationSpec = tween(
                            durationMillis = HeroTransitionDuration,
                            easing = FastOutSlowInEasing
                        )
                    ) + slideInHorizontally(
                        initialOffsetX = { -200 },
                        animationSpec = tween(
                            durationMillis = HeroTransitionDuration,
                            easing = FastOutSlowInEasing
                        )
                    )
                },
                popExitTransition = {
                    fadeOut(
                        animationSpec = tween(
                            durationMillis = HeroTransitionDuration,
                            easing = FastOutSlowInEasing
                        )
                    ) + slideOutHorizontally(
                        targetOffsetX = { 200 },
                        animationSpec = tween(
                            durationMillis = HeroTransitionDuration,
                            easing = FastOutSlowInEasing
                        )
                    )
                }
            ) {
                composable(Screen.Onboarding.route) {
                    OnboardingScreen(
                        onGetStarted = {
                            navController.navigate(Screen.Login.route)
                        },
                        animatedVisibilityScope = this@composable,
                        sharedTransitionScope = this@SharedTransitionLayout
                    )
                }
                composable(Screen.Login.route) {
                    LoginScreen(
                        onNavigateBack = {
                            navController.popBackStack()
                        },
                        onLoginSuccess = {
                            navController.navigate(Screen.Dashboard.route) {
                                popUpTo(Screen.Onboarding.route) { inclusive = true }
                            }
                        },
                        onCreateAccount = {
                            navController.navigate(Screen.Register.route)
                        },
                        animatedVisibilityScope = this@composable,
                        sharedTransitionScope = this@SharedTransitionLayout
                    )
                }
                composable(Screen.Register.route) {
                    RegisterScreen(
                        onNavigateBack = {
                            navController.popBackStack()
                        },
                        onRegisterSuccess = {
                            navController.navigate(Screen.Dashboard.route) {
                                popUpTo(Screen.Onboarding.route) { inclusive = true }
                            }
                        },
                        onNavigateToLogin = {
                            navController.popBackStack()
                        },
                        animatedVisibilityScope = this@composable,
                        sharedTransitionScope = this@SharedTransitionLayout
                    )
                }
                composable(Screen.Dashboard.route) {
                    DashboardScreen(
                        onSeeAllDeadlinesClick = {
                            navigateToTab(Screen.Calendar.route)
                        }
                    )
                }
                composable(Screen.Projects.route) { ProjectsScreen() }
                composable(Screen.Calendar.route) { CalendarScreen() }
                composable(Screen.Team.route) { TeamScreen() }
                composable(Screen.Profile.route) {
                    ProfileRoute(
                        onSignOut = {
                            TeamMateState.logout()
                            navController.navigate(Screen.Onboarding.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }
            }
        }
    }
}