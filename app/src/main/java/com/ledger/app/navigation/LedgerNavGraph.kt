package com.ledger.app.navigation

import android.widget.Toast
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.ledger.app.data.*
import com.ledger.app.ui.screens.*
import com.ledger.app.viewmodel.LedgerViewModel

@Composable
fun LedgerNavGraph(viewModel: LedgerViewModel) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val settings = LocalSettings.current ?: remember { UserPreferences(context) }
    LaunchedEffect(viewModel) {
        viewModel.failures.collect { Toast.makeText(context,it,Toast.LENGTH_LONG).show() }
    }
    fun person(id: Long) = nav.navigate("person/$id")
    fun edit(id: Long, transaction: Long = -1) = nav.navigate("edit/$id/$transaction")
    fun back() { nav.popBackStack() }
    CompositionLocalProvider(LocalSettings provides settings) {
        NavHost(nav,startDestination="home") {
            composable("home") { HomeScreen(viewModel,::person,::edit) }
            composable("person/{id}",listOf(navArgument("id"){ type=NavType.LongType })) {
                val id = it.arguments!!.getLong("id")
                PersonProfileScreen(viewModel,id,::back,{ edit(id) },{ txn -> edit(id,txn) })
            }
            composable("edit/{id}/{txn}",listOf("id","txn").map { key -> navArgument(key) { type=NavType.LongType } }) {
                AddTransactionScreen(viewModel,it.arguments!!.getLong("id"),it.arguments!!.getLong("txn").takeIf { n -> n>0 },::back)
            }
        }
    }
}
