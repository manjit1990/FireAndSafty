package com.yoga.firesafety.shared.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.yoga.firesafety.shared.domain.model.Role
import com.yoga.firesafety.shared.presentation.BrandedSplashScreen
import com.yoga.firesafety.shared.presentation.auth.LoginScreen
import com.yoga.firesafety.shared.presentation.auth.SignupScreen
import com.yoga.firesafety.shared.presentation.dashboard.WorkOrderListScreen
import com.yoga.firesafety.shared.presentation.dashboard.WorkOrderDetailsScreen
import com.yoga.firesafety.shared.presentation.dashboard.CompleteVisitScreen
import com.yoga.firesafety.shared.presentation.dashboard.WorkOrderViewModel
import com.yoga.firesafety.shared.presentation.inspection.InspectionFormScreen
import com.yoga.firesafety.shared.presentation.admin.AdminDashboardScreen
import com.yoga.firesafety.shared.presentation.admin.AdminWorkOrderDetailsScreen
import com.yoga.firesafety.shared.presentation.admin.CreateWorkOrderScreen
import com.yoga.firesafety.shared.presentation.admin.ScheduleWorkOrderScreen
import com.yoga.firesafety.shared.presentation.admin.UserManagementScreen
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MainApp(viewModel: MainViewModel = koinViewModel()) {
    val authState by viewModel.authState.collectAsState()

    if (authState is AuthState.Loading) {
        BrandedSplashScreen()
    } else {
        MainNavigation(mainViewModel = viewModel, authState = authState)
    }
}

fun isDashboardAdmin(role: Role): Boolean {
    return role == Role.SUPERADMIN || role == Role.SUPER_ADMIN || role == Role.ADMIN || role == Role.SUBADMIN || role == Role.SUB_ADMIN
}

