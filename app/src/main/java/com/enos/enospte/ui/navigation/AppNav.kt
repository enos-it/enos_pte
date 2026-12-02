package com.enos.enospte.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.enos.enospte.core.navigation.Routes
import com.enos.enospte.domain.model.UserRole
import com.enos.enospte.session.SessionViewModel
import com.enos.enospte.ui.admin.AdminHistoryRoute
import com.enos.enospte.ui.admin.AdminWoodchipsScreen
import com.enos.enospte.ui.admin.AdminHomeScreen
import com.enos.enospte.ui.admin.AdminUsersScreen
import com.enos.enospte.ui.login.LoginScreen
import com.enos.enospte.ui.dashboard.DashboardScreen
import com.enos.enospte.ui.woodchips.DeliveryFormScreen
import com.enos.enospte.ui.woodchips.SamplingScreen
import com.enos.enospte.ui.woodchips.DryWeighingScreen
import com.enos.enospte.ui.woodchips.WoodchipStore
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.enos.enospte.ui.woodchips.WoodchipsScreen
import com.enos.enospte.ui.woodchips.WoodchipsPlaceholderScreen
import com.enos.enospte.ui.meters.metersGraph
import com.enos.enospte.ui.settings.SettingsScreen
import com.enos.enospte.viewmodel.MainViewModel

