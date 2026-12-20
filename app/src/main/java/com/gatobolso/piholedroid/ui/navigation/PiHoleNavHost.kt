package com.gatobolso.piholedroid.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gatobolso.piholedroid.di.AppContainer
import com.gatobolso.piholedroid.ui.dashboard.DashboardViewModel
import com.gatobolso.piholedroid.ui.instances.InstanceEditorRoute
import com.gatobolso.piholedroid.ui.instances.InstanceEditorViewModel
import com.gatobolso.piholedroid.ui.instances.InstancesRoute
import com.gatobolso.piholedroid.ui.instances.InstancesViewModel
import com.gatobolso.piholedroid.ui.lists.ListsViewModel
import com.gatobolso.piholedroid.ui.main.MainShellRoute
import com.gatobolso.piholedroid.ui.queries.QueriesViewModel
import com.gatobolso.piholedroid.ui.system.SystemViewModel

object PiHoleRoutes {
    const val HOME = "home"
    const val INSTANCES = "instances"
    const val EDITOR_NEW = "instance/new"
    const val EDITOR_EDIT = "instance/edit/{instanceId}"

    fun editInstance(instanceId: String): String = "instance/edit/$instanceId"
}

@Composable
fun PiHoleNavHost(
    appContainer: AppContainer,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val instances by appContainer.instancesRepository.instances
        .collectAsStateWithLifecycle(initialValue = null)

    val currentInstances = instances ?: return

    val startDestination = if (currentInstances.isEmpty()) {
        PiHoleRoutes.INSTANCES
    } else {
        PiHoleRoutes.HOME
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(PiHoleRoutes.HOME) {
            val dashboardVm: DashboardViewModel = viewModel(
                factory = DashboardViewModel.Factory(
                    instancesRepository = appContainer.instancesRepository,
                    dashboardRepository = appContainer.dashboardRepository
                )
            )
            val queriesVm: QueriesViewModel = viewModel(
                factory = QueriesViewModel.Factory(
                    instancesRepository = appContainer.instancesRepository,
                    queriesRepository = appContainer.queriesRepository
                )
            )
            val listsVm: ListsViewModel = viewModel(
                factory = ListsViewModel.Factory(
                    instancesRepository = appContainer.instancesRepository,
                    listsRepository = appContainer.listsRepository
                )
            )
            val systemVm: SystemViewModel = viewModel(
                factory = SystemViewModel.Factory(
                    instancesRepository = appContainer.instancesRepository,
                    systemRepository = appContainer.systemRepository
                )
            )
            MainShellRoute(
                dashboardViewModel = dashboardVm,
                queriesViewModel = queriesVm,
                listsViewModel = listsVm,
                systemViewModel = systemVm,
                onManageInstances = {
                    navController.navigate(PiHoleRoutes.INSTANCES)
                },
                onEditActiveInstance = { instanceId ->
                    navController.navigate(PiHoleRoutes.editInstance(instanceId))
                }
            )
        }

        composable(PiHoleRoutes.INSTANCES) {
            val instancesVm: InstancesViewModel = viewModel(
                factory = InstancesViewModel.Factory(appContainer.instancesRepository)
            )
            InstancesRoute(
                viewModel = instancesVm,
                canNavigateBack = navController.previousBackStackEntry != null,
                onNavigateBack = { navController.popBackStack() },
                onAddInstance = {
                    navController.navigate(PiHoleRoutes.EDITOR_NEW)
                },
                onEditInstance = { instanceId ->
                    navController.navigate(PiHoleRoutes.editInstance(instanceId))
                },
                onInstanceActivated = {
                    navController.navigate(PiHoleRoutes.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(PiHoleRoutes.EDITOR_NEW) {
            val editorVm: InstanceEditorViewModel = viewModel(
                factory = InstanceEditorViewModel.Factory(
                    repository = appContainer.instancesRepository,
                    editingInstanceId = null
                )
            )
            InstanceEditorRoute(
                viewModel = editorVm,
                onNavigateBack = { navController.popBackStack() },
                onSaved = {
                    navController.navigate(PiHoleRoutes.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = PiHoleRoutes.EDITOR_EDIT,
            arguments = listOf(navArgument("instanceId") { type = NavType.StringType })
        ) { backStackEntry ->
            val instanceId = backStackEntry.arguments?.getString("instanceId")
            val editorVm: InstanceEditorViewModel = viewModel(
                factory = InstanceEditorViewModel.Factory(
                    repository = appContainer.instancesRepository,
                    editingInstanceId = instanceId
                )
            )
            InstanceEditorRoute(
                viewModel = editorVm,
                onNavigateBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }
    }
}
