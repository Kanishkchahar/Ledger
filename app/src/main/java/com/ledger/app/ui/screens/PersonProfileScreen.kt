package com.ledger.app.ui.screens

import android.app.DatePickerDialog
import android.content.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledger.app.data.*
import com.ledger.app.ui.components.*
import com.ledger.app.ui.theme.*
import com.ledger.app.util.Formatting
import com.ledger.app.viewmodel.LedgerViewModel
import java.util.Calendar
import kotlin.math.abs

fun pickDate(context:Context, initial:Long, done:(Long)->Unit) {
    val c = Calendar.getInstance().apply { timeInMillis=initial }
    DatePickerDialog(context,{ _,y,m,d -> c.set(y,m,d); done(c.timeInMillis) },
        c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show()
}

@Composable
fun Confirm(title:String, message:String, positive:String, dismiss:()->Unit, accept:()->Unit) {
    AlertDialog(onDismissRequest=dismiss,title={ Text(title) },text={ Text(message) },
        confirmButton={ TextButton(onClick={ dismiss(); accept() }) { Text(positive) } },
        dismissButton={ TextButton(onClick=dismiss) { Text(tr("Cancel","रद्द करें")) } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonProfileScreen(model:LedgerViewModel,id:Long,back:()->Unit,add:()->Unit,edit:(Long)->Unit) {
    val repo = model.repo
    val person by remember(id) { repo.observePerson(id) }.collectAsStateWithLifecycle(null)
    var limit by rememberSaveable { mutableIntStateOf(40) }
    val history by remember(id,limit) { repo.observeTransactions(id,limit+1) }.collectAsStateWithLifecycle(emptyList())
    val p = person ?: return
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    var action by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Transaction?>(null) }
    val balance = p.balance
    val label = when { balance>0 -> tr("Owes you","लेना है"); balance<0 -> tr("You owe","देना है"); else -> tr("Settled up","हिसाब बराबर") }
    val hidden = LocalSettings.current?.hidden==true
    Scaffold(topBar={
        TopAppBar(title={
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                Initials(p,36.dp)
                Text(p.name,maxLines=1,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.titleLarge)
            }
        },
            navigationIcon={ IconButton(onClick=back) { Icon(Icons.AutoMirrored.Filled.ArrowBack,tr("Back","वापस")) } },
            actions={
                Box {
                    IconButton(onClick={ menu=true }) { Icon(Icons.Default.MoreVert,tr("Person options","विकल्प")) }
                    DropdownMenu(menu,{ menu=false }) {
                        listOf("name" to tr("Rename person","नाम बदलें"),"color" to tr("Avatar color","रंग चुनें"),
                            "export" to tr("Statement","विवरण"),"delete" to tr("Delete person","व्यक्ति हटाएँ")).forEach { (key,text) ->
                            DropdownMenuItem(text={ Text(text) },onClick={ menu=false; action=key })
                        }
                    }
                }
            })
    }, bottomBar={
        Surface(color=MaterialTheme.colorScheme.surface) {
            Button(onClick=add,modifier=Modifier.fillMaxWidth().navigationBarsPadding()
                .padding(horizontal=18.dp,vertical=12.dp).heightIn(min=54.dp)) {
                Icon(Icons.Default.Add,null)
                Spacer(Modifier.width(8.dp))
                Text(tr("Add transaction","लेन-देन जोड़ें"))
            }
        }
    }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad),contentPadding=PaddingValues(18.dp,8.dp,18.dp,16.dp),
            verticalArrangement=Arrangement.spacedBy(10.dp)) {
            item {
                BalanceCard(label,abs(balance),tr("Total received","कुल मिला"),p.totalReceived,tr("Total given","कुल दिया"),p.totalGiven)
                if(balance!=0L) {
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
                        FilledTonalButton(onClick={ action="settle" },enabled=!hidden,modifier=Modifier.weight(1f),
                            contentPadding=PaddingValues(horizontal=10.dp,vertical=12.dp)) {
                            Icon(Icons.Outlined.TaskAlt,null,Modifier.size(19.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(tr("Settle","चुकाएँ"))
                        }
                        OutlinedButton(onClick={ pickDate(context,p.due ?: System.currentTimeMillis()) { date ->
                            model.editPerson(id) { it.copy(due=Formatting.day(date)) }
                        } },modifier=Modifier.weight(1.25f),contentPadding=PaddingValues(horizontal=8.dp,vertical=12.dp)) {
                            Icon(Icons.Outlined.CalendarToday,null,Modifier.size(17.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(p.due?.let { Formatting.date(it) } ?: tr("Due date","देय तारीख"))
                        }
                        if(p.due!=null) IconButton(onClick={ model.editPerson(id) { it.copy(due=null) } }) {
                            Icon(Icons.Default.Close,tr("Clear","हटाएँ"))
                        }
                    }
                    if(p.due!=null && p.due < Formatting.day()) Text(tr("Overdue","समय बीत गया"),color=IOweRed)
                    if(balance>0 && !hidden) {
                        val message = tr("Hi ${p.name}, a reminder about the remaining ${Formatting.amount(balance)}. Thank you!",
                            "नमस्ते ${p.name}, ${Formatting.amount(balance)} का भुगतान बाकी है। धन्यवाद।")
                        TextButton(onClick={ action="share" },modifier=Modifier.fillMaxWidth()) {
                            Icon(Icons.AutoMirrored.Outlined.Send,null,Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(tr("Share reminder","अनुस्मारक भेजें"))
                        }
                        if(action=="share") Confirm(tr("Share reminder?","साझा करें?"),message,tr("Choose app","ऐप चुनें"),{ action="" }) {
                            val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,message)
                            context.startActivity(Intent.createChooser(intent,"WhatsApp / Share"))
                        }
                    }
                }
            }
            item { Text(tr("History","इतिहास"),Modifier.padding(top=6.dp),style=MaterialTheme.typography.titleLarge) }
            if(history.isEmpty()) item { Text(tr("No transactions yet","अभी कोई लेन-देन नहीं"),color=SettledGray) }
            items(history.take(limit),key={ it.id }) { t ->
                TransactionRow(t,{ edit(t.id) },{ deleting=t })
            }
            if(history.size>limit) item { TextButton(onClick={ limit+=40 }) { Text(tr("Load more","और देखें")) } }
        }
    }
    val close = { action="" }
    val delete = tr("Delete","हटाएँ")
    when(action) {
        "name" -> AddPersonDialog(p.name,close) { name -> model.editPerson(id) { it.copy(name=name.trim()) }; close() }
        "color" -> AlertDialog(onDismissRequest=close,title={ Text(tr("Avatar color","रंग चुनें")) },
            text={ Row(Modifier.horizontalScroll(rememberScrollState())) {
                avatarColors.forEachIndexed { i,c -> IconButton(onClick={ model.editPerson(id) { it.copy(color=swatch(id,i)) }; close() }) {
                    Icon(if(swatch(id,p.color)==i) Icons.Default.CheckCircle else Icons.Default.Circle,"Color ${i+1}",Modifier.size(36.dp),tint=c)
                } }
            } },confirmButton={ TextButton(onClick=close) { Text(tr("Close","बंद करें")) } })
        "export" -> if(!hidden) ExportDialog({ repo.txns.entries().filter { it.txn.personId==id } },p.name,close)
                    else Confirm("Balances hidden","Show balances before exporting.","OK",close) {}
        "delete" -> Confirm(tr("Delete ${p.name}?","${p.name} को हटाएँ?"),tr("Move this person and all their transactions to the recycle bin.","सभी लेन-देन भी रीसायकल बिन में जाएँगे।"),delete,close) { model.deletePerson(id,back) }
        "settle" -> Settle(p,close) { amount,account ->
            model.runTask {
                repo.save(Transaction(personId=id,type=if(balance>0) TransactionType.RECEIVED else TransactionType.GAVE,
                    amount=amount,date=System.currentTimeMillis(),note="Settlement",category="Settlement",account=account))
            }
        }
    }
    deleting?.let { t -> Confirm(tr("Delete transaction?","लेन-देन हटाएँ?"),tr("Move to recycle bin?","रीसायकल बिन में डालें?"),delete,{ deleting=null }) {
        model.runTask { repo.txns.update(t.copy(deleted=true)) }
    } }
}

@Composable private fun Settle(p:PersonWithBalance,close:()->Unit,save:(Long,String)->Unit) {
    var amount by remember { mutableStateOf(Formatting.decimal(abs(p.balance))) }
    var account by remember { mutableStateOf("Cash") }
    val value = Formatting.paise(amount)
    AlertDialog(onDismissRequest=close,title={ Text(if(p.balance>0) tr("Record repayment received","मिला भुगतान") else tr("Record repayment sent","दिया भुगतान")) },
        text={ Column {
            MoneyField(amount,{ amount=it })
            AccountField(account,{ account=it })
            Text(tr("Enter a smaller amount for a partial settlement.","आंशिक भुगतान के लिए कम राशि भरें।"))
        } },confirmButton={ TextButton(onClick={ save(requireNotNull(value),account.trim()); close() },
            enabled=value!=null && value<=abs(p.balance) && account.isNotBlank()) { Text(tr("Record","दर्ज करें")) } },
        dismissButton={ TextButton(onClick=close) { Text(tr("Cancel","रद्द करें")) } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun TransactionRow(t:Transaction,edit:()->Unit,delete:()->Unit) {
    var menu by remember { mutableStateOf(false) }
    val gave = t.type==TransactionType.GAVE
    val state = rememberSwipeToDismissBoxState(confirmValueChange={
        when(it) {
            SwipeToDismissBoxValue.StartToEnd -> edit()
            SwipeToDismissBoxValue.EndToStart -> delete()
            else -> Unit
        }
        false
    })
    SwipeToDismissBox(state,backgroundContent={
        Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Icon(Icons.Default.Edit,null); Icon(Icons.Default.Delete,null)
        }
    }) {
        Card(onClick={ menu=true },modifier=Modifier.fillMaxWidth(),
            colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainer)) {
            Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
                FlowArrow(!gave)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(if(gave) tr("I Gave","मैंने दिया") else tr("I Received","मुझे मिला"),fontWeight=FontWeight.Bold)
                    if(t.note.isNotBlank()) Text(t.note,style=MaterialTheme.typography.bodyMedium)
                    Text("${Formatting.date(t.date)} · ${t.account} · ${t.category}",style=MaterialTheme.typography.bodySmall,color=SettledGray)
                    t.nextRepeat?.let { Text(tr("Next","अगला")+" · "+Formatting.date(it)) }
                }
                Figure((if(gave) "−" else "+")+money(t.amount),MaterialTheme.typography.titleMedium,if(gave) IOweRed else OwesMeGreen,Modifier.widthIn(max=145.dp))
            }
            DropdownMenu(menu,{ menu=false }) {
                DropdownMenuItem(text={ Text(tr("Edit","बदलें")) },onClick={ menu=false; edit() })
                DropdownMenuItem(text={ Text(tr("Delete","हटाएँ")) },onClick={ menu=false; delete() })
            }
        }
    }
}