@Composable
fun AppNav(sessionVm: SessionViewModel) {
    val nav = rememberNavController()
    val session by sessionVm.session.collectAsState()
    val latestSession = rememberUpdatedState(session)
    val mainVm: MainViewModel = viewModel()
    val context = LocalContext.current
    val chipStore = remember(context) { WoodchipStore(context) }
    var editingDeliveryId by remember { mutableStateOf<String?>(null) }
    var addWeighingOnOpen by remember { mutableStateOf(false) }

    LaunchedEffect(session.isLoggedIn, session.role) {
        val target = when {
            !session.isLoggedIn -> Routes.LOGIN
            session.role == UserRole.ADMIN -> Routes.ADMIN_HOME
            else -> Routes.DASHBOARD
        }

        val current = nav.currentBackStackEntry?.destination?.route

        if (current != target) {
            nav.navigate(target) {
                popUpTo(0)
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = nav,
        startDestination = Routes.LOGIN
    ) {
        composable(Routes.LOGIN) {
            LoginScreen(
                onLoginSuccess = { userProfile ->
                    sessionVm.login(userProfile)
                }
            )
        }

        composable(Routes.DASHBOARD) {
            val userId = session.userId
            val enteredBy = session.enteredBy
            if (!session.isLoggedIn || session.role != UserRole.USER || userId.isNullOrBlank() || enteredBy.isNullOrBlank()) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            DashboardScreen(
                enteredBy = enteredBy,
                onMeters = { nav.navigate(Routes.METER_ENTRY) },
                onWoodchips = { nav.navigate(Routes.WOODCHIPS) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
                onLogout = { sessionVm.logout() }
            )
        }

        composable(Routes.WOODCHIPS) {
            if (!session.isLoggedIn || session.role != UserRole.USER) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            WoodchipsScreen(
                store = chipStore,
                onEdit = { id -> editingDeliveryId = id; addWeighingOnOpen = false; nav.navigate(Routes.WOODCHIPS_NEW) },
                onAddWeighing = { id -> editingDeliveryId = id; addWeighingOnOpen = true; nav.navigate(Routes.WOODCHIPS_NEW) },
                onSampling = { id -> editingDeliveryId = id; nav.navigate(Routes.WOODCHIPS_SAMPLING) },
                onDryWeighing = { id -> editingDeliveryId = id; nav.navigate(Routes.WOODCHIPS_DRY) },
                onBack = { nav.popBackStack() },
                onNewDelivery = { editingDeliveryId = null; addWeighingOnOpen = false; nav.navigate(Routes.WOODCHIPS_NEW) },
                onHistory = { nav.navigate(Routes.WOODCHIPS_HISTORY) },
                enteredBy = session.enteredBy.orEmpty()
            )
        }

        composable(Routes.WOODCHIPS_NEW) {
            if (!session.isLoggedIn || session.role != UserRole.USER) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            DeliveryFormScreen(store = chipStore, deliveryId = editingDeliveryId, enteredBy = session.enteredBy.orEmpty(), onBack = { nav.popBackStack() }, startWithNewWeighing = addWeighingOnOpen)
        }

        composable(Routes.WOODCHIPS_SAMPLING) {
            if (!session.isLoggedIn || session.role != UserRole.USER) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            SamplingScreen(store = chipStore, deliveryId = editingDeliveryId, enteredBy = session.enteredBy.orEmpty(), onBack = { nav.popBackStack() })
        }

        composable(Routes.WOODCHIPS_DRY) {
            if (!session.isLoggedIn || session.role != UserRole.USER) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            DryWeighingScreen(store = chipStore, deliveryId = editingDeliveryId, enteredBy = session.enteredBy.orEmpty(), onBack = { nav.popBackStack() })
        }

        composable(Routes.WOODCHIPS_HISTORY) {
            if (!session.isLoggedIn || session.role != UserRole.USER) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            com.enos.enospte.ui.woodchips.WoodchipsHistoryScreen(store = chipStore, onBack = { nav.popBackStack() }, onEdit = { id -> editingDeliveryId = id; addWeighingOnOpen = false; nav.navigate(Routes.WOODCHIPS_NEW) }, onDryWeighing = { id -> editingDeliveryId = id; nav.navigate(Routes.WOODCHIPS_DRY) }, enteredBy = session.enteredBy.orEmpty())
        }

        metersGraph(
            navController = nav,
            sessionProvider = { latestSession.value },
            sessionVm = sessionVm,
            mainVm = mainVm
        )

        composable(Routes.ADMIN_HOME) {
            val userId = session.userId
            val enteredBy = session.enteredBy

            if (
                !session.isLoggedIn ||
                session.role != UserRole.ADMIN ||
                userId.isNullOrBlank() ||
                enteredBy.isNullOrBlank()
            ) {
                LaunchedEffect(Unit) {
                    sessionVm.logout()
                }
                return@composable
            }

            AdminHomeScreen(
                enteredBy = enteredBy,
                onUsers = { nav.navigate(Routes.ADMIN_USERS) },
                onHistory = { nav.navigate(Routes.ADMIN_HISTORY) },
                onWoodchips = { nav.navigate(Routes.ADMIN_WOODCHIPS) },
                onLogout = { sessionVm.logout() }
            )
        }

        composable(Routes.ADMIN_WOODCHIPS) {
            if (!session.isLoggedIn || session.role != UserRole.ADMIN) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            AdminWoodchipsScreen(store = chipStore, onBack = { nav.popBackStack() })
        }

        composable(Routes.ADMIN_USERS) {
            val userId = session.userId
            val enteredBy = session.enteredBy

            if (
                !session.isLoggedIn ||
                session.role != UserRole.ADMIN ||
                userId.isNullOrBlank() ||
                enteredBy.isNullOrBlank()
            ) {
                LaunchedEffect(Unit) {
                    sessionVm.logout()
                }
                return@composable
            }

            AdminUsersScreen(
                currentUserId = userId,
                currentUserName = enteredBy,
                onBack = { nav.popBackStack() }
            )
        }

        composable(Routes.ADMIN_HISTORY) {
            if (!session.isLoggedIn) {
                LaunchedEffect(Unit) {
                    sessionVm.logout()
                }
                return@composable
            }

            AdminHistoryRoute(
                vm = mainVm,
                onBack = { nav.popBackStack() }
            )
        }

        composable(Routes.SETTINGS) {
            val userId = session.userId
            val enteredBy = session.enteredBy

            if (
                !session.isLoggedIn ||
                session.role != UserRole.USER ||
                userId.isNullOrBlank() ||
                enteredBy.isNullOrBlank()
            ) {
                LaunchedEffect(Unit) {
                    sessionVm.logout()
                }
                return@composable
            }

            com.enos.enospte.ui.theme.EnosBackground {
            SettingsScreen(
                userId = userId,
                enteredBy = enteredBy,
                isAdmin = false,
                showRoutineSettings = true,
                onBack = { nav.popBackStack() },
                onMeterOrder = { routineId ->
                    nav.navigate(Routes.meterOrder(routineId))
                }
            )
            }
        }

    }
}
