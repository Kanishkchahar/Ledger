package com.ledger.app.data

import android.content.Context
import androidx.compose.runtime.*

class UserPreferences(context: Context) {
    val prefs = context.getSharedPreferences("ledger-ui", Context.MODE_PRIVATE)
    var mode by mutableIntStateOf(prefs.getInt("mode",0))
    var hindi by mutableStateOf(prefs.getBoolean("hindi",false))
    var hidden by mutableStateOf(prefs.getBoolean("hidden",false))
    var secure by mutableStateOf(prefs.getBoolean("secure",false))
    var lock by mutableStateOf(prefs.getBoolean("lock",false))
    var reminders by mutableStateOf(prefs.getBoolean("reminders",false))
    var backup by mutableStateOf(prefs.getBoolean("backup",true))
    fun update() {
        prefs.edit().putInt("mode",mode).putBoolean("hindi",hindi).putBoolean("hidden",hidden)
            .putBoolean("secure",secure).putBoolean("lock",lock).putBoolean("reminders",reminders)
            .putBoolean("backup",backup).apply()
    }
}
val LocalSettings = staticCompositionLocalOf<UserPreferences?> { null }
@Composable fun tr(en: String, hi: String): String = if(LocalSettings.current?.hindi == true) hi else en
@Composable fun money(amount: Long) = if(LocalSettings.current?.hidden == true) "₹ ••••" else com.ledger.app.util.Formatting.amount(amount)
