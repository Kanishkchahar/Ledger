package com.ledger.app

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.view.drawToBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ledger.app.data.*
import com.ledger.app.navigation.LedgerNavGraph
import com.ledger.app.ui.theme.LedgerTheme
import com.ledger.app.viewmodel.LedgerViewModel
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],application=Application::class,qualifiers="w412dp-h892dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VisualTest {
    @get:Rule val ui = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val context get() = ApplicationProvider.getApplicationContext<Application>()
    private lateinit var db: LedgerDatabase

    private fun capture(name:String) {
        ui.waitForIdle()
        val bitmap = ui.runOnIdle { ui.activity.findViewById<android.view.View>(android.R.id.content).drawToBitmap() }
        val target = File("build/ui/$name.png")
        target.parentFile!!.mkdirs()
        target.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
    }

    @After fun close() { if(::db.isInitialized) db.close() }

    @Test
    @Config(qualifiers="w340dp-h740dp-xhdpi")
    fun compactHindi() {
        db = Room.inMemoryDatabaseBuilder(context,LedgerDatabase::class.java).allowMainThreadQueries().build()
        val repo = LedgerRepository(db)
        val prefs = UserPreferences(context).apply { hindi=true }
        val model = LedgerViewModel(repo)
        runBlocking {
            val id = repo.addPerson("अनन्या शर्मा")
            repo.addTransaction(id,TransactionType.RECEIVED,999999999999L,0L,"")
        }
        ui.setContent {
            CompositionLocalProvider(LocalSettings provides prefs) {
                LedgerTheme(darkTheme=true,amoled=true) { LedgerNavGraph(model) }
            }
        }
        ui.waitUntil(10000) { ui.onAllNodesWithText("अनन्या शर्मा").fetchSemanticsNodes().isNotEmpty() }
        capture("compact")
        ui.onNodeWithContentDescription("शेष छिपाएँ").performClick()
        ui.onAllNodesWithText("₹ ••••").assertCountEquals(4)
    }

    @Test fun ledgerScreens() {
        db = Room.inMemoryDatabaseBuilder(context,LedgerDatabase::class.java).allowMainThreadQueries().build()
        val repo = LedgerRepository(db)
        val prefs = UserPreferences(context)
        val model = LedgerViewModel(repo)
        runBlocking {
            listOf("Aarav Mehta","Anika Shah","Dev Joshi","Ira Kapoor","Kabir Das","Naina Rao","Yash Patel").forEachIndexed { i,name ->
                val id = repo.addPerson(name)
                val amount = listOf(475000L,-125000L,0L,220000L,-60000L,365000L,0L)[i]
                val date = com.ledger.app.util.Formatting.shift(System.currentTimeMillis(),java.util.Calendar.MONTH,-i)
                if(amount!=0L) repo.addTransaction(id,if(amount>0) TransactionType.GAVE else TransactionType.RECEIVED,kotlin.math.abs(amount),date,"Trip expenses")
                if(i==0) repo.addTransaction(id,TransactionType.RECEIVED,150000L,date+1000,"Dinner")
            }
        }
        ui.setContent {
            CompositionLocalProvider(LocalSettings provides prefs) {
                LedgerTheme(darkTheme=prefs.mode==2) { LedgerNavGraph(model) }
            }
        }
        ui.waitUntil(10000) { ui.onAllNodesWithText("Aarav Mehta").fetchSemanticsNodes().isNotEmpty() }
        capture("people-light")
        ui.runOnIdle { prefs.mode=2 }
        capture("people-dark")
        ui.onNodeWithText("Aarav Mehta").performClick()
        ui.waitUntil(10000) { ui.onAllNodesWithText("History").fetchSemanticsNodes().isNotEmpty() }
        capture("person")
        ui.onNodeWithText("Add transaction").performClick()
        capture("entry")
        ui.onNodeWithText("I Received").performClick()
        ui.onNodeWithText("Amount (₹)").performTextInput("125")
        ui.onNodeWithText("Save Transaction").performClick()
        ui.waitUntil(10000) { ui.onAllNodesWithText("₹3,125").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNodeWithContentDescription("Sort people").performClick()
        ui.onNodeWithText("Largest balance").performClick()
        ui.onNodeWithContentDescription("Search people").performTextInput("Anika")
        ui.onNodeWithText("Anika Shah").assertIsDisplayed()
        ui.onNodeWithText("Aarav Mehta").assertDoesNotExist()
        ui.onNodeWithContentDescription("Clear search").performClick()
        for(tab in listOf("Reports","Tools","Settings")) {
            ui.onNodeWithText(tab).performClick()
            capture(tab.lowercase())
            if(tab=="Reports") {
                ui.onNodeWithText("Filters").performClick()
                ui.onNodeWithText("All accounts").assertExists()
            }
        }
    }
}
