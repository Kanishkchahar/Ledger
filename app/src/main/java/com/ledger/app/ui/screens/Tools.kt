package com.ledger.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import com.ledger.app.ui.components.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.room.withTransaction
import com.ledger.app.data.*
import com.ledger.app.util.*
import com.ledger.app.viewmodel.LedgerViewModel

@Composable
fun Tools(model:LedgerViewModel,people:List<PersonWithBalance>,person:(Long)->Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val hidden=LocalSettings.current!!.hidden
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(18.dp,4.dp,18.dp,20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { Segments(listOf(tr("Quick entry","तुरंत जोड़ें"),tr("Split","बाँटें"),tr("Interest","ब्याज")),page) { page=it } }
        if(hidden) item { Text(tr("Show balances to use these tools.","इन साधनों के लिए शेष दिखाएँ।")) }
        else when(page) {
            0 -> {
                item { Quick(model,people,person) }
                val outstanding=people.filter { it.balance!=0L }.sortedBy { it.due ?: Long.MAX_VALUE }
                if(outstanding.isNotEmpty()) item { Text(tr("Follow up","अनुस्मारक"),style=MaterialTheme.typography.titleLarge) }
                items(outstanding,key={ it.id }) { p ->
                    val suggestion=when {
                        p.due==null -> tr("Set a due date","तारीख तय करें")
                        p.due<=System.currentTimeMillis() -> tr("Review overdue balance","बकाया देखें")
                        else -> Formatting.date(p.due)
                    }
                    Surface(onClick={ person(p.id) },color=MaterialTheme.colorScheme.surfaceContainer,
                        shape=MaterialTheme.shapes.medium) {
                        Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically,
                            horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                            Initials(p)
                            Column(Modifier.weight(1f)) {
                                Text(p.name,style=MaterialTheme.typography.titleSmall)
                                Text(suggestion,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Outlined.CalendarToday,null,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(20.dp))
                        }
                    }
                }
            }
            1 -> item { Split(model,people) }
            2 -> item { Interest() }
        }
    }
}

@Composable private fun Quick(model:LedgerViewModel,people:List<PersonWithBalance>,person:(Long)->Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val context=LocalContext.current
    val voice=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if(result.resultCode==Activity.RESULT_OK)
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { text=it }
    }
    var ask by remember { mutableStateOf<Draft?>(null) }
    var duplicate by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val draft=remember(text) { SmartEntry.parse(text) }
    val matches=people.filter { it.name.equals(draft?.name,true) }
    val repo=model.repo
    Section(tr("Quick entry","तुरंत जोड़ें"),Icons.Outlined.Bolt) {
        Text(tr("Describe a transaction in English.","अंग्रेज़ी में लिखें या बोलें।"),
            style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(text,{ text=it },Modifier.fillMaxWidth(),minLines=2,
            placeholder={ Text("Gave Rahul ₹500 yesterday for dinner") })
        FilledTonalButton(modifier=Modifier.fillMaxWidth(),onClick={
            try {
                voice.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE,"en-IN").putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true))
            } catch(e:android.content.ActivityNotFoundException) {
                Toast.makeText(context,"No speech recognizer installed",Toast.LENGTH_LONG).show()
            }
        }) {
            Icon(Icons.Outlined.MicNone,null,Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(tr("Use voice input","आवाज़ से लिखें"))
        }
        Text(tr("Your phone's speech service may use the network.","फ़ोन की आवाज़ सेवा नेटवर्क का उपयोग कर सकती है।"),
            style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        if(matches.size>1) Text(tr("Multiple matches. Open the right profile instead.","एक से अधिक नाम मिले। सही प्रोफ़ाइल खोलें।"))
        if(draft!=null && matches.size<=1) {
            val label=if(draft.type==TransactionType.GAVE) tr("I Gave","मैंने दिया") else tr("I Received","मुझे मिला")
            val details="$label · ${draft.name} · ${money(draft.amount)}\n${Formatting.date(draft.date)} · Cash · ${draft.note}"
            Text(details)
            Button(enabled=!busy,onClick={
                busy=true
                model.runTask {
                    try {
                        duplicate=repo.txns.entries().any { (t,_) -> t.personId==matches.firstOrNull()?.id &&
                            t.type==draft.type && t.amount==draft.amount && Formatting.day(t.date)==Formatting.day(draft.date) }
                        ask=draft
                    } finally { busy=false }
                }
            }) { Text(if(matches.isEmpty()) tr("Review new person and entry","नया व्यक्ति और लेन-देन देखें") else tr("Review","देखें")) }
            if(ask!=null) Confirm(if(duplicate) tr("Possible duplicate","संभावित डुप्लिकेट") else tr("Record entry?","दर्ज करें?"),
                details,tr("Save","सहेजें"),{ ask=null }) {
                busy=true
                model.runTask {
                    try {
                        val id=repo.db.withTransaction {
                            val id=matches.firstOrNull()?.id ?: repo.addPerson(draft.name)
                            repo.addTransaction(id,draft.type,draft.amount,draft.date,draft.note)
                            id
                        }
                        text=""
                        person(id)
                    } finally { busy=false }
                }
            }
        }
    }
}