@Composable
fun MainNavigation(
    mainViewModel: MainViewModel,
    authState: AuthState
) {
    val navController = rememberNavController()

    LaunchedEffect(authState) {
        when (val state = authState) {
            is AuthState.Unauthenticated -> {
                if (navController.currentDestination?.route != "login") {
                    navController.navigate("login") {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                }
            }
            is AuthState.Authenticated -> {
                val destination = if (isDashboardAdmin(state.session.role)) "admin_dashboard" else "dashboard"
                if (navController.currentDestination?.route != destination) {
                    navController.navigate(destination) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                }
            }
            else -> {}
        }
    }

    val startDestination = remember {
        when (val state = authState) {
            is AuthState.Authenticated -> if (isDashboardAdmin(state.session.role)) "admin_dashboard" else "dashboard"
            else -> "login"
        }
    }

    val handleLogout = {
        mainViewModel.logout()
        try {
            navController.navigate("login") {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        } catch (_: Exception) {}
    }

    val frameColor = when (authState) {
        is AuthState.Authenticated -> if (isDashboardAdmin(authState.session.role)) Color(0xFF070C18) else Color.White
        else -> Color(0xFFF8F9FB)
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(frameColor),
        contentAlignment = Alignment.TopCenter
    ) {
        val appWidth = minOf(maxWidth, 1440.dp)
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.width(appWidth).fillMaxHeight()
        ) {
        composable("login") {
            LoginScreen(
                onLoginSuccess = { role ->
                    mainViewModel.onAuthenticationCompleted()
                    val destination = if (isDashboardAdmin(role)) "admin_dashboard" else "dashboard"
                    navController.navigate(destination) {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onCreateAccountClick = {
                    navController.navigate("signup")
                }
            )
        }
        composable("signup") {
            SignupScreen(
                onSignupSuccess = { role ->
                    mainViewModel.onAuthenticationCompleted()
                    val destination = if (isDashboardAdmin(role)) "admin_dashboard" else "dashboard"
                    navController.navigate(destination) {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onBackToLogin = {
                    navController.popBackStack()
                }
            )
        }
        composable("dashboard") {
            val viewModel: WorkOrderViewModel = koinViewModel()
            WorkOrderListScreen(
                onWorkOrderClick = { order ->
                    navController.navigate("work_order_details/${order.id}")
                },
                onLogout = handleLogout,
                viewModel = viewModel
            )
        }
        composable("admin_dashboard") {
            val viewModel: WorkOrderViewModel = koinViewModel()
            AdminDashboardScreen(
                currentUserId = (authState as? AuthState.Authenticated)?.session?.userId.orEmpty(),
                currentUserName = (authState as? AuthState.Authenticated)?.session?.let {
                    "${it.firstName.orEmpty()} ${it.lastName.orEmpty()}".trim().ifEmpty { it.email }
                }.orEmpty(),
                onLogout = handleLogout,
                onCreateOrderClick = { navController.navigate("create_work_order") },
                onManageUsersClick = { navController.navigate("user_management") },
                onWorkOrderClick = { orderId -> 
                    val order = viewModel.workOrders.value.find { it.id == orderId }
                    if (order?.status == com.yoga.firesafety.shared.domain.model.WorkOrderStatus.NEW) {
                        navController.navigate("schedule_work_order/$orderId")
                    } else {
                        navController.navigate("admin_work_order_details/$orderId")
                    }
                },
                viewModel = viewModel
            )
        }
        composable("user_management") {
            UserManagementScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
        composable("create_work_order") {
            val viewModel: WorkOrderViewModel = koinViewModel()
            CreateWorkOrderScreen(
                onBackClick = { navController.popBackStack() },
                onOrderCreated = { navController.popBackStack() },
                viewModel = viewModel
            )
        }
        composable(
            "schedule_work_order/{orderId}",
            arguments = listOf(navArgument("orderId") { type = androidx.navigation.NavType.StringType })
        ) { backStackEntry ->
            val orderId = backStackEntry.savedStateHandle.get<String>("orderId") ?: ""
            ScheduleWorkOrderScreen(
                orderId = orderId,
                onBackClick = { navController.popBackStack() },
                onAssigned = { navController.popBackStack() }
            )
        }
        composable(
            "work_order_details/{orderId}",
            arguments = listOf(navArgument("orderId") { type = androidx.navigation.NavType.StringType })
        ) { backStackEntry ->
            val orderId = backStackEntry.savedStateHandle.get<String>("orderId")
            val viewModel: WorkOrderViewModel = koinViewModel()
            val workOrders by viewModel.workOrders.collectAsState()
            val order = workOrders.find { it.id == orderId }
            val signedInSession = (authState as? AuthState.Authenticated)?.session
            
            if (order != null) {
                WorkOrderDetailsScreen(
                    order = order,
                    onBackClick = { navController.popBackStack() },
                    onStartVisit = { viewModel.startVisit(order.id) },
                    onCompleteVisit = { navController.navigate("complete_visit/${order.id}") },
                    currentUserId = signedInSession?.userId.orEmpty(),
                    currentUserName = listOfNotNull(signedInSession?.firstName, signedInSession?.lastName)
                        .joinToString(" ")
                        .ifBlank { signedInSession?.email?.substringBefore("@") ?: "Team Member" },
                    viewModel = viewModel,
                    onChecklistClick = { type: String ->
                        navController.navigate("inspection_form/${order.id}/$type")
                    }
                )
            }
        }
        composable(
            "complete_visit/{orderId}",
            arguments = listOf(navArgument("orderId") { type = androidx.navigation.NavType.StringType })
        ) { backStackEntry ->
            val orderId = backStackEntry.savedStateHandle.get<String>("orderId") ?: ""
            CompleteVisitScreen(
                orderId = orderId,
                onBackClick = { navController.popBackStack() },
                onCompleted = {
                    navController.navigate("dashboard") {
                        popUpTo("dashboard") { inclusive = true }
                    }
                }
            )
        }
        composable(
            "admin_work_order_details/{orderId}",
            arguments = listOf(navArgument("orderId") { type = androidx.navigation.NavType.StringType })
        ) { backStackEntry ->
            val orderId = backStackEntry.savedStateHandle.get<String>("orderId") ?: ""
            val signedInSession = (authState as? AuthState.Authenticated)?.session
            AdminWorkOrderDetailsScreen(
                orderId = orderId,
                onBackClick = { navController.popBackStack() },
                onEditClick = { id -> navController.navigate("schedule_work_order/$id") },
                onOpenInspection = { formType -> navController.navigate("inspection_form/$orderId/$formType") },
                currentUserId = signedInSession?.userId.orEmpty(),
                currentUserName = listOfNotNull(signedInSession?.firstName, signedInSession?.lastName)
                    .joinToString(" ")
                    .ifBlank { signedInSession?.email?.substringBefore("@") ?: "Team Member" }
            )
        }
        composable(
            "inspection_form/{orderId}/{formType}",
            arguments = listOf(
                navArgument("orderId") { type = androidx.navigation.NavType.StringType },
                navArgument("formType") { type = androidx.navigation.NavType.StringType }
            )
        ) { backStackEntry ->
            val orderId = backStackEntry.savedStateHandle.get<String>("orderId") ?: ""
            val formType = backStackEntry.savedStateHandle.get<String>("formType") ?: "inspection"
            val viewModel: WorkOrderViewModel = koinViewModel()
            InspectionFormScreen(
                orderId = orderId,
                formType = formType,
                currentUserName = (authState as? AuthState.Authenticated)?.session?.let {
                    listOfNotNull(it.firstName, it.lastName).joinToString(" ").ifBlank { it.email.substringBefore("@") }
                }.orEmpty(),
                onBackClick = { navController.popBackStack() },
                onSaveClick = { formData ->
                    viewModel.saveInspectionForm(orderId, formType, formData)
                    navController.popBackStack()
                }
            )
        }
        composable(
            "inspection_form/{formType}",
            arguments = listOf(
                navArgument("formType") { type = androidx.navigation.NavType.StringType }
            )
        ) { backStackEntry ->
            val formType = backStackEntry.savedStateHandle.get<String>("formType") ?: "inspection"
            InspectionFormScreen(
                orderId = "",
                formType = formType,
                currentUserName = (authState as? AuthState.Authenticated)?.session?.let {
                    listOfNotNull(it.firstName, it.lastName).joinToString(" ").ifBlank { it.email.substringBefore("@") }
                }.orEmpty(),
                onBackClick = { navController.popBackStack() },
                onSaveClick = {
                    navController.popBackStack()
                }
            )
        }
        }
    }
}
