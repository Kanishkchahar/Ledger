package com.ledger.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ledger.app.data.LedgerDatabase
import com.ledger.app.data.LedgerRepository
import com.ledger.app.navigation.LedgerNavGraph
import com.ledger.app.ui.theme.LedgerTheme
import com.ledger.app.util.ExportUtil
import com.ledger.app.viewmodel.LedgerViewModel
import com.ledger.app.viewmodel.LedgerViewModelFactory
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var pendingExport = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = LedgerDatabase.getInstance(applicationContext)
        val repository = LedgerRepository(database)

        setContent {
            LedgerTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val viewModel: LedgerViewModel = viewModel(
                        factory = LedgerViewModelFactory(repository)
                    )
                    val scope = androidx.compose.runtime.rememberCoroutineScope()

                    LedgerNavGraph(
                        viewModel = viewModel,
                        onExportClick = {
                            scope.launch {
                                val rows = viewModel.getAllTransactionsForExport()
                                val intent = ExportUtil.exportCsv(applicationContext, rows)
                                startActivity(Intent.createChooser(intent, "Export Ledger CSV"))
                            }
                        }
                    )
                }
            }
        }
    }
}