@Composable private fun Split(model:LedgerViewModel,people:List<PersonWithBalance>) {
    var value by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var account by rememberSaveable { mutableStateOf("Cash") }
    var selected by remember { mutableStateOf(listOf<Long>()) }
    var confirm by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val context=LocalContext.current
    val ids=selected.filter { id -> people.any { it.id==id } }
    val total=Formatting.paise(value)
    val shares=if(total!=null && total>ids.size) Formatting.split(total,ids.size+1) else emptyList()
    Section(tr("Split a bill you paid","अपना चुकाया बिल बाँटें"),Icons.AutoMirrored.Outlined.CallSplit) {
        Text(tr("You are included. Only other people's shares are recorded as amounts they owe you.",
            "आपका हिस्सा शामिल है। केवल दूसरों का हिस्सा दर्ज होगा।"))
        MoneyField(value,{ value=it })
        OutlinedTextField(note,{ note=it },Modifier.fillMaxWidth(),label={ Text(tr("Note","टिप्पणी")) })
        AccountField(account,{ account=it })
        if(people.isEmpty()) Text(tr("Add people first.","पहले व्यक्ति जोड़ें।"))
        people.forEach { p ->
            val index=ids.indexOf(p.id)
            val amount=shares.getOrNull(index+1)?.takeIf { index>=0 }
            Toggle(p.name + (amount?.let { " · "+Formatting.amount(it) } ?: ""),index>=0) {
                selected=if(it) ids+p.id else ids-p.id
            }
        }
        shares.firstOrNull()?.let { Text(tr("Your share","आपका हिस्सा")+" · "+money(it)) }
        Button(enabled=!busy && ids.isNotEmpty() && shares.isNotEmpty() && account.isNotBlank(),onClick={ confirm=true }) {
            Text(tr("Split bill","बिल बाँटें"))
        }
        if(confirm) Confirm(tr("Record shares?","हिस्से दर्ज करें?"),"${ids.size} × "+tr("individual entries","अलग लेन-देन"),
            tr("Record","दर्ज करें"),{ confirm=false }) {
            busy=true
            model.runTask {
                try {
                    model.repo.split(ids,requireNotNull(total),note,account)
                    selected=emptyList(); value=""; note=""
                    Toast.makeText(context,"Split saved",Toast.LENGTH_SHORT).show()
                } finally { busy=false }
            }
        }
    }
}

@Composable private fun Interest() {
    var value by rememberSaveable { mutableStateOf("") }
    var rate by rememberSaveable { mutableStateOf("") }
    var months by rememberSaveable { mutableStateOf("") }
    Section(tr("Simple interest","साधारण ब्याज"),Icons.Outlined.Calculate) {
        MoneyField(value,{ value=it })
        OutlinedTextField(rate,{ if(it.matches(Regex("""\d{0,3}(\.\d{0,4})?"""))) rate=it },Modifier.fillMaxWidth(),
            label={ Text(tr("Annual rate (%)","वार्षिक दर (%)")) },keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
        OutlinedTextField(months,{ months=it },Modifier.fillMaxWidth(),label={ Text(tr("Months","महीने")) },
            keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
        val principal=Formatting.paise(value)
        val r=rate.toBigDecimalOrNull()
        val n=months.toIntOrNull()
        if(principal!=null && r!=null && n!=null && n in 1..1200) {
            val interest=Formatting.interest(principal,r,n)
            Text(tr("Interest","ब्याज")+" · "+money(interest))
            Text(tr("Total","कुल")+" · "+money(interest+principal),style=MaterialTheme.typography.titleLarge)
        }
    }
}
