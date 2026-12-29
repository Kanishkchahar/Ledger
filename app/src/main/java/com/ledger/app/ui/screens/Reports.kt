package com.ledger.app.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import com.ledger.app.ui.components.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledger.app.data.*
import com.ledger.app.ui.theme.*
import com.ledger.app.util.*
import com.ledger.app.viewmodel.LedgerViewModel
import kotlinx.coroutines.*
import java.util.Calendar

@Composable
fun ExportDialog(entries:suspend ()->List<Entry>,title:String,close:()->Unit) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest=close,title={ Text(tr("Export statement","विवरण निर्यात करें")) },
        text={ Column {
            Text(tr("Includes unencrypted names, amounts and notes. Share only with people you trust.",
                "नाम, राशि और टिप्पणियाँ शामिल हैं। केवल विश्वसनीय लोगों को भेजें।"))
            ExportUtil.formats.keys.forEach { format ->
                TextButton(enabled=!busy,onClick={
                    busy=true
                    scope.launch(Dispatchers.Main.immediate) {
                        try {
                            val intent=withContext(Dispatchers.IO) { ExportUtil.export(context,entries(),format,title) }
                            context.startActivity(Intent.createChooser(intent,"Ledger · $format"))
                            close()
                        } catch(e:Exception) { Toast.makeText(context,"Export failed. Try again.",Toast.LENGTH_LONG).show() }
                        finally { busy=false }
                    }
                }) { Text("Export $format") }
            }
        } },confirmButton={ TextButton(onClick=close) { Text(tr("Cancel","रद्द करें")) } })
}

@Composable fun Reports(model:LedgerViewModel,edit:(Long,Long)->Unit) {
    val entries by model.entries.collectAsStateWithLifecycle()
    val hidden=LocalSettings.current?.hidden==true
    var period by rememberSaveable { mutableIntStateOf(0) }
    var anchor by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var search by rememberSaveable { mutableStateOf("") }
    var account by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var export by remember { mutableStateOf(false) }
    val accounts=listOf("")+entries.map { it.txn.account }.distinct()
    val categories=listOf("")+entries.map { it.txn.category }.distinct()
    val unit=if(period==1) Calendar.MONTH else Calendar.YEAR
    val pattern=if(period==1) "MMM yyyy" else "yyyy"
    val title=if(period==0) tr("All time","सभी") else Formatting.date(anchor,pattern)
    val filtered=remember(entries,search,period,anchor,account,category) {
        entries.filter { (t,name) ->
            (account=="" || t.account==account) && (category=="" || t.category==category) &&
                (period==0 || Formatting.date(t.date,pattern)==title) &&
                (listOf(name,t.note,Formatting.decimal(t.amount),Formatting.date(t.date),Formatting.date(t.date,"yyyy-MM-dd"))
                    .any { it.contains(search.trim(),true) })
        }
    }
    val given=filtered.filter { it.txn.type==TransactionType.GAVE }.sumOf { it.txn.amount }
    val received=filtered.sumOf { it.txn.amount }-given
    val allAccounts=tr("All accounts","सभी खाते")
    val allCategories=tr("All categories","सभी श्रेणियाँ")
    val colors=MaterialTheme.colorScheme
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(18.dp,4.dp,18.dp,20.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {
            Segments(listOf(tr("All time","सभी"),tr("Month","माह"),tr("Year","वर्ष")),period) { period=it }
            if(period!=0) Row(Modifier.fillMaxWidth(),Arrangement.SpaceBetween,Alignment.CenterVertically) {
                IconButton(onClick={ anchor=Formatting.shift(anchor,unit,-1) }) {
                    Icon(Icons.Outlined.ChevronLeft,tr("Previous","पिछला"))
                }
                Text(title,style=MaterialTheme.typography.titleMedium)
                IconButton(onClick={ anchor=Formatting.shift(anchor,unit,1) }) {
                    Icon(Icons.Outlined.ChevronRight,tr("Next","अगला"))
                }
            }
        }
        item {
            Section(tr("Cash flow","नकदी प्रवाह"),Icons.Outlined.Insights) {
                Text(tr("Net received","शुद्ध प्राप्ति"),style=MaterialTheme.typography.bodyMedium,color=SettledGray)
                Figure(money(received-given),MaterialTheme.typography.headlineLarge)
                Row(Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) { Key(tr("Received","मिला"),OwesMeGreen); Figure(money(received),MaterialTheme.typography.titleMedium) }
                    Column(Modifier.weight(1f)) { Key(tr("Given","दिया"),IOweRed); Figure(money(given),MaterialTheme.typography.titleMedium) }
                }
                if(!hidden && filtered.isNotEmpty()) {
                    HorizontalDivider(color=colors.outlineVariant)
                    Trend(filtered,anchor,period)
                }
                if(filtered.isNotEmpty() && !hidden) {
                    FilledTonalButton(onClick={ export=true },modifier=Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.FileDownload,null,Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Export results","निर्यात करें")+" · ${filtered.size}")
                    }
                }
            }
        }
        item {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text(tr("Transactions","लेन-देन"),Modifier.weight(1f),style=MaterialTheme.typography.titleLarge)
                TextButton(onClick={ expanded=!expanded }) {
                    Icon(Icons.Outlined.Tune,null,Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    val count=listOf(account,category).count { it.isNotEmpty() }
                    Text(tr("Filters","फ़िल्टर")+if(count>0) " · $count" else "")
                }
            }
            if(expanded) {
                Options(accounts.map { it.ifEmpty { allAccounts } },accounts.indexOf(account)) { account=accounts[it] }
                Options(categories.map { it.ifEmpty { allCategories } },categories.indexOf(category)) { category=categories[it] }
            }
            SearchBox(search,{ search=it },tr("Name, note, amount or date","नाम, राशि, टिप्पणी या दिनांक"),Modifier.fillMaxWidth())
        }
        if(filtered.isEmpty()) item { Text(tr("No transactions found","कोई लेन-देन नहीं मिला"),color=SettledGray) }
        items(filtered,key={ it.txn.id }) { (t,name) ->
            val incoming=t.type==TransactionType.RECEIVED
            ListItem(modifier=Modifier.clip(RoundedCornerShape(18.dp)).clickable { edit(t.personId,t.id) },
                colors=ListItemDefaults.colors(containerColor=colors.surfaceContainer),
                leadingContent={ FlowArrow(incoming) },
                headlineContent={ Text(name,style=MaterialTheme.typography.titleSmall) },
                supportingContent={
                    Text(listOf(Formatting.date(t.date),t.account,t.category,t.note).filter(String::isNotEmpty).joinToString(" · "),
                        style=MaterialTheme.typography.bodySmall)
                },trailingContent={ Figure((if(incoming) "+" else "−")+money(t.amount),MaterialTheme.typography.titleSmall,
                    if(incoming) OwesMeGreen else IOweRed,Modifier.widthIn(max=135.dp)) })
        }
    }
    if(export) ExportDialog({ filtered },title,{ export=false })
}

