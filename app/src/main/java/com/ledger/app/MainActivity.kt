package com.ledger.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ledger.app.data.*
import com.ledger.app.navigation.LedgerNavGraph
import com.ledger.app.ui.theme.LedgerTheme
import com.ledger.app.viewmodel.*
import kotlinx.coroutines.*

class MainActivity : FragmentActivity() {
    private lateinit var settings: UserPreferences
    private var unlocked by mutableStateOf(false)
    private lateinit var prompt: BiometricPrompt
    override fun onStop() {
        if(settings.lock && !isChangingConfigurations) unlocked = false
        super.onStop()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        settings = UserPreferences(applicationContext)
        prompt = BiometricPrompt(this,object: BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { unlocked = true }
        })
        setContent {
            val dark = when(settings.mode) { 0 -> isSystemInDarkTheme(); 1 -> false; else -> true }
            val stateHolder = rememberSaveableStateHolder()
            val protected = settings.lock || settings.secure
            SideEffect {
                WindowCompat.getInsetsController(window,window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
                val flag = WindowManager.LayoutParams.FLAG_SECURE
                if(protected) window.addFlags(flag) else window.clearFlags(flag)
            }
            LaunchedEffect(settings.lock,settings.hidden) {
                if (settings.lock || settings.hidden) LedgerWidget.render(applicationContext, emptyList())
            }
            CompositionLocalProvider(LocalSettings provides settings) {
                LedgerTheme(darkTheme=dark, amoled=settings.mode==3) {
                    Surface(Modifier.fillMaxSize()) {
                        if(settings.lock && !unlocked) {
                            Column(Modifier.fillMaxSize().safeDrawingPadding(),
                                horizontalAlignment=Alignment.CenterHorizontally,
                                verticalArrangement=Arrangement.Center) {
                                Image(painterResource(R.drawable.ledger_mark),null,Modifier.size(76.dp))
                                Spacer(Modifier.height(16.dp))
                                Text(tr("Ledger","लेजर"),style=MaterialTheme.typography.headlineLarge)
                                Spacer(Modifier.height(28.dp))
                                Button(onClick={
                                    prompt.authenticate(BiometricPrompt.PromptInfo.Builder()
                                        .setTitle("Unlock Ledger").setAllowedAuthenticators(AUTH).build())
                                }) { Text(tr("Unlock Ledger","लेजर खोलें")) }
                            }
                        } else stateHolder.SaveableStateProvider("content") { Content() }
                    }
                }
            }
        }
    }
    @Composable private fun Content() {
        var repo by remember { mutableStateOf<LedgerRepository?>(null) }
        var failed by remember { mutableStateOf(false) }
        var attempt by remember { mutableIntStateOf(0) }
        LaunchedEffect(attempt) {
            failed = false
            try {
                repo = withContext(Dispatchers.IO) {
                    (application as LedgerApp).repository.get().also { it.repeatDue(System.currentTimeMillis()) }
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { failed = true }
        }
        val current = repo
        if(current != null) {
            val model: LedgerViewModel = viewModel(factory=LedgerViewModelFactory(current))
            LaunchedEffect(model,settings.lock,settings.hidden,settings.hindi) {
                current.people.observePeopleWithBalance().collect { LedgerWidget.render(applicationContext,it) }
            }
            LedgerNavGraph(model)
        } else Box(Modifier.fillMaxSize(), contentAlignment=Alignment.Center) {
            if (failed) Button(onClick={ attempt++ }) { Text("Cannot open ledger. Retry") }
            else CircularProgressIndicator()
        }
    }
    companion object {
        const val AUTH = BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
    }
}
