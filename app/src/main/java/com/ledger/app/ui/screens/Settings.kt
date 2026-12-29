package com.ledger.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import com.ledger.app.ui.components.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledger.app.MainActivity
import com.ledger.app.data.*
import com.ledger.app.util.BackupUtil
import com.ledger.app.util.Formatting
import com.ledger.app.viewmodel.LedgerViewModel
import kotlinx.coroutines.*
import java.io.ByteArrayOutputStream

@Composable fun Toggle(label:String, checked:Boolean,change:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).toggleable(checked,role=Role.Switch,onValueChange=change),
        verticalAlignment=Alignment.CenterVertically) {
        Text(label,Modifier.weight(1f),style=MaterialTheme.typography.titleSmall)
        Switch(checked,null)
    }
}

@Composable fun Settings(model:LedgerViewModel) {
    val s=LocalSettings.current!!
    val context=LocalContext.current
    val repo=model.repo
    val people by remember { repo.people.trash() }.collectAsStateWithLifecycle(emptyList())
    val txns by remember { repo.txns.trash() }.collectAsStateWithLifecycle(emptyList())
    var purge by remember { mutableStateOf<(() -> Unit)?>(null) }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        s.reminders=it; s.update()
    }
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(18.dp,4.dp,18.dp,20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        item {
            Section(tr("Appearance","रूप"),Icons.Outlined.Palette) {
                Segments(listOf("English","हिन्दी"),if(s.hindi) 1 else 0) { s.hindi=it==1; s.update() }
                ThemeChoices(s.mode) { s.mode=it; s.update() }
            }
        }
        item {
            Section(tr("Privacy & alerts","गोपनीयता और सूचनाएँ"),Icons.Outlined.Shield) {
                Toggle(tr("Hide balances","शेष छिपाएँ"),s.hidden) { s.hidden=it; s.update() }
                Toggle(tr("Block screenshots","स्क्रीनशॉट रोकें"),s.secure) { s.secure=it; s.update() }
                Toggle(tr("Lock when leaving Ledger","बाहर जाते समय लॉक करें"),s.lock) {
                    if(!it || BiometricManager.from(context).canAuthenticate(MainActivity.AUTH)==BiometricManager.BIOMETRIC_SUCCESS) {
                        s.lock=it; s.update()
                    } else Toast.makeText(context,"Set up your phone screen lock first",Toast.LENGTH_LONG).show()
                }
                Text(tr("Uses your fingerprint, face or phone screen lock.","फ़ोन का फ़िंगरप्रिंट, चेहरा या स्क्रीन लॉक इस्तेमाल होगा।"),
                    style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Toggle(tr("Daily due reminders","रोज़ भुगतान की याद"),s.reminders) {
                    if(it && Build.VERSION.SDK_INT>=33 && ContextCompat.checkSelfPermission(context,Manifest.permission.POST_NOTIFICATIONS)
                        !=PackageManager.PERMISSION_GRANTED) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else { s.reminders=it; s.update() }
                }
            }
        }
        item { Backups(repo) }
        item { Text(tr("Recycle bin","रीसायकल बिन")+" · ${people.size+txns.size}",style=MaterialTheme.typography.titleLarge) }
        items(people,key={ "p${it.id}" }) { p ->
            TrashRow(p.name,{ model.editPerson(p.id) { it.copy(deleted=false) } }) {
                purge={ model.runTask { repo.people.purge(p.id) } }
            }
        }
        items(txns,key={ "t${it.txn.id}" }) { (t,name) ->
            TrashRow(name+" · "+money(t.amount)+" · "+Formatting.date(t.date),{ model.runTask { repo.txns.update(t.copy(deleted=false)) } }) {
                purge={ model.runTask { repo.txns.purge(t.id) } }
            }
        }
    }
    purge?.let { callback ->
        Confirm(tr("Delete forever?","हमेशा के लिए हटाएँ?"),tr("This cannot be undone. Removing a person also erases their history.",
            "इसे वापस नहीं लाया जा सकता। व्यक्ति का इतिहास भी हटेगा।"),tr("Delete","हटाएँ"),{ purge=null },callback)
    }
}

@Composable private fun TrashRow(label:String,restore:()->Unit,purge:()->Unit) {
    Column {
        Text(label)
        Row {
            TextButton(onClick=restore) { Text(tr("Restore","वापस लाएँ")) }
            TextButton(onClick=purge) { Text(tr("Delete forever","स्थायी रूप से हटाएँ")) }
        }
    }
}

private fun readBackup(context:Context,uri:Uri):ByteArray {
    return requireNotNull(context.contentResolver.openInputStream(uri)).use { stream ->
        val bytes=ByteArrayOutputStream()
        val buffer=ByteArray(8192)
        while(true) {
            val n=stream.read(buffer)
            if(n<0) break
            require(bytes.size()+n<=BackupUtil.LIMIT+45)
            bytes.write(buffer,0,n)
        }
        bytes.toByteArray()
    }
}