@Composable private fun Trend(rows:List<Entry>,anchor:Long,period:Int) {
    val buckets=remember(rows,anchor,period) {
        val now=if(period==0) System.currentTimeMillis() else anchor
        val cal=Calendar.getInstance().apply { timeInMillis=now }
        val points=when(period) {
            1 -> (1..cal.getActualMaximum(Calendar.DAY_OF_MONTH)).map { cal.set(Calendar.DAY_OF_MONTH,it); cal.timeInMillis }
            2 -> (0..11).map { cal.set(Calendar.DAY_OF_MONTH,1); cal.set(Calendar.MONTH,it); cal.timeInMillis }
            else -> (-5..0).map { Formatting.shift(now,Calendar.MONTH,it) }
        }
        val pattern=if(period==1) "yyyyMMdd" else "yyyyMM"
        val groups=rows.groupBy { Formatting.date(it.txn.date,pattern) }
        points.map { stamp ->
            val group=groups[Formatting.date(stamp,pattern)].orEmpty()
            val out=group.filter { it.txn.type==TransactionType.GAVE }.sumOf { it.txn.amount }
            Triple(Formatting.date(stamp,if(period==1) "d" else "MMM"),out,group.sumOf { it.txn.amount }-out)
        }
    }
    Text(when(period) { 1 -> tr("By day","प्रतिदिन"); 2 -> tr("By month","प्रति माह"); else -> tr("Last six months","पिछले छह माह") },
        color=SettledGray,style=MaterialTheme.typography.labelMedium)
    val max=buckets.maxOf { maxOf(it.second,it.third) }.coerceAtLeast(1)
    val grid=MaterialTheme.colorScheme.outlineVariant
    val scroll=rememberScrollState()
    LaunchedEffect(period,anchor) { scroll.scrollTo(0) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val step=maxOf(maxWidth/6,40.dp)
        Row(Modifier.horizontalScroll(scroll)) {
            buckets.forEach { (label,gave,got) ->
                val description=label+" · "+tr("Received","मिला")+" "+money(got)+" · "+tr("Given","दिया")+" "+money(gave)
                Column(Modifier.width(step).clearAndSetSemantics { contentDescription=description },
                    horizontalAlignment=Alignment.CenterHorizontally) {
                    Row(Modifier.height(112.dp).fillMaxWidth().drawGrid(grid),
                        horizontalArrangement=Arrangement.spacedBy(4.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.Bottom) {
                        listOf(got,gave).forEachIndexed { index,value ->
                            val fraction by animateFloatAsState(value.toFloat()/max,label="Cash flow")
                            Box(Modifier.width(12.dp).fillMaxHeight(fraction.coerceIn(0f,1f))
                                .background(if(index==0) OwesMeGreen else IOweRed,RoundedCornerShape(topStart=5.dp,topEnd=5.dp)))
                        }
                    }
                    Text(label,Modifier.padding(top=7.dp),style=MaterialTheme.typography.labelSmall,color=SettledGray)
                }
            }
        }
    }
}

private fun Modifier.drawGrid(color:Color) = drawBehind {
    repeat(4) { i ->
        val y = size.height * i / 3
        drawLine(color,androidx.compose.ui.geometry.Offset(0f,y),androidx.compose.ui.geometry.Offset(size.width,y),1.dp.toPx())
    }
}

@Composable private fun Key(label:String,color:Color) {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).background(color,androidx.compose.foundation.shape.CircleShape))
        Text(label,style=MaterialTheme.typography.bodySmall,color=SettledGray)
    }
}
