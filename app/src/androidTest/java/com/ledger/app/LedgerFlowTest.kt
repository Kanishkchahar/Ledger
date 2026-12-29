package com.ledger.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.runtime.CompositionLocalProvider
import com.ledger.app.data.LocalSettings
import com.ledger.app.data.UserPreferences
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ledger.app.data.LedgerDatabase
import com.ledger.app.data.LedgerRepository
import com.ledger.app.data.TransactionType
import com.ledger.app.navigation.LedgerNavGraph
import com.ledger.app.ui.theme.LedgerTheme
import com.ledger.app.util.ExportUtil
import com.ledger.app.util.Formatting
import com.ledger.app.viewmodel.LedgerViewModel
import com.ledger.app.viewmodel.LedgerViewModelFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain

class LedgerFlowTest {
    private val compose = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).build()
    private val repository = LedgerRepository(db)

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun after() = db.close()
    }).around(compose)

    private fun awaitNode(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        try {
            compose.waitUntil(timeoutMillis = 7000) {
                compose.onAllNodes(matcher).fetchSemanticsNodes().size == 1
            }
        } catch (error: ComposeTimeoutException) {
            throw AssertionError("Could not find $matcher. " + compose.onAllNodes(isRoot()).fetchSemanticsNodes().indices
                .joinToString { compose.onAllNodes(isRoot())[it].printToString() }, error)
        }
        return compose.onNode(matcher)
    }

    private fun click(label: String) = awaitNode(hasText(label)).performClick()
    private fun icon(label: String) = awaitNode(hasContentDescription(label)).performClick()
    private fun field(label: String) = awaitNode(hasSetTextAction() and hasText(label))
    private fun expect(label: String) = awaitNode(hasText(label)).assertExists()

    @Test
    fun balancesAndHistoryAreSeparateForEachPerson() = runBlocking {
        val a = repository.addPerson("Ravi")
        val b = repository.addPerson("Kiran")
        repository.addTransaction(a, TransactionType.GAVE, 10L, 100L, "First")
        repository.addTransaction(a, TransactionType.GAVE, 20L, 200L, "Second")
        repository.addTransaction(a, TransactionType.RECEIVED, 30L, 300L, "Settled")
        repository.addTransaction(b, TransactionType.RECEIVED, 9050L, 100L, "Other")

        val people = repository.observePeople("").first()
        assertEquals(listOf("Kiran", "Ravi"), people.map { it.name })
        assertEquals(-9050L, people.first().balance)
        assertEquals(0L, repository.observePeople("AV").first().single().balance)
        assertEquals(listOf("Settled", "Second", "First"), repository.observeTransactions(a).first().map { it.note })
        assertEquals(4, repository.txns.entries().size)
        repository.deletePerson(requireNotNull(repository.getPerson(a)))
        assertEquals(b, db.transactionDao().entries().single().txn.personId)
    }

    @Test
    fun ledgerRoundTrip() {
        val testSettings=UserPreferences(context).apply { hidden=false; hindi=false }
        compose.setContent {
            LedgerTheme {
                val model: LedgerViewModel = viewModel(factory = LedgerViewModelFactory(repository))
                CompositionLocalProvider(LocalSettings provides testSettings) { LedgerNavGraph(model) }
            }
        }
        click("Add person")
        field("Name").performTextInput("Sam")
        click("Add")
        expect("Sam")
        icon("Person options")
        click("Rename person")
        field("Name").performTextReplacement("Sam, \"Jr\"")
        click("Save")
        expect("Sam, \"Jr\"")

        click("Add transaction")
        field("Amount (₹)").performTextInput("0")
        awaitNode(hasText("Save Transaction")).assertIsNotEnabled()
        field("Amount (₹)").performTextReplacement("1000.25")
        field("Note (optional)").performTextInput("Lunch, \"today\"")
        click("Save Transaction")
        expect("Owes you")

        click("Add transaction")
        click("I Received")
        field("Amount (₹)").performTextInput("400")
        click("Save Transaction")
        expect(Formatting.amount(60025))
        checkExport()

        click("I Received")
        click("Edit")
        field("Amount (₹)").performTextReplacement("1200.50")
        click("Update Transaction")
        expect("You owe")
        expect(Formatting.amount(20025))

        icon("Back")
        expect("You're owed")
        compose.onAllNodesWithText(Formatting.amount(20025)).assertCountEquals(2)
        awaitNode(hasSetTextAction() and hasContentDescription("Search people")).performTextInput("Other")
        expect("No matching people")
        icon("Clear search")
        click("Sam, \"Jr\"")

        click("I Received")
        click("Delete")
        expect("Delete transaction?")
        click("Delete")
        expect("Owes you")
        icon("Person options")
        click("Delete person")
        expect("Move this person and all their transactions to the recycle bin.")
        click("Delete")
        expect("Who owes whom?")
        click("Reports")
        expect("Cash flow")
        click("Tools")
        click("Interest")
        expect("Simple interest")
        click("Settings")
        expect("Appearance")
        runBlocking { assertTrue(db.transactionDao().entries().isEmpty()) }
    }

    @Suppress("DEPRECATION")
    private fun checkExport() {
        val rows = runBlocking { repository.txns.entries() }
        assertEquals(2, rows.size)
        val intent = ExportUtil.export(context, rows,"CSV","Test")
        assertEquals("text/csv", intent.type)
        val uri = requireNotNull(intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
        val csv = context.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
        assertTrue(csv.startsWith("Person,Type,Amount,Date,Note"))
        assertTrue(csv.contains("\"Sam, \"\"Jr\"\"\",I Gave,1000.25,"))
        assertTrue(csv.contains("\"Lunch, \"\"today\"\"\""))
    }
}
