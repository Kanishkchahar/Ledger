package com.ledger.app.ui.screens

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import com.ledger.app.ui.components.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ledger.app.data.*
import com.ledger.app.util.*
import com.ledger.app.viewmodel.LedgerViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

@Composable fun MoneyField(value:String,change:(String)->Unit) {
    OutlinedTextField(value,change,Modifier.fillMaxWidth(),label={ Text(tr("Amount (₹)","राशि (₹)")) },
        singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),
        textStyle=MaterialTheme.typography.headlineMedium,
        placeholder={ Text("0.00",style=MaterialTheme.typography.headlineMedium) },
        isError=value.isNotEmpty() && Formatting.paise(value)==null)
}

@Composable fun AccountField(value:String,change:(String)->Unit) {
    val accounts=listOf("Cash","Bank","Wallet")
    var custom by rememberSaveable { mutableStateOf(value !in accounts) }
    Options(accounts + tr("Custom","अन्य"),if(custom) 3 else accounts.indexOf(value)) {
        custom=it==3
        if(custom) change("") else change(accounts[it])
    }
    if(custom) OutlinedTextField(value,change,Modifier.fillMaxWidth(),label={ Text(tr("Account name","खाते का नाम")) },singleLine=true)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(model:LedgerViewModel,id:Long,edit:Long?,done:()->Unit) {
    val repo=model.repo
    val scope=rememberCoroutineScope()
    val context=LocalContext.current
    var original by remember { mutableStateOf<Transaction?>(null) }
    var value by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(TransactionType.GAVE) }
    var date by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var account by rememberSaveable { mutableStateOf("Cash") }
    var category by rememberSaveable { mutableStateOf("Other") }
    var repeat by rememberSaveable { mutableStateOf(false) }
    var initialized by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var duplicate by remember { mutableStateOf(false) }
    var image by remember { mutableStateOf<ByteArray?>(null) }
    var removed by rememberSaveable { mutableStateOf(false) }
    var scan by remember { mutableStateOf<Long?>(null) }
    fun error(text:String) { Toast.makeText(context,text,Toast.LENGTH_LONG).show() }
    LaunchedEffect(edit) {
        if(edit!=null) {
            val t=repo.getTransaction(edit)
            if(t==null || t.personId!=id || t.deleted) { done(); return@LaunchedEffect }
            original=t
            if(!removed) image=repo.txns.receipt(edit)?.jpeg
            if(!initialized) {
                value=Formatting.decimal(t.amount)
                note=t.note; type=t.type; date=t.date; account=t.account
                category=t.category; repeat=t.nextRepeat!=null
            }
        }
        initialized=true
    }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if(uri!=null) scope.launch(Dispatchers.Main.immediate) {
            busy=true
            try {
                image=withContext(Dispatchers.IO) { SmartEntry.compress(context,uri) }
                removed=false
                scan=null
            } catch(e:Exception) { error("Choose a smaller image") }
            finally { busy=false }
        }
    }
    val amount=Formatting.paise(value)
    fun submit(confirmed:Boolean) {
        if(busy || amount==null) return
        busy=true
        scope.launch(Dispatchers.Main.immediate) {
            try {
                if(!confirmed && repo.observeTransactions(id).first().any {
                    it.id!=edit && it.amount==amount && it.type==type && Formatting.day(it.date)==Formatting.day(date)
                }) { duplicate=true; return@launch }
                val next=if(!repeat) null else if(original?.date==date && original?.nextRepeat!=null) original?.nextRepeat
                    else Formatting.nextMonth(date,date)
                repo.save(Transaction(edit ?: 0,id,type,amount,date,note.trim(),original?.createdAt ?: System.currentTimeMillis(),
                    account.trim(),category,next),image,removed)
                done()
            } catch(e:CancellationException) { throw e }
            catch(e:Exception) { error("Unable to save. Check the entry and retry.") }
            finally { busy=false }
        }
    }
    Scaffold(topBar={
        TopAppBar(title={ Text(if(edit==null) tr("Add transaction","लेन-देन जोड़ें") else tr("Edit transaction","लेन-देन बदलें")) },
            navigationIcon={ IconButton(onClick=done) { Icon(Icons.AutoMirrored.Filled.ArrowBack,tr("Back","वापस")) } })
    }, bottomBar={
        Button(onClick={ submit(false) },enabled=initialized && (edit==null || original!=null) && amount!=null && account.isNotBlank() && !busy,
            modifier=Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(16.dp).height(52.dp)) {
            Text(if(edit==null) tr("Save Transaction","सहेजें") else tr("Update Transaction","बदलाव सहेजें"))
        }
    }) { padding ->
        if(!initialized) return@Scaffold
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Segments(listOf(tr("I Gave","मैंने दिया"),tr("I Received","मुझे मिला")),type.ordinal) { type=TransactionType.values()[it] }
            MoneyField(value,{ value=it })
            Surface(onClick={ pickDate(context,date) { date=it } },shape=MaterialTheme.shapes.small,
                color=MaterialTheme.colorScheme.surfaceContainer) {
                Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CalendarToday,null,Modifier.size(19.dp),tint=MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Text(tr("Date","तारीख"),Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium)
                    Text(Formatting.date(date),style=MaterialTheme.typography.titleSmall)
                    Icon(Icons.Outlined.ExpandMore,null,Modifier.size(21.dp))
                }
            }
            OutlinedTextField(note,{ note=it },Modifier.fillMaxWidth(),label={ Text(tr("Note (optional)","टिप्पणी")) })
            val categories=listOf("Other","Loan","Food","Travel","Shopping","Rent","Split","Settlement")
            Text(tr("Category","श्रेणी"),style=MaterialTheme.typography.titleMedium)
            CategoryChoices(categories,category) { category=it }
            Text(tr("Account","खाता"),style=MaterialTheme.typography.titleMedium)
            AccountField(account,{ account=it })
            Toggle(tr("Repeat monthly","हर महीने दोहराएँ"),repeat) { repeat=it }
            if(repeat) Text(tr("Past months will also be recorded automatically.","पिछले महीनों के लेन-देन भी दर्ज होंगे।"))
            FilledTonalButton(onClick={ picker.launch("image/*") },enabled=!busy,modifier=Modifier.fillMaxWidth()) {
                Icon(Icons.AutoMirrored.Outlined.ReceiptLong,null,Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("Attach receipt","रसीद जोड़ें"))
            }
            image?.let { bytes ->
                val bitmap=remember(bytes) { BitmapFactory.decodeByteArray(bytes,0,bytes.size)?.asImageBitmap() }
                if(bitmap!=null) Image(bitmap,"Receipt",Modifier.fillMaxWidth().heightIn(max=350.dp))
                Row {
                    TextButton(enabled=!busy,onClick={
                        scope.launch(Dispatchers.Main.immediate) {
                            busy=true
                            try {
                                scan=withContext(Dispatchers.Default) { SmartEntry.scan(bytes) }
                                if(scan==null) error("No total found. Enter the amount manually.")
                            } catch(e:Exception) { error("Could not read receipt") }
                            finally { busy=false }
                        }
                    }) { Text(tr("Scan total","राशि पढ़ें")) }
                    TextButton(enabled=!busy,onClick={ image=null; removed=true; scan=null }) { Text(tr("Remove","हटाएँ")) }
                }
                scan?.let { suggestion -> Button(onClick={ value=Formatting.decimal(suggestion); scan=null }) {
                    Text(tr("Use","उपयोग करें")+" "+money(suggestion))
                } }
            }
        }
    }
    if(duplicate) Confirm(tr("Possible duplicate","संभावित डुप्लिकेट"),tr("A matching amount and direction already exist on this date.","इस तारीख पर ऐसी ही राशि है।"),
        tr("Save anyway","फिर भी सहेजें"),{ duplicate=false }) { submit(true) }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable private fun CategoryChoices(categories:List<String>,value:String,choose:(String)->Unit) {
    val icons=listOf(Icons.Outlined.MoreHoriz,Icons.Outlined.AccountBalance,Icons.Outlined.Restaurant,
        Icons.Outlined.Flight,Icons.Outlined.ShoppingBag,Icons.Outlined.Home,Icons.AutoMirrored.Outlined.CallSplit,Icons.Outlined.TaskAlt)
    val names=if(LocalSettings.current?.hindi==true)
        listOf("अन्य","उधार","खाना","यात्रा","खरीदारी","किराया","हिस्सा","भुगतान") else categories
    FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
        categories.forEachIndexed { index,name ->
            FilterChip(selected=name==value,onClick={ choose(name) },label={ Text(names[index]) },
                leadingIcon={ Icon(icons[index],null,Modifier.size(16.dp)) },
                shape=androidx.compose.foundation.shape.CircleShape)
        }
    }
}
