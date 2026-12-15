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
import com.enos.enospte.ui.admin.AdminHistoryMode
import com.enos.enospte.ui.admin.AdminWoodchipsScreen
import com.enos.enospte.ui.admin.AdminHomeScreen
import com.enos.enospte.ui.admin.AdminHistoryMenuScreen
import com.enos.enospte.ui.admin.AdminSettingsMenuScreen
import com.enos.enospte.ui.admin.AdminContainerTaresScreen
import com.enos.enospte.ui.admin.AdminUsersScreen
import com.enos.enospte.ui.login.LoginScreen
import com.enos.enospte.ui.dashboard.DashboardScreen
import com.enos.enospte.ui.woodchips.DeliveryFormScreen
import com.enos.enospte.ui.woodchips.SamplingScreen
import com.enos.enospte.ui.woodchips.DryWeighingScreen
import com.enos.enospte.ui.woodchips.WoodchipStore
import com.enos.enospte.ui.inspection.AdminInspectionsScreen
import com.enos.enospte.ui.admin.AdminResetScreen
import com.enos.enospte.ui.inspection.InspectionFormScreen
import com.enos.enospte.ui.inspection.InspectionHomeScreen
import com.enos.enospte.ui.inspection.InspectionOrderScreen
import com.enos.enospte.ui.inspection.InspectionStore
import com.enos.enospte.ui.inspection.InspectionChecklist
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
import com.enos.enospte.viewmodel.SettingsViewModel
import com.enos.enospte.data.network.ReadingApiService
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.enos.enospte.data.source.TestInitialReadings
import com.enos.enospte.ui.meters.MeterReviewScreen
import kotlinx.coroutines.launch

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
    val inspectionStore = remember(context) { InspectionStore(context) }
    var openInspectionId by remember { mutableStateOf<String?>(null) }
    val referenceData by mainVm.referenceData.collectAsState()
    val checklist = remember(referenceData) { referenceData?.inspectionPoints?.let { InspectionChecklist(it) } }
    val referenceError by mainVm.referenceError.collectAsState()
    val referenceLoading by mainVm.referenceLoading.collectAsState()
    val settingsVm: SettingsViewModel = viewModel()
    val serverUrl by settingsVm.serverUrl.collectAsState(initial = ReadingApiService.DEFAULT_BASE_URL)
    var startupUrl by remember(serverUrl) { mutableStateOf(serverUrl) }
    val scope = rememberCoroutineScope()

    if (referenceData == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Za uporabo aplikacije je potreben prenos šifrantov.", textAlign = TextAlign.Center)
            OutlinedTextField(value = startupUrl, onValueChange = { startupUrl = it }, label = { Text("Naslov strežnika") })
            if (referenceLoading) CircularProgressIndicator()
            referenceError?.let { Text(it, textAlign = TextAlign.Center) }
            Button(enabled = !referenceLoading && startupUrl.isNotBlank(), onClick = {
                if (ReadingApiService.normalizeBaseUrl(startupUrl) != ReadingApiService.normalizeBaseUrl(serverUrl)) {
                    settingsVm.setServerUrl(startupUrl, "setup")
                } else {
                    scope.launch { mainVm.refreshReferenceData() }
                }
            }) { Text("Prenesi šifrante") }
        }
        return
    }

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
                onInspection = { nav.navigate(Routes.INSPECTION) },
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
            DeliveryFormScreen(store = chipStore, deliveryId = editingDeliveryId, enteredBy = session.enteredBy.orEmpty(), onBack = { nav.popBackStack() }, startWithNewWeighing = addWeighingOnOpen, suppliers = referenceData!!.chipSuppliers!!.map { it.name!! })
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
            com.enos.enospte.ui.woodchips.WoodchipsHistoryScreen(store = chipStore, onBack = { nav.popBackStack() }, onEdit = { id -> editingDeliveryId = id; addWeighingOnOpen = false; nav.navigate(Routes.WOODCHIPS_NEW) }, onDryWeighing = { id -> editingDeliveryId = id; nav.navigate(Routes.WOODCHIPS_DRY) }, enteredBy = session.enteredBy.orEmpty(), vm = mainVm)
        }

        composable(Routes.INSPECTION) {
            val userId = session.userId
            if (!session.isLoggedIn || session.role != UserRole.USER || userId.isNullOrBlank()) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            InspectionHomeScreen(
                store = inspectionStore,
                userId = userId,
                user = session.enteredBy.orEmpty(),
                vm = mainVm,
                checklist = checklist,
                onOpen = { id -> openInspectionId = id; nav.navigate(Routes.INSPECTION_FORM) },
                onBack = { nav.popBackStack() }
            )
        }

        composable(Routes.INSPECTION_FORM) {
            if (!session.isLoggedIn || session.role != UserRole.USER) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            InspectionFormScreen(store = inspectionStore, uid = openInspectionId, userId = session.userId, user = session.enteredBy.orEmpty(), checklist = checklist, onBack = { nav.popBackStack() })
        }

        composable(Routes.INSPECTION_ORDER) {
            val userId = session.userId
            if (!session.isLoggedIn || session.role != UserRole.USER || userId.isNullOrBlank()) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            InspectionOrderScreen(store = inspectionStore, userId = userId, checklist = checklist, onBack = { nav.popBackStack() })
        }

        composable(Routes.ADMIN_INSPECTIONS) {
            if (!session.isLoggedIn || session.role != UserRole.ADMIN) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            AdminInspectionsScreen(
                store = inspectionStore,
                checklist = checklist,
                onOpen = { id -> openInspectionId = id; nav.navigate(Routes.ADMIN_INSPECTION_FORM) },
                onBack = { nav.popBackStack() }
            )
        }

        composable(Routes.ADMIN_INSPECTION_FORM) {
            if (!session.isLoggedIn || session.role != UserRole.ADMIN) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            // Admin lahko ureja ali izbriše katerikoli obhod.
            InspectionFormScreen(store = inspectionStore, uid = openInspectionId, userId = session.userId, user = session.enteredBy ?: "Admin", checklist = checklist, isAdmin = true, onBack = { nav.popBackStack() })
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
                onHistory = { nav.navigate(Routes.ADMIN_HISTORY_MENU) },
                onSettings = { nav.navigate(Routes.ADMIN_SETTINGS_MENU) },
                onLogout = { sessionVm.logout() }
            )
        }

        composable(Routes.ADMIN_HISTORY_MENU) {
            if (!session.isLoggedIn || session.role != UserRole.ADMIN) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            AdminHistoryMenuScreen(
                onEvents = { nav.navigate(Routes.ADMIN_EVENTS) },
                onMeters = { nav.navigate(Routes.ADMIN_HISTORY) },
                onWoodchips = { nav.navigate(Routes.ADMIN_WOODCHIPS) },
                onInspections = { nav.navigate(Routes.ADMIN_INSPECTIONS) },
                onBack = { nav.popBackStack() }
            )
        }

        composable(Routes.ADMIN_SETTINGS_MENU) {
            if (!session.isLoggedIn || session.role != UserRole.ADMIN) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            var referenceMessage by remember { mutableStateOf("Osveži podatke s strežnika") }
            AdminSettingsMenuScreen(
                enteredBy = session.enteredBy ?: "Admin",
                onInitialReadings = { nav.navigate(Routes.ADMIN_INITIAL_READINGS) },
                onContainerTares = { nav.navigate(Routes.ADMIN_CONTAINER_TARES) },
                onReset = { nav.navigate(Routes.ADMIN_RESET) },
                onBack = { nav.popBackStack() },
                referenceMessage = referenceMessage,
                onRefreshReferenceData = {
                    if (!referenceLoading) scope.launch {
                        referenceMessage = "Prenašanje šifrantov..."
                        val result = mainVm.refreshReferenceData()
                        referenceMessage = result.exceptionOrNull()?.message ?: "Šifranti so uspešno preneseni."
                    }
                }
            )
        }

        composable(Routes.ADMIN_RESET) {
            if (!session.isLoggedIn || session.role != UserRole.ADMIN) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            AdminResetScreen(
                adminUserId = session.userId.orEmpty(),
                adminName = session.enteredBy ?: "Admin",
                onBack = { nav.popBackStack() }
            )
        }

        composable(Routes.ADMIN_CONTAINER_TARES) {
            if (!session.isLoggedIn || session.role != UserRole.ADMIN) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            AdminContainerTaresScreen(store = chipStore, onBack = { nav.popBackStack() })
        }

        composable(Routes.ADMIN_INITIAL_READINGS) {
            if (!session.isLoggedIn || session.role != UserRole.ADMIN) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            val adminName = session.enteredBy ?: "Admin"
            val scope = rememberCoroutineScope()
            var isLoading by remember { mutableStateOf(false) }

            MeterReviewScreen(
                enteredBy = TestInitialReadings.ENTERED_BY,
                onBack = { nav.popBackStack() },
                vm = mainVm,
                title = "Začetna stanja (test)",
                emptyContent = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Naloži vrednosti ${TestInitialReadings.values.size} števcev " +
                                "(test). Pred pošiljanjem jih lahko pregledaš, popraviš ali izbrišeš.",
                            textAlign = TextAlign.Center
                        )
                        Button(
                            enabled = !isLoading,
                            onClick = {
                                isLoading = true
                                scope.launch {
                                    mainVm.importTestInitialReadings(adminName)
                                    isLoading = false
                                }
                            }
                        ) { Text(if (isLoading) "Nalagam …" else "Naloži začetna stanja") }
                    }
                }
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

        composable(Routes.ADMIN_EVENTS) {
            if (!session.isLoggedIn || session.role != UserRole.ADMIN) {
                LaunchedEffect(Unit) { sessionVm.logout() }
                return@composable
            }
            AdminHistoryRoute(
                vm = mainVm,
                mode = AdminHistoryMode.EVENTS,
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
                },
                onInspectionOrder = { nav.navigate(Routes.INSPECTION_ORDER) },
                mainVm = mainVm
            )
            }
        }

    }
}
