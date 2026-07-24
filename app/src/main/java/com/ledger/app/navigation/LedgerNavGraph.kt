package com.ledger.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ledger.app.ui.screens.AddTransactionScreen
import com.ledger.app.ui.screens.HomeScreen
import com.ledger.app.ui.screens.PersonProfileScreen
import com.ledger.app.viewmodel.LedgerViewModel

private object Routes {
    const val HOME = "home"
    const val PERSON = "person/{personId}"
    const val ADD_TRANSACTION = "person/{personId}/transaction?editId={editId}"

    fun person(id: Long) = "person/$id"
    fun addTransaction(personId: Long, editId: Long? = null) =
        "person/$personId/transaction?editId=${editId ?: -1}"
}

@Composable
fun LedgerNavGraph(
    viewModel: LedgerViewModel,
    onExportClick: () -> Unit
) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.HOME) {

        composable(Routes.HOME) {
            HomeScreen(
                viewModel = viewModel,
                onPersonClick = { personId -> navController.navigate(Routes.person(personId)) },
                onExportClick = onExportClick
            )
        }

        composable(
            route = Routes.PERSON,
            arguments = listOf(navArgument("personId") { type = NavType.LongType })
        ) { backStackEntry ->
            val personId = backStackEntry.arguments?.getLong("personId") ?: return@composable
            PersonProfileScreen(
                viewModel = viewModel,
                personId = personId,
                onBack = { navController.popBackStack() },
                onAddTransaction = { navController.navigate(Routes.addTransaction(personId)) },
                onEditTransaction = { txnId -> navController.navigate(Routes.addTransaction(personId, txnId)) }
            )
        }

        composable(
            route = Routes.ADD_TRANSACTION,
            arguments = listOf(
                navArgument("personId") { type = NavType.LongType },
                navArgument("editId") { type = NavType.LongType; defaultValue = -1L }
            )
        ) { backStackEntry ->
            val personId = backStackEntry.arguments?.getLong("personId") ?: return@composable
            val editId = backStackEntry.arguments?.getLong("editId")?.takeIf { it != -1L }
            AddTransactionScreen(
                viewModel = viewModel,
                personId = personId,
                editingTransactionId = editId,
                onDone = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }
    }
}