@Composable private fun Backups(repo:LedgerRepository) {
    val context=LocalContext.current
    val settings=LocalSettings.current!!
    val scope=rememberCoroutineScope()
    var local by remember { mutableLongStateOf(BackupUtil.local(context).lastModified()) }
    var uri by remember { mutableStateOf<Uri?>(null) }
    var action by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    fun execute(operation:String) {
        val target=uri
        val secret=password.toCharArray()
        password=""
        action=""
        busy=true
        scope.launch(Dispatchers.Main.immediate) {
            try {
                local=withContext(Dispatchers.IO) {
                    when(operation) {
                        "local" -> BackupUtil.saveLocal(context,BackupUtil.snapshot(repo.db))
                        "recover" -> BackupUtil.restore(repo.db,BackupUtil.readLocal(context))
                        "export" -> {
                            val bytes=BackupUtil.export(BackupUtil.snapshot(repo.db),secret)
                            requireNotNull(context.contentResolver.openOutputStream(requireNotNull(target),"wt")).use { it.write(bytes) }
                        }
                        "import" -> BackupUtil.restore(repo.db,BackupUtil.decrypt(readBackup(context,requireNotNull(target)),secret))
                    }
                    BackupUtil.local(context).lastModified()
                }
                Toast.makeText(context,if(operation=="recover" || operation=="import") "Ledger restored" else "Backup saved",Toast.LENGTH_LONG).show()
            } catch(e:CancellationException) { throw e }
            catch(e:Exception) { Toast.makeText(context,"Failed. Check file, storage and password. Limit 48 MB.",Toast.LENGTH_LONG).show() }
            finally { secret.fill(' '); busy=false }
        }
    }
    val writer=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) {
        if(it!=null) { uri=it; action="export" }
    }
    val reader=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if(it!=null) { uri=it; action="import" }
    }
    Section(tr("Encrypted backups","एन्क्रिप्टेड बैकअप"),Icons.Outlined.CloudDone) {
        Toggle(tr("Daily local backup","रोज़ लोकल बैकअप"),settings.backup) { settings.backup=it; settings.update() }
        Text(if(local>0) tr("Last copy","पिछली प्रति")+" · "+Formatting.date(local,"d MMM yyyy HH:mm")
             else tr("No local copy yet","कोई लोकल प्रति नहीं"))
        Text(tr("Local copies are lost on uninstall. Save a password-protected file to your phone or choose Drive in the file picker. Includes receipts and recycle bin. Limit 48 MB.",
            "ऐप हटाने पर लोकल प्रति मिट जाएगी। पासवर्ड वाली फ़ाइल फ़ोन या Drive में रखें। रसीदें और रीसायकल बिन शामिल हैं। सीमा 48 MB।"),
            style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        if(busy) LinearProgressIndicator()
        Row {
            TextButton(enabled=!busy,onClick={ execute("local") }) { Text(tr("Back up now","बैकअप लें")) }
            TextButton(enabled=!busy && local>0,onClick={ action="recover" }) { Text(tr("Restore local","लोकल वापस लाएँ")) }
        }
        OutlinedButton(enabled=!busy,onClick={ writer.launch("Ledger-${System.currentTimeMillis()}.ledger") }) { Text(tr("Save encrypted file","फ़ाइल सहेजें")) }
        OutlinedButton(enabled=!busy,onClick={ reader.launch(arrayOf("*/*")) }) { Text(tr("Restore from file","फ़ाइल से वापस लाएँ")) }
    }
    if(action.isNotEmpty()) {
        val saving=action=="export"
        val close={ action=""; password="" }
        AlertDialog(onDismissRequest=close,title={ Text(if(saving) tr("Set backup password","पासवर्ड चुनें") else tr("Replace all records?","सभी रिकॉर्ड बदलें?")) },
            text={ Column {
                if(!saving) Text(tr("Restoring replaces all current records and receipts. Save a separate copy first.",
                    "अभी के रिकॉर्ड और रसीदें बदल जाएँगी। पहले अलग प्रति सहेजें।"))
                if(action!="recover") {
                    OutlinedTextField(password,{ password=it },visualTransformation=PasswordVisualTransformation(),
                        singleLine=true,label={ Text(tr("Password · 10+ characters","पासवर्ड · 10+ अक्षर")) })
                    if(saving) Text(tr("This password cannot be recovered.","यह पासवर्ड वापस नहीं मिल सकता।"))
                }
            } },
            confirmButton={ TextButton(enabled=action=="recover" || password.length>=10,onClick={ execute(action) }) {
                Text(if(saving) tr("Save","सहेजें") else tr("Replace","बदलें"))
            } },dismissButton={ TextButton(onClick=close) { Text(tr("Cancel","रद्द करें")) } })
    }
}
